package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.CartLine;
import com.sarbondhu.app.data.model.DealerDashboard;
import com.sarbondhu.app.data.model.DealerStockRow;
import com.sarbondhu.app.data.model.Sale;
import com.sarbondhu.app.data.model.SaleItem;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.ApiException;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The logged-in dealer's sales, through the API. The server knows which dealer is calling from
 * the login token. Blocking: call off the main thread.
 */
public class SaleRepository {

    private static volatile SaleRepository instance;

    private final ApiClient api;

    public SaleRepository(ApiClient api) {
        this.api = api;
    }

    public static SaleRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (SaleRepository.class) {
                if (instance == null) {
                    instance = new SaleRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    /**
     * All-or-nothing sale of every cart line on one invoice. Resending the same {@code requestId}
     * (say after a timeout) returns the first invoice instead of selling twice.
     */
    public Sale createSale(String requestId, String customerName, String customerPhone, List<CartLine> lines)
            throws DataException {
        if (lines == null || lines.isEmpty()) {
            throw new DataException(DataException.Reason.EMPTY_CART);
        }
        JsonObject body = new JsonObject();
        putIfText(body, "requestId", requestId);
        putIfText(body, "buyerName", customerName);
        putIfText(body, "buyerPhone", customerPhone);
        JsonArray items = new JsonArray();
        for (CartLine line : lines) {
            JsonObject item = new JsonObject();
            item.addProperty("fertilizerId", line.getFertilizerId());
            item.addProperty("quantity", line.getQuantity());
            items.add(item);
        }
        body.add("items", items);
        try {
            JsonObject data = api.post("dealer/invoices", body).getAsJsonObject();
            return RemoteMapper.invoice(data.getAsJsonObject("invoice"));
        } catch (ApiException e) {
            throw DataException.from(e);
        } catch (IOException e) {
            throw new DataException(DataException.Reason.NETWORK, e);
        }
    }

    /** Newest first. */
    public List<Sale> getSales() throws IOException {
        JsonObject data = api.get("dealer/invoices?limit=100").getAsJsonObject();
        List<Sale> sales = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "invoices")) {
            sales.add(RemoteMapper.invoice(element.getAsJsonObject()));
        }
        return sales;
    }

    /** Today's and this month's figures, stock the dealer holds and the latest sales. */
    public DealerDashboard getDealerDashboard() throws IOException {
        JsonObject data = api.get("dealer/dashboard").getAsJsonObject();
        JsonObject today = RemoteMapper.obj(data, "today");
        JsonObject month = RemoteMapper.obj(data, "month");
        List<Sale> recent = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "recentInvoices")) {
            recent.add(RemoteMapper.invoice(element.getAsJsonObject()));
        }
        return new DealerDashboard((int) RemoteMapper.num(today, "count"), RemoteMapper.num(today, "revenue"),
                (int) RemoteMapper.num(month, "count"), RemoteMapper.num(month, "revenue"),
                heldStock(data), recent);
    }

    /** Fertilizers the dealer has stock of, to sell. */
    public List<DealerStockRow> getSellableStock() throws IOException {
        List<DealerStockRow> rows = new ArrayList<>();
        for (DealerStockRow row : heldStock(api.get("dealer/dashboard").getAsJsonObject())) {
            if (row.getQuantity() > 0) {
                rows.add(row);
            }
        }
        return rows;
    }

    private static List<DealerStockRow> heldStock(JsonObject data) {
        List<DealerStockRow> rows = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(data, "stock")) {
            DealerStockRow row = RemoteMapper.stockRow(element.getAsJsonObject());
            if (row.hasStock()) {
                rows.add(row);
            }
        }
        return rows;
    }

    private static void putIfText(JsonObject body, String key, String value) {
        if (value != null && !value.trim().isEmpty()) {
            body.addProperty(key, value.trim());
        }
    }

    /** Search by invoice number, customer name/phone or fertilizer name; blank matches all. */
    public static boolean matches(Sale sale, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            return true;
        }
        if (sale.getInvoiceNo().toLowerCase(Locale.ROOT).contains(q)
                || sale.getCustomerName().toLowerCase(Locale.ROOT).contains(q)
                || sale.getCustomerPhone().contains(q)) {
            return true;
        }
        for (SaleItem item : sale.getItems()) {
            if (item.getFertilizerName().toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }
}
