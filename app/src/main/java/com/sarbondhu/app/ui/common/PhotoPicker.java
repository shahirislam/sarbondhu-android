package com.sarbondhu.app.ui.common;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.net.Uri;
import android.widget.Toast;

import androidx.activity.result.ActivityResultCaller;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.sarbondhu.app.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets the user take a photo with the camera or choose one from the gallery, through Android's
 * own screens, so the app needs no permission. Create it in onCreate (before the screen starts).
 */
public class PhotoPicker {

    public interface OnPicked {
        void onPicked(Uri uri);
    }

    private final ActivityResultLauncher<PickVisualMediaRequest> gallery;
    private final ActivityResultLauncher<Uri> camera;

    public PhotoPicker(ActivityResultCaller caller, OnPicked onPicked) {
        gallery = caller.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) {
                onPicked.onPicked(uri);
            }
        });
        camera = caller.registerForActivityResult(new ActivityResultContracts.TakePicture(), taken -> {
            // Rebuilt from the fixed file, not kept in a field: turning the phone while the camera
            // is open recreates this screen, and a remembered Uri would be lost with it.
            if (Boolean.TRUE.equals(taken)) {
                onPicked.onPicked(captureUri(contextOf(caller)));
            }
        });
    }

    /** Asks camera or gallery; offers "remove" when there is a photo. */
    public void show(Context context, boolean hasPhoto, Runnable onRemove) {
        List<String> labels = new ArrayList<>();
        labels.add(context.getString(R.string.photo_camera));
        labels.add(context.getString(R.string.photo_gallery));
        if (hasPhoto) {
            labels.add(context.getString(R.string.photo_remove));
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.photo_title)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) {
                        openCamera(context);
                    } else if (which == 1) {
                        gallery.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    } else {
                        onRemove.run();
                    }
                })
                .show();
    }

    private static Context contextOf(ActivityResultCaller caller) {
        return caller instanceof Fragment ? ((Fragment) caller).requireContext() : (Context) caller;
    }

    /** Where the camera writes its photo; always the same file, so it survives the screen being rebuilt. */
    private static Uri captureUri(Context context) {
        File dir = new File(context.getCacheDir(), "photos");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        File file = new File(dir, "capture.jpg");
        return FileProvider.getUriForFile(context, context.getPackageName() + ".files", file);
    }

    private void openCamera(Context context) {
        try {
            camera.launch(captureUri(context));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.no_camera, Toast.LENGTH_LONG).show();
        }
    }
}
