package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;

import com.sarbondhu.app.data.model.ActivityEntry;
import com.sarbondhu.app.data.model.DashboardData;
import com.sarbondhu.app.data.remote.MockServer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DashboardRepositoryTest {

    private final MockServer mock = new MockServer();
    private DashboardRepository repository;

    @Before
    public void setUp() throws Exception {
        repository = new DashboardRepository(mock.start());
    }

    @After
    public void tearDown() throws Exception {
        mock.stop();
    }

    @Test
    public void mapsCountsStockLowStockAndActivity() throws Exception {
        mock.ok("{\"counts\":{\"activeFertilizers\":4,\"activeDealers\":3},"
                + "\"lowStock\":[{\"dealer\":{\"_id\":\"d3\",\"shopName\":\"Narayanganj\"},"
                + "\"fertilizer\":{\"_id\":\"f4\",\"name\":\"Mock DAP\",\"unit\":\"kg\"},\"quantity\":35}],"
                + "\"stock\":{\"totalCentralStock\":830,\"totalDealerStock\":628}}");
        mock.ok("{\"activities\":["
                + "{\"action\":\"sale_created\",\"targetName\":\"SB-0001\",\"createdAt\":\"2026-12-18T04:30:00.000Z\"},"
                + "{\"action\":\"fertilizer_updated\",\"targetName\":\"Mock Urea\",\"createdAt\":\"2026-12-17T04:30:00.000Z\"},"
                + "{\"action\":\"dealer_created\",\"targetName\":\"Mock Agro\",\"createdAt\":\"2026-12-16T04:30:00.000Z\"}]}");

        DashboardData data = repository.getDashboard();

        assertEquals(4, data.getFertilizerCount());
        assertEquals(3, data.getActiveDealerCount());
        assertEquals(628.0, data.getTotalStock(), 0.0);
        assertEquals(1, data.getLowStock().size());
        assertEquals("Narayanganj", data.getLowStock().get(0).getShop().getShopName());
        assertEquals("কেজি", data.getLowStock().get(0).getFertilizer().getUnit());
        assertEquals(35.0, data.getLowStock().get(0).getQuantity(), 0.0);
        assertEquals(3, data.getRecentActivity().size());
        ActivityEntry first = data.getRecentActivity().get(0);
        assertEquals("sale_created", first.getAction());
        assertEquals("SB-0001", first.getTargetName());
        assertEquals(1797568200000L, first.getTimestamp());
        assertEquals("/api/v1/admin/reports/dashboard", mock.take().getPath());
        assertEquals("/api/v1/admin/activity?limit=10", mock.take().getPath());
    }
}
