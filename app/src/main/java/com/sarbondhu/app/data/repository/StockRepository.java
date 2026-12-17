package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.DealerStockRow;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The admin sets and adjusts each dealer's stock through the API. Blocking: call off the main thread. */
public class StockRepository {

    private static volatile StockRepository instance;

    private final ApiClient api;

    public StockRepository(ApiClient api) {
        this.api = api;
    }

    public static StockRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (StockRepository.class) {
                if (instance == null) {
                    instance = new StockRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    /** Every active fertilizer with this dealer's quantity and price. */
    public List<DealerStockRow> getDealerStock(String shopId) throws IOException {
        JsonObject data = api.get("admin/dealers/" + shopId + "/stock").getAsJsonObject();
        List<DealerStockRow> rows = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "stock")) {
            rows.add(RemoteMapper.stockRow(element.getAsJsonObject()));
        }
        return rows;
    }

    public void setStock(String shopId, String fertilizerId, double quantity, double sellingPrice)
            throws DataException {
        if (!Double.isFinite(quantity) || !Double.isFinite(sellingPrice) || sellingPrice < 0) {
            throw new DataException(DataException.Reason.INVALID_AMOUNT);
        }
        if (quantity < 0) {
            throw new DataException(DataException.Reason.NEGATIVE_STOCK);
        }
        JsonObject body = new JsonObject();
        body.addProperty("quantity", quantity);
        body.addProperty("sellingPrice", sellingPrice);
        try {
            api.put(path(shopId, fertilizerId), body);
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    /** Adds (positive delta) or removes (negative delta) stock. */
    public void adjustStock(String shopId, String fertilizerId, double delta) throws DataException {
        if (!Double.isFinite(delta) || delta == 0) {
            throw new DataException(DataException.Reason.INVALID_AMOUNT);
        }
        JsonObject body = new JsonObject();
        body.addProperty("delta", delta);
        try {
            api.post(path(shopId, fertilizerId) + "/adjust", body);
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    private static String path(String shopId, String fertilizerId) {
        return "admin/dealers/" + shopId + "/stock/" + fertilizerId;
    }
}
