package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import com.sarbondhu.app.data.model.FertilizerDetail;
import com.sarbondhu.app.data.model.FertilizerItem;
import com.sarbondhu.app.data.model.HomeData;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.Fixtures;

import java.io.IOException;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class FertilizerRepositoryTest {

    private MockWebServer server;
    private FertilizerRepository repository;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        repository = new FertilizerRepository(new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient()));
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private void enqueue(int code, String body) {
        server.enqueue(new MockResponse().setResponseCode(code).setBody(body));
    }

    @Test
    public void homeDataListsFertilizersWithShopCountAndLocalWeather() throws Exception {
        enqueue(200, Fixtures.ok("{\"fertilizers\":[" + Fixtures.CLUSTER_UREA + "," + Fixtures.BANGLA_TSP
                + "],\"pagination\":{\"total\":2}}"));

        HomeData home = repository.getHomeData();

        List<FertilizerItem> items = home.getFertilizers();
        assertEquals(2, items.size());
        assertEquals("Mock Urea", items.get(0).getFertilizer().getName());
        assertEquals(3, items.get(0).getShopCount());
        assertEquals(0, items.get(1).getShopCount());
        assertEquals("ঢাকা", home.getWeather().getLocation());
        assertEquals("/api/v1/farmer/fertilizers?limit=100", server.takeRequest().getPath());
    }

    @Test
    public void detailCombinesFertilizerAndShops() throws Exception {
        enqueue(200, Fixtures.ok("{\"fertilizer\":" + Fixtures.CLUSTER_UREA + "}"));
        enqueue(200, Fixtures.ok("{\"dealers\":[" + Fixtures.DEALER_ROW + "],\"pagination\":{}}"));

        FertilizerDetail detail = repository.getFertilizerDetail("f1");

        assertEquals("Mock Urea", detail.getFertilizer().getName());
        assertEquals(1, detail.getShopStocks().size());
        assertEquals("Mock Agro Store", detail.getShopStocks().get(0).getShop().getShopName());
        assertEquals(120.0, detail.getShopStocks().get(0).getQuantity(), 0.0);
        assertEquals(30.0, detail.getShopStocks().get(0).getSellingPrice(), 0.0);
        assertEquals("/api/v1/farmer/fertilizers/f1", server.takeRequest().getPath());
        assertEquals("/api/v1/farmer/fertilizers/f1/dealers?limit=100", server.takeRequest().getPath());
    }

    @Test
    public void detailOfUnknownFertilizerIsNull() throws Exception {
        enqueue(404, "{\"success\":false,\"message\":\"Fertilizer not found\",\"errors\":[]}");

        assertNull(repository.getFertilizerDetail("missing"));
    }

    @Test
    public void serverErrorIsReportedAsIOException() throws Exception {
        enqueue(500, "{\"success\":false,\"message\":\"boom\",\"errors\":[]}");
        try {
            repository.getHomeData();
            fail("expected IOException");
        } catch (IOException expected) {
            // the screen shows its load error
        }
    }
}
