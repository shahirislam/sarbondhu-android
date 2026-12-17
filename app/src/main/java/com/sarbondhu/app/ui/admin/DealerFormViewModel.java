package com.sarbondhu.app.ui.admin;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.sarbondhu.app.ui.common.PhotoController;
import com.sarbondhu.app.R;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.repository.DataException;
import com.sarbondhu.app.data.repository.DealerRepository;
import com.sarbondhu.app.ui.common.Errors;
import com.sarbondhu.app.util.NumberInput;
import com.sarbondhu.app.ui.common.Event;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DealerFormViewModel extends AndroidViewModel {

    public enum Field { SHOP_NAME, OWNER_NAME, PHONE, DISTRICT, UPAZILA, ADDRESS, LICENSE, PASSWORD }

    static final int MIN_PASSWORD_LENGTH = 8;
    /** 11-digit Bangladeshi mobile number, optionally with +88. */
    private static final String PHONE_PATTERN = "^01[3-9]\\d{8}$";

    /** True for 01XXXXXXXXX; normalise with {@link NumberInput#toLocalPhone} first. */
    static boolean isValidPhone(String phone) {
        return phone != null && phone.matches(PHONE_PATTERN);
    }

    private final DealerRepository repository;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Shop> existing = new MutableLiveData<>();
    private final MutableLiveData<Map<Field, Integer>> fieldErrors = new MutableLiveData<>();
    /** Message to show before closing the screen. */
    private final MutableLiveData<Event<Integer>> done = new MutableLiveData<>();
    /** Message to show while staying on the screen. */
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final PhotoController photo;
    private String dealerId;
    private boolean started;

    public DealerFormViewModel(@NonNull Application application) {
        super(application);
        repository = DealerRepository.getInstance(application);
        photo = new PhotoController(application, executor);
    }

    public PhotoController getPhoto() {
        return photo;
    }

    private PhotoController.Uploader uploaderFor(String id) {
        return new PhotoController.Uploader() {
            @Override
            public String upload(byte[] jpeg) throws DataException {
                return repository.uploadPhoto(id, jpeg);
            }

            @Override
            public void remove() throws DataException {
                repository.removePhoto(id);
            }
        };
    }

    public LiveData<Shop> getExisting() {
        return existing;
    }

    public LiveData<Map<Field, Integer>> getFieldErrors() {
        return fieldErrors;
    }

    public LiveData<Event<Integer>> getDone() {
        return done;
    }

    public LiveData<Event<Integer>> getMessage() {
        return message;
    }

    /** True while a save is running; further taps are ignored. */
    public LiveData<Boolean> getSaving() {
        return saving;
    }

    /** @param id null for a new dealer */
    public void start(String id) {
        if (started) {
            return;
        }
        started = true;
        dealerId = id;
        if (id == null) {
            return;
        }
        photo.setUploader(uploaderFor(id));
        executor.execute(() -> {
            try {
                Shop shop = repository.getDealer(id);
                if (shop == null) {
                    message.postValue(new Event<>(R.string.error_not_found_item));
                } else {
                    photo.setUrl(shop.getPhotoUrl());
                    existing.postValue(shop);
                }
            } catch (IOException e) {
                message.postValue(new Event<>(R.string.error_load_data));
            }
        });
    }

    public void save(String shopName, String ownerName, String phoneText, String district,
                     String upazila, String address, String licenseNumber, String password,
                     boolean active) {
        if (Boolean.TRUE.equals(saving.getValue())) {
            return;
        }
        String phone = NumberInput.toLocalPhone(phoneText);
        Map<Field, Integer> errors = new EnumMap<>(Field.class);
        require(errors, Field.SHOP_NAME, shopName);
        require(errors, Field.OWNER_NAME, ownerName);
        if (!isValidPhone(phone)) {
            errors.put(Field.PHONE, R.string.error_invalid_phone);
        }
        require(errors, Field.DISTRICT, district);
        require(errors, Field.UPAZILA, upazila);
        minLength(errors, Field.OWNER_NAME, ownerName, 2);
        minLength(errors, Field.SHOP_NAME, shopName, 2);
        require(errors, Field.ADDRESS, address);
        minLength(errors, Field.ADDRESS, address, 5);
        require(errors, Field.LICENSE, licenseNumber);
        minLength(errors, Field.LICENSE, licenseNumber, 2);
        if (dealerId == null && password.length() < MIN_PASSWORD_LENGTH) {
            errors.put(Field.PASSWORD, R.string.error_password_short);
        }
        fieldErrors.setValue(errors);
        if (!errors.isEmpty()) {
            return;
        }

        Shop shop = new Shop(dealerId, shopName.trim(), ownerName.trim(), phone, district.trim(),
                upazila.trim(), address.trim(), licenseNumber.trim(), active);
        Shop before = existing.getValue();
        saving.setValue(true);
        executor.execute(() -> {
            try {
                boolean photoSaved = true;
                if (dealerId == null) {
                    Shop created = repository.addDealer(shop, password);
                    if (!active) {
                        repository.setActive(created.getId(), false);
                    }
                    photoSaved = photo.uploadPending(uploaderFor(created.getId()));
                } else {
                    repository.updateDealer(shop);
                    if (before == null || before.isActive() != active) {
                        repository.setActive(dealerId, active);
                    }
                }
                done.postValue(new Event<>(photoSaved ? R.string.saved : R.string.saved_without_photo));
            } catch (DataException e) {
                Map<Field, Integer> taken = new EnumMap<>(Field.class);
                if (e.getReason() == DataException.Reason.PHONE_TAKEN) {
                    taken.put(Field.PHONE, R.string.error_phone_taken);
                    fieldErrors.postValue(taken);
                } else if (e.getReason() == DataException.Reason.LICENSE_TAKEN) {
                    taken.put(Field.LICENSE, R.string.error_license_taken);
                    fieldErrors.postValue(taken);
                } else {
                    message.postValue(new Event<>(Errors.messageFor(e.getReason())));
                }
                saving.postValue(false);
            }
        });
    }

    /** @return an error message to show in the dialog, or 0 when the reset was started */
    public int resetPassword(String newPassword) {
        if (newPassword.length() < MIN_PASSWORD_LENGTH) {
            return R.string.error_password_short;
        }
        executor.execute(() -> {
            try {
                repository.resetPassword(dealerId, newPassword);
                message.postValue(new Event<>(R.string.password_reset_done));
            } catch (DataException e) {
                message.postValue(new Event<>(Errors.messageFor(e.getReason())));
            }
        });
        return 0;
    }

    /** Same minimum lengths the server checks, so the common mistakes get a field error here. */
    private static void minLength(Map<Field, Integer> errors, Field field, String value, int min) {
        if (!errors.containsKey(field) && !value.trim().isEmpty() && value.trim().length() < min) {
            errors.put(field, min == 5 ? R.string.error_too_short_5 : R.string.error_too_short_2);
        }
    }

    private static void require(Map<Field, Integer> errors, Field field, String value) {
        if (value.trim().isEmpty()) {
            errors.put(field, R.string.error_required);
        }
    }

    @Override
    protected void onCleared() {
        executor.shutdownNow();
    }
}
