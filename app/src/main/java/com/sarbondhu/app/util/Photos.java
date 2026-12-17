package com.sarbondhu.app.util;

import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.sarbondhu.app.BuildConfig;

/**
 * Shows a server photo in an ImageView that sits on top of the item's fallback icon.
 * With no photo, or when it cannot be loaded, the photo view is hidden and the icon shows.
 */
public final class Photos {

    private Photos() {
    }

    public static void load(ImageView photo, @Nullable String rawUrl, boolean circle) {
        String url = ImageUrls.resolve(BuildConfig.API_BASE_URL, rawUrl);
        if (url == null) {
            Glide.with(photo).clear(photo);
            photo.setImageDrawable(null);
            photo.setVisibility(View.GONE);
            return;
        }
        photo.setVisibility(View.VISIBLE);
        RequestBuilder<Drawable> request = Glide.with(photo).load(url);
        request = circle ? request.circleCrop() : request.centerCrop();
        request.listener(new RequestListener<Drawable>() {
            @Override
            public boolean onLoadFailed(@Nullable GlideException e, Object model,
                                        Target<Drawable> target, boolean isFirstResource) {
                photo.setVisibility(View.GONE);
                return false;
            }

            @Override
            public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target,
                                           DataSource dataSource, boolean isFirstResource) {
                return false;
            }
        }).into(photo);
    }

    /** Shows a photo picked on this phone that is not uploaded yet. */
    public static void loadBytes(ImageView photo, byte[] jpeg, boolean circle) {
        photo.setVisibility(View.VISIBLE);
        RequestBuilder<Drawable> request = Glide.with(photo).load(jpeg);
        (circle ? request.circleCrop() : request.centerCrop()).into(photo);
    }
}
