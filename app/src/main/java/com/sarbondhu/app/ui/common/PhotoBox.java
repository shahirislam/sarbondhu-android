package com.sarbondhu.app.ui.common;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.lifecycle.LifecycleOwner;

import com.sarbondhu.app.R;
import com.sarbondhu.app.util.Photos;

/** Binds the photo box layout (view_photo_box) to a {@link PhotoController}. */
public final class PhotoBox {

    private PhotoBox() {
    }

    public static void bind(View root, LifecycleOwner owner, PhotoController controller, PhotoPicker picker,
                            @DrawableRes int icon, boolean circle) {
        View box = root.findViewById(R.id.photo_box);
        ImageView image = root.findViewById(R.id.photo_image);
        TextView hint = root.findViewById(R.id.photo_hint);
        View progress = root.findViewById(R.id.photo_progress);
        ((ImageView) root.findViewById(R.id.photo_icon)).setImageResource(icon);
        if (circle) {
            box.setBackgroundResource(R.drawable.bg_circle_placeholder);
        }

        Runnable refresh = () -> {
            byte[] pending = controller.getPending().getValue();
            if (pending != null) {
                Photos.loadBytes(image, pending, circle);
            } else {
                Photos.load(image, controller.getUrl().getValue(), circle);
            }
            hint.setText(controller.hasPhoto() ? R.string.photo_change_hint : R.string.photo_add_hint);
        };
        controller.getUrl().observe(owner, url -> refresh.run());
        controller.getPending().observe(owner, bytes -> refresh.run());
        controller.getBusy().observe(owner, busy -> {
            progress.setVisibility(Boolean.TRUE.equals(busy) ? View.VISIBLE : View.GONE);
            box.setEnabled(!Boolean.TRUE.equals(busy));
        });
        controller.getMessage().observe(owner, event -> {
            Integer text = event.take();
            if (text != null) {
                Toast.makeText(root.getContext(), text, Toast.LENGTH_LONG).show();
            }
        });
        box.setOnClickListener(v -> picker.show(v.getContext(), controller.hasPhoto(), controller::remove));
        refresh.run();
    }
}
