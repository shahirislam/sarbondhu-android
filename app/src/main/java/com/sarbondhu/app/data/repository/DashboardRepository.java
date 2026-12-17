package com.sarbondhu.app.data.repository;

import android.content.Context;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.ActivityEntry;
import com.sarbondhu.app.data.model.DashboardData;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.LowStockRow;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The admin dashboard: report counts, low stock and the latest activity. Blocking. */
public class DashboardRepository {

    private static final int RECENT_ACTIVITY = 10;

    private static volatile DashboardRepository instance;

    private final ApiClient api;

    public DashboardRepository(ApiClient api) {
        this.api = api;
    }

    public static DashboardRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (DashboardRepository.class) {
                if (instance == null) {
                    instance = new DashboardRepository(ApiClient.get());
                }
            }
        }
        return instance;
    }

    public DashboardData getDashboard() throws IOException {
        JsonObject report = api.get("admin/reports/dashboard").getAsJsonObject();
        JsonObject counts = RemoteMapper.obj(report, "counts");
        List<LowStockRow> lowStock = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(report, "lowStock")) {
            JsonObject row = element.getAsJsonObject();
            JsonObject dealer = RemoteMapper.obj(row, "dealer");
            JsonObject fertilizer = RemoteMapper.obj(row, "fertilizer");
            Shop shop = RemoteMapper.shop(dealer == null ? new JsonObject() : dealer);
            Fertilizer item = RemoteMapper.fertilizer(fertilizer == null ? new JsonObject() : fertilizer);
            lowStock.add(new LowStockRow(shop, item, RemoteMapper.num(row, "quantity")));
        }

        JsonObject log = api.get("admin/activity?limit=" + RECENT_ACTIVITY).getAsJsonObject();
        List<ActivityEntry> activity = new ArrayList<>();
        for (JsonElement element : RemoteMapper.arr(log, "activities")) {
            activity.add(RemoteMapper.activity(element.getAsJsonObject()));
        }
        return new DashboardData((int) RemoteMapper.num(counts, "activeFertilizers"),
                (int) RemoteMapper.num(counts, "activeDealers"),
                RemoteMapper.num(RemoteMapper.obj(report, "stock"), "totalDealerStock"), lowStock, activity);
    }
}
