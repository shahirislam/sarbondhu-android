package com.sarbondhu.app.data.repository;

import java.util.Objects;

import android.content.Context;

import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.FertilizerDetail;
import com.sarbondhu.app.data.model.FertilizerItem;
import com.sarbondhu.app.data.model.HomeData;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.model.ShopStock;
import com.sarbondhu.app.data.model.Stock;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.Weather;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;
import com.sarbondhu.app.data.source.DataLoader;
import com.sarbondhu.app.data.store.MockDataStore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Single access point for fertilizer data. Methods are blocking — call them off the main thread.
 * Farmer screens read from the API; admin editing still uses the mock store until it is moved over.
 */
public class FertilizerRepository {

    private static volatile FertilizerRepository instance;

    private final MockDataStore store;
    private final ApiClient api;

    public FertilizerRepository(MockDataStore store) {
        this(store, null);
    }

    public FertilizerRepository(ApiClient api) {
        this(null, api);
    }

    public FertilizerRepository(MockDataStore store, ApiClient api) {
        this.store = store;
        this.api = api;
    }

    public FertilizerRepository(DataLoader loader) {
        this(new MockDataStore(loader));
    }

    public static FertilizerRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (FertilizerRepository.class) {
                if (instance == null) {
                    instance = new FertilizerRepository(MockDataStore.getInstance(context), ApiClient.get());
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

    public List<Fertilizer> getAllFertilizers() throws IOException {
        synchronized (store) {
            store.ensureLoaded();
            return new ArrayList<>(store.fertilizers());
        }
    }

    /** Returns null when no fertilizer has the given id. */
    public Fertilizer getFertilizer(String id) throws IOException {
        synchronized (store) {
            store.ensureLoaded();
            int index = indexOf(id);
            return index < 0 ? null : store.fertilizers().get(index);
        }
    }

    /** Adds a fertilizer; the draft's id is ignored and a new one assigned. */
    public Fertilizer addFertilizer(Fertilizer draft) throws IOException {
        synchronized (store) {
            store.ensureLoaded();
            Fertilizer created = draft.withId(store.nextFertilizerId());
            store.fertilizers().add(created);
            ActivityLog.add(store, "নতুন সার যোগ: " + created.getName());
            return created;
        }
    }

    public void updateFertilizer(Fertilizer edited) throws IOException, DataException {
        synchronized (store) {
            store.ensureLoaded();
            int index = indexOf(edited.getId());
            if (index < 0) {
                throw new DataException(DataException.Reason.NOT_FOUND);
            }
            store.fertilizers().set(index, edited);
            ActivityLog.add(store, "সার হালনাগাদ: " + edited.getName());
        }
    }

    /** Removes the fertilizer and every dealer's stock of it. */
    public void deleteFertilizer(String id) throws IOException, DataException {
        synchronized (store) {
            store.ensureLoaded();
            int index = indexOf(id);
            if (index < 0) {
                throw new DataException(DataException.Reason.NOT_FOUND);
            }
            Fertilizer removed = store.fertilizers().remove(index);
            store.stocks().removeIf(stock -> Objects.equals(stock.getFertilizerId(), id));
            ActivityLog.add(store, "সার মুছে ফেলা: " + removed.getName());
        }
    }

    private int indexOf(String id) {
        List<Fertilizer> fertilizers = store.fertilizers();
        for (int i = 0; i < fertilizers.size(); i++) {
            if (Objects.equals(fertilizers.get(i).getId(), id)) {
                return i;
            }
        }
        return -1;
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
