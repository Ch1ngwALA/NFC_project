package com.unilus.livestocktraceability.ui.common;

import android.content.ActivityNotFoundException;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.unilus.livestocktraceability.utils.PhotoUtils;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * "Take photo / Choose from gallery" flow. Neither needs a runtime permission:
 * the camera app writes to a FileProvider URI and the gallery uses the system picker.
 * Must be created in onCreate (before the activity is started).
 */
public class PhotoCaptureHelper {
    public interface Callback {
        void onPhoto(String savedPath);
    }

    private final AppCompatActivity activity;
    private final Supplier<String> animalId;
    private final Callback callback;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<Uri> camera;
    private final ActivityResultLauncher<String> gallery;
    private Uri pendingCapture;

    public PhotoCaptureHelper(AppCompatActivity activity, Supplier<String> animalId, Callback callback) {
        this.activity = activity;
        this.animalId = animalId;
        this.callback = callback;
        camera = activity.registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            if (ok && pendingCapture != null) {
                process(pendingCapture);
            }
        });
        gallery = activity.registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                process(uri);
            }
        });
    }

    public void show() {
        new MaterialAlertDialogBuilder(activity)
                .setTitle("Animal photo")
                .setItems(new String[] { "Take a photo", "Choose from gallery" }, (d, which) -> {
                    if (which == 0) {
                        launchCamera();
                    } else {
                        gallery.launch("image/*");
                    }
                })
                .show();
    }

    private void launchCamera() {
        try {
            File dir = new File(activity.getCacheDir(), "captures");
            dir.mkdirs();
            File tmp = new File(dir, "capture.jpg");
            pendingCapture = FileProvider.getUriForFile(activity, activity.getPackageName() + ".fileprovider", tmp);
            camera.launch(pendingCapture);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(activity, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void process(Uri uri) {
        final String id = animalId.get();
        io.execute(() -> {
            try {
                String path = PhotoUtils.saveCompressed(activity, uri, id);
                main.post(() -> {
                    if (!activity.isDestroyed()) {
                        callback.onPhoto(path);
                    }
                });
            } catch (Exception e) {
                main.post(() -> Toast.makeText(activity, "Couldn't save the photo", Toast.LENGTH_SHORT).show());
            }
        });
    }
}
