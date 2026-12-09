package com.unilus.livestocktraceability.data.local.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.unilus.livestocktraceability.data.local.dao.AnimalDao;
import com.unilus.livestocktraceability.data.local.dao.HealthRecordDao;
import com.unilus.livestocktraceability.data.local.dao.MovementRecordDao;
import com.unilus.livestocktraceability.data.local.dao.SyncQueueDao;
import com.unilus.livestocktraceability.data.local.entity.Animal;
import com.unilus.livestocktraceability.data.local.entity.HealthRecord;
import com.unilus.livestocktraceability.data.local.entity.MovementRecord;
import com.unilus.livestocktraceability.data.local.entity.SyncQueueItem;

import net.sqlcipher.database.SQLiteDatabase;
import net.sqlcipher.database.SupportFactory;

@Database(entities = { Animal.class, HealthRecord.class, MovementRecord.class,
        SyncQueueItem.class }, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract AnimalDao animalDao();

    public abstract HealthRecordDao healthRecordDao();

    public abstract MovementRecordDao movementRecordDao();

    public abstract SyncQueueDao syncQueueDao();

    private static volatile AppDatabase instance;

    /** Single writer thread shared by all repositories so writes are serialised. */
    public static final java.util.concurrent.ExecutorService databaseWriteExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    SQLiteDatabase.loadLibs(context);

                    // In a real application, the key should be retrieved securely (e.g. from
                    // Keystore)
                    // For this implementation, we use a placeholder that matches the documentation
                    // example
                    byte[] passphrase = SQLiteDatabase.getBytes("encryption_key".toCharArray());
                    SupportFactory factory = new SupportFactory(passphrase);

                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, "livestock_database")
                            .openHelperFactory(factory)
                            .build();
                }
            }
        }
        return instance;
    }
}
