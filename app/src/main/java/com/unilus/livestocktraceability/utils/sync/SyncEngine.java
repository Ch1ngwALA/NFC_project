package com.unilus.livestocktraceability.utils.sync;

import android.content.Context;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.unilus.livestocktraceability.data.local.dao.AnimalDao;
import com.unilus.livestocktraceability.data.local.dao.HealthRecordDao;
import com.unilus.livestocktraceability.data.local.dao.MovementRecordDao;
import com.unilus.livestocktraceability.data.local.database.AppDatabase;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.data.local.entity.HealthRecord;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Blocking two-way sync between Room (source of truth on the device) and
 * Firestore. Must be called from a background thread (WorkManager).
 *
 * Push: every row flagged {@code isSynced = 0} is written to Firestore, animals
 * first (the security rules check the parent animal's owner for sub-records).
 * Pull: the signed-in user's animals plus their health / movement sub-collections
 * are merged into Room using last-write-wins on {@code lastModified}.
 *
 * Each Firestore call is awaited, so the caller only reports success once the
 * server has actually acknowledged the data.
 */
public class SyncEngine {
    private static final long TIMEOUT_SECONDS = 20;

    public static class Summary {
        public int pushed;
        public int pulled;
        public int failed;
        public String firstError;

        void fail(Exception e) {
            failed++;
            if (firstError == null) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                firstError = cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
            }
        }
    }

    private final AnimalDao animalDao;
    private final HealthRecordDao healthDao;
    private final MovementRecordDao movementDao;
    private final FirebaseFirestore firestore;

    public SyncEngine(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        animalDao = db.animalDao();
        healthDao = db.healthRecordDao();
        movementDao = db.movementRecordDao();
        firestore = FirebaseFirestore.getInstance();
    }

    public Summary run(String uid) {
        Summary s = new Summary();
        pushAnimals(uid, s);
        pushHealthRecords(uid, s);
        pushMovements(uid, s);
        pull(uid, s);
        return s;
    }

    // ── Push (local → cloud) ──

    private void pushAnimals(String uid, Summary s) {
        for (Animal a : animalDao.getUnsyncedAnimals()) {
            try {
                if (isEmpty(a.getOwnerId())) {
                    // Records made before sign-in are claimed by the account that first syncs them.
                    a.setOwnerId(uid);
                    animalDao.setOwner(a.getAnimalId(), uid);
                } else if (!uid.equals(a.getOwnerId())) {
                    continue; // belongs to a different account on this device — leave untouched
                }
                // Photos stay on this device: never upload the local file path.
                String localPhoto = a.getPhotoPath();
                a.setPhotoPath(null);
                try {
                    await(firestore.collection("animals").document(a.getAnimalId()).set(a));
                } finally {
                    a.setPhotoPath(localPhoto);
                }
                animalDao.markAsSynced(a.getAnimalId());
                s.pushed++;
            } catch (Exception e) {
                s.fail(e);
            }
        }
    }

    private void pushHealthRecords(String uid, Summary s) {
        for (HealthRecord r : healthDao.getUnsyncedRecords()) {
            try {
                if (!ownedByMe(r.getAnimalId(), uid)) {
                    continue;
                }
                await(firestore.collection("animals").document(r.getAnimalId())
                        .collection("healthRecords").document(r.getRecordId()).set(r));
                healthDao.markAsSynced(r.getRecordId());
                s.pushed++;
            } catch (Exception e) {
                s.fail(e);
            }
        }
    }

    private void pushMovements(String uid, Summary s) {
        for (MovementRecord m : movementDao.getUnsyncedMovements()) {
            try {
                if (!ownedByMe(m.getAnimalId(), uid)) {
                    continue;
                }
                await(firestore.collection("animals").document(m.getAnimalId())
                        .collection("movements").document(m.getMovementId()).set(m));
                movementDao.markAsSynced(m.getMovementId());
                s.pushed++;
            } catch (Exception e) {
                s.fail(e);
            }
        }
    }

    private boolean ownedByMe(String animalId, String uid) {
        Animal parent = animalDao.getAnimalByIdSync(animalId);
        return parent != null && uid.equals(parent.getOwnerId());
    }

    // ── Pull (cloud → local) ──

    private void pull(String uid, Summary s) {
        List<DocumentSnapshot> animalDocs;
        try {
            QuerySnapshot snap = await(firestore.collection("animals").whereEqualTo("ownerId", uid).get());
            animalDocs = snap.getDocuments();
        } catch (Exception e) {
            s.fail(e);
            return;
        }

        for (DocumentSnapshot doc : animalDocs) {
            try {
                Animal cloud = doc.toObject(Animal.class);
                if (cloud == null) {
                    continue;
                }
                if (mergeAnimal(cloud)) {
                    s.pulled++;
                }
                pullHealth(cloud.getAnimalId(), s);
                pullMovements(cloud.getAnimalId(), s);
            } catch (Exception e) {
                s.fail(e);
            }
        }
    }

    /** Last-write-wins. Uses update() (never REPLACE) so child rows are not cascade-deleted. */
    private boolean mergeAnimal(Animal cloud) {
        Animal local = animalDao.getAnimalByIdSync(cloud.getAnimalId());
        cloud.setSynced(true);
        if (local != null) {
            cloud.setPhotoPath(local.getPhotoPath()); // keep this phone's own photo
        }
        if (local == null) {
            animalDao.insert(cloud);
            return true;
        }
        if (cloud.getLastModified() > local.getLastModified()) {
            animalDao.update(cloud);
            return true;
        }
        return false;
    }

    private void pullHealth(String animalId, Summary s) throws Exception {
        QuerySnapshot snap = await(firestore.collection("animals").document(animalId)
                .collection("healthRecords").get());
        for (DocumentSnapshot doc : snap.getDocuments()) {
            HealthRecord cloud = doc.toObject(HealthRecord.class);
            if (cloud == null) {
                continue;
            }
            cloud.setSynced(true);
            HealthRecord local = healthDao.getRecordByIdSync(cloud.getRecordId());
            if (local == null) {
                healthDao.insert(cloud);
                s.pulled++;
            } else if (cloud.getLastModified() > local.getLastModified()) {
                healthDao.update(cloud);
                s.pulled++;
            }
        }
    }

    private void pullMovements(String animalId, Summary s) throws Exception {
        QuerySnapshot snap = await(firestore.collection("animals").document(animalId)
                .collection("movements").get());
        for (DocumentSnapshot doc : snap.getDocuments()) {
            MovementRecord cloud = doc.toObject(MovementRecord.class);
            if (cloud == null) {
                continue;
            }
            cloud.setSynced(true);
            MovementRecord local = movementDao.getMovementByIdSync(cloud.getMovementId());
            if (local == null) {
                movementDao.insert(cloud);
                s.pulled++;
            } else if (cloud.getLastModified() > local.getLastModified()) {
                movementDao.update(cloud);
                s.pulled++;
            }
        }
    }

    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private static boolean isEmpty(String v) {
        return v == null || v.trim().isEmpty();
    }
}
