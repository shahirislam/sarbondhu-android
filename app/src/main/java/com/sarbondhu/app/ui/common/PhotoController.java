package com.sarbondhu.app.ui.common;

import android.app.Application;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.sarbondhu.app.R;
import com.sarbondhu.app.data.repository.DataException;
import com.sarbondhu.app.util.PhotoShrinker;

import java.io.IOException;
import java.util.concurrent.Executor;

/**
 * The photo of one item on a form (a fertilizer, a dealer, the dealer's own profile).
 * Lives in the screen's ViewModel. When the item is already saved a picked photo is uploaded
 * at once; for a new item it is held until the item is created.
 */
public class PhotoController {

    /** Talks to the server for one saved item. */
    public interface Uploader {
        /** @return the stored photo address */
        String upload(byte[] jpeg) throws DataException;

        void remove() throws DataException;
    }

    private final Application app;
    private final Executor executor;
    private final MutableLiveData<String> url = new MutableLiveData<>();
    private final MutableLiveData<byte[]> pending = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private volatile Uploader uploader;
    private volatile String currentUrl;
    private volatile byte[] pendingBytes;

    public PhotoController(Application app, Executor executor) {
        this.app = app;
        this.executor = executor;
    }

    /** Server photo address, or null. */
    public LiveData<String> getUrl() {
        return url;
    }

    /** Photo picked for an item that is not saved yet, or null. */
    public LiveData<byte[]> getPending() {
        return pending;
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    public LiveData<Event<Integer>> getMessage() {
        return message;
    }

    /** The item exists on the server: picked photos are uploaded straight away. */
    public void setUploader(Uploader uploader) {
        this.uploader = uploader;
    }

    /** The photo the item already has, from the server. */
    public void setUrl(String photoUrl) {
        currentUrl = photoUrl;
        url.postValue(photoUrl);
    }

    public boolean hasPhoto() {
        return currentUrl != null || pendingBytes != null;
    }

    public void picked(Uri uri) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        executor.execute(() -> {
            try {
                byte[] jpeg = PhotoShrinker.shrink(app, uri);
                Uploader target = uploader;
                if (target == null) {
                    pendingBytes = jpeg;
                    pending.postValue(jpeg);
                } else {
                    setUrl(target.upload(jpeg));
                    message.postValue(new Event<>(R.string.photo_saved));
                }
            } catch (IOException | RuntimeException e) {
                message.postValue(new Event<>(R.string.error_photo_read));
            } catch (DataException e) {
                message.postValue(new Event<>(Errors.messageFor(e.getReason())));
            } finally {
                busy.postValue(false);
            }
        });
    }

    public void remove() {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        if (pendingBytes != null) {
            pendingBytes = null;
            pending.setValue(null);
            return;
        }
        Uploader target = uploader;
        if (target == null) {
            return;
        }
        busy.setValue(true);
        executor.execute(() -> {
            try {
                target.remove();
                setUrl(null);
                message.postValue(new Event<>(R.string.photo_removed));
            } catch (DataException e) {
                message.postValue(new Event<>(Errors.messageFor(e.getReason())));
            } finally {
                busy.postValue(false);
            }
        });
    }

    /**
     * Called on a background thread right after a new item was created.
     * @return false when a held photo could not be uploaded (the item itself is saved)
     */
    public boolean uploadPending(Uploader newItem) {
        uploader = newItem;
        byte[] jpeg = pendingBytes;
        if (jpeg == null) {
            return true;
        }
        try {
            setUrl(newItem.upload(jpeg));
            pendingBytes = null;
            pending.postValue(null);
            return true;
        } catch (DataException e) {
            return false;
        }
    }
}
