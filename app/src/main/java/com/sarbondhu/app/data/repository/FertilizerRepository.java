package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.FertilizerDetail;
import com.sarbondhu.app.data.model.FertilizerItem;
import com.sarbondhu.app.data.model.HomeData;
import com.sarbondhu.app.data.model.ShopStock;
import com.sarbondhu.app.data.model.Weather;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Fertilizers through the API: farmer screens read the public catalogue, the admin edits it.
 * Blocking: call off the main thread.
 */
public class FertilizerRepository {

    private static volatile FertilizerRepository instance;

    private final ApiClient api;

    public FertilizerRepository(ApiClient api) {
        this.api = api;
    }

    public static FertilizerRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (FertilizerRepository.class) {
                if (instance == null) {
                    instance = new FertilizerRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    /** Active fertilizers with how many shops have each in stock. */
    public List<FertilizerItem> getFertilizerItems() throws IOException {
        JsonObject data = api.get("farmer/fertilizers?limit=100").getAsJsonObject();
        List<FertilizerItem> items = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "fertilizers")) {
            JsonObject json = element.getAsJsonObject();
            items.add(new FertilizerItem(RemoteMapper.fertilizer(json), (int) RemoteMapper.num(json, "dealerCount")));
        }
        return items;
    }

    public HomeData getHomeData() throws IOException {
        return new HomeData(getFertilizerItems(), Weather.defaultWeather());
    }

    /** Admin list: active fertilizers only (deleting one deactivates it). */
    public List<Fertilizer> getAllFertilizers() throws IOException {
        JsonObject data = api.get("admin/fertilizers?isActive=true&limit=100").getAsJsonObject();
        List<Fertilizer> fertilizers = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "fertilizers")) {
            fertilizers.add(RemoteMapper.fertilizer(element.getAsJsonObject()));
        }
        return fertilizers;
    }

    /** Returns null when no fertilizer has the id. */
    public Fertilizer getFertilizer(String id) throws IOException {
        try {
            return RemoteMapper.fertilizer(api.get("admin/fertilizers/" + id).getAsJsonObject()
                    .getAsJsonObject("fertilizer"));
        } catch (ApiException e) {
            if (e.getStatus() == 404 || e.getStatus() == 400) {
                return null;
            }
            throw e;
        }
    }

    /** Creates the fertilizer and returns its new id. */
    public String addFertilizer(Fertilizer draft) throws DataException {
        try {
            JsonElement data = api.post("admin/fertilizers", body(draft));
            return RemoteMapper.str(RemoteMapper.obj(data.getAsJsonObject(), "fertilizer"), "_id");
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    public void updateFertilizer(Fertilizer edited) throws DataException {
        send("PATCH", "admin/fertilizers/" + edited.getId(), body(edited));
    }

    /** Deactivates it on the server; sales history keeps pointing at it. */
    public void deleteFertilizer(String id) throws DataException {
        send("DELETE", "admin/fertilizers/" + id, null);
    }

    /** Admin sets the fertilizer's bag photo; returns the stored photo address. */
    public String uploadImage(String id, byte[] jpeg) throws DataException {
        try {
            JsonElement data = api.upload("admin/fertilizers/" + id + "/image", "image", jpeg);
            return RemoteMapper.photoUrl(RemoteMapper.obj(data.getAsJsonObject(), "fertilizer"), "image");
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    /** Admin removes the fertilizer's photo. */
    public void removeImage(String id) throws DataException {
        send("DELETE", "admin/fertilizers/" + id + "/image", null);
    }

    private void send(String method, String path, JsonObject body) throws DataException {
        try {
            switch (method) {
                case "POST":
                    api.post(path, body);
                    break;
                case "PATCH":
                    api.patch(path, body);
                    break;
                default:
                    api.delete(path);
            }
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    static JsonObject body(Fertilizer fertilizer) {
        JsonObject body = new JsonObject();
        body.addProperty("name", fertilizer.getName());
        body.addProperty("type", fertilizer.getType().isEmpty() ? "Other" : fertilizer.getType());
        body.addProperty("category", fertilizer.getCategory());
        body.addProperty("npkRatio", fertilizer.getNpkRatio());
        body.addProperty("description", fertilizer.getDescription());
        body.addProperty("usage", fertilizer.getUsage());
        JsonArray crops = new JsonArray();
        for (String crop : fertilizer.getRecommendedCrops()) {
            crops.add(crop);
        }
        body.add("recommendedCrops", crops);
        body.addProperty("pricePerUnit", fertilizer.getUnitPrice());
        body.addProperty("unit", RemoteMapper.unitCode(fertilizer.getUnit()));
        return body;
    }

    /** Returns null when no active fertilizer has the given id. */
    public FertilizerDetail getFertilizerDetail(String fertilizerId) throws IOException {
        JsonObject fertilizerJson;
        try {
            fertilizerJson = api.get("farmer/fertilizers/" + fertilizerId).getAsJsonObject()
                    .getAsJsonObject("fertilizer");
        } catch (ApiException e) {
            if (e.getStatus() == 404 || e.getStatus() == 400) {
                return null;
            }
            throw e;
        }
        JsonObject dealersJson = api.get("farmer/fertilizers/" + fertilizerId + "/dealers?limit=100")
                .getAsJsonObject();
        List<ShopStock> shops = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(dealersJson, "dealers")) {
            JsonObject row = element.getAsJsonObject();
            shops.add(new ShopStock(RemoteMapper.shop(row.getAsJsonObject("dealer")),
                    RemoteMapper.num(row, "availableQuantity"), RemoteMapper.num(row, "sellingPrice")));
        }
        shops.sort((a, b) -> Double.compare(b.getQuantity(), a.getQuantity()));
        return new FertilizerDetail(RemoteMapper.fertilizer(fertilizerJson), shops);
    }
}
