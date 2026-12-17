package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Dealers through the API: the admin manages every dealer, a dealer reads their own profile and
 * changes their own password. Blocking: call off the main thread.
 */
public class DealerRepository {

    private static volatile DealerRepository instance;

    private final ApiClient api;

    public DealerRepository(ApiClient api) {
        this.api = api;
    }

    public static DealerRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (DealerRepository.class) {
                if (instance == null) {
                    instance = new DealerRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    public List<Shop> getAllDealers() throws IOException {
        JsonObject data = api.get("admin/dealers?limit=100").getAsJsonObject();
        List<Shop> dealers = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "dealers")) {
            dealers.add(RemoteMapper.dealerAccount(element.getAsJsonObject()));
        }
        return dealers;
    }

    /** Returns null when no dealer has the id. */
    public Shop getDealer(String id) throws IOException {
        try {
            return RemoteMapper.dealerAccount(api.get("admin/dealers/" + id).getAsJsonObject()
                    .getAsJsonObject("dealer"));
        } catch (ApiException e) {
            if (e.getStatus() == 404 || e.getStatus() == 400) {
                return null;
            }
            throw e;
        }
    }

    /** Creates the dealer's login account and shop together; returns the new dealer. */
    public Shop addDealer(Shop draft, String password) throws DataException {
        JsonObject body = body(draft);
        body.addProperty("password", password);
        return RemoteMapper.dealerAccount(send("POST", "admin/dealers", body).getAsJsonObject("dealer"));
    }

    public void updateDealer(Shop edited) throws DataException {
        send("PATCH", "admin/dealers/" + edited.getId(), body(edited));
    }

    public void setActive(String id, boolean active) throws DataException {
        JsonObject body = new JsonObject();
        body.addProperty("isActive", active);
        send("PATCH", "admin/dealers/" + id, body);
    }

    public void resetPassword(String id, String newPassword) throws DataException {
        JsonObject body = new JsonObject();
        body.addProperty("newPassword", newPassword);
        send("PATCH", "admin/dealers/" + id + "/password", body);
    }

    /** The logged-in dealer's own shop. */
    public Shop getOwnProfile() throws IOException {
        JsonObject data = api.get("dealer/profile").getAsJsonObject();
        return RemoteMapper.shop(data.getAsJsonObject("dealer"));
    }

    /** The logged-in user changes their own password; the current one must match. */
    public void changePassword(String currentPassword, String newPassword) throws DataException {
        JsonObject body = new JsonObject();
        body.addProperty("currentPassword", currentPassword);
        body.addProperty("newPassword", newPassword);
        send("PATCH", "auth/password", body);
    }

    /** Admin sets a dealer's face photo; returns the stored photo address. */
    public String uploadPhoto(String dealerId, byte[] jpeg) throws DataException {
        return upload("admin/dealers/" + dealerId + "/photo", jpeg);
    }

    /** Admin removes a dealer's photo. */
    public void removePhoto(String dealerId) throws DataException {
        delete("admin/dealers/" + dealerId + "/photo");
    }

    /** The logged-in dealer sets their own photo; returns the stored photo address. */
    public String uploadOwnPhoto(byte[] jpeg) throws DataException {
        return upload("dealer/profile/picture", jpeg);
    }

    /** The logged-in dealer removes their own photo. Having none already is fine. */
    public void removeOwnPhoto() throws DataException {
        try {
            delete("dealer/profile/picture");
        } catch (DataException e) {
            if (e.getReason() != DataException.Reason.NOT_FOUND) {
                throw e;
            }
        }
    }

    private String upload(String path, byte[] jpeg) throws DataException {
        try {
            JsonElement data = api.upload(path, "profilePicture", jpeg);
            return RemoteMapper.photoUrl(data.getAsJsonObject(), "profilePicture");
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    private void delete(String path) throws DataException {
        try {
            api.delete(path);
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    private JsonObject send(String method, String path, JsonObject body) throws DataException {
        try {
            JsonElement data = "POST".equals(method) ? api.post(path, body) : api.patch(path, body);
            return data != null && data.isJsonObject() ? data.getAsJsonObject() : new JsonObject();
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    /** The login phone is also the shop's contact phone farmers see. */
    private static JsonObject body(Shop shop) {
        JsonObject body = new JsonObject();
        body.addProperty("name", shop.getOwnerName());
        body.addProperty("phone", shop.getPhone());
        body.addProperty("contactPhone", shop.getPhone());
        body.addProperty("shopName", shop.getShopName());
        body.addProperty("licenseNumber", shop.getLicenseNumber());
        body.addProperty("shopAddress", shop.getAddress());
        body.addProperty("district", shop.getDistrict());
        body.addProperty("upazila", shop.getUpazila());
        return body;
    }
}
