package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.DealerStockRow;
import com.sarbondhu.app.data.remote.Fixtures;
import com.sarbondhu.app.data.remote.MockServer;

import java.util.List;

import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class StockRepositoryTest {

    private final MockServer mock = new MockServer();
    private StockRepository repository;

    @Before
    public void setUp() throws Exception {
        repository = new StockRepository(mock.start());
    }

    @After
    public void tearDown() throws Exception {
        mock.stop();
    }

    @Test
    public void dealerStockListsEveryFertilizer() throws Exception {
        mock.ok("{\"stock\":[" + Fixtures.STOCK_ROW + "," + Fixtures.EMPTY_STOCK_ROW + "]}");

        List<DealerStockRow> rows = repository.getDealerStock("d1");

        assertEquals(2, rows.size());
        assertFalse(rows.get(1).hasStock());
        assertEquals("/api/v1/admin/dealers/d1/stock", mock.take().getPath());
    }

    @Test
    public void setStockPutsQuantityAndPrice() throws Exception {
        mock.ok("{\"quantity\":50,\"sellingPrice\":28}");

        repository.setStock("d1", "f1", 50, 28);

        RecordedRequest request = mock.take();
        assertEquals("PUT", request.getMethod());
        assertEquals("/api/v1/admin/dealers/d1/stock/f1", request.getPath());
        JsonObject body = MockServer.body(request);
        assertEquals(50.0, body.get("quantity").getAsDouble(), 0.0);
        assertEquals(28.0, body.get("sellingPrice").getAsDouble(), 0.0);
    }

    @Test
    public void negativeQuantityIsRejectedLocally() throws Exception {
        try {
            repository.setStock("d1", "f1", -1, 28);
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.NEGATIVE_STOCK, e.getReason());
        }
        assertEquals(0, mock.server.getRequestCount());
    }

    @Test
    public void adjustPostsSignedDelta() throws Exception {
        mock.ok("{\"quantity\":80}");

        repository.adjustStock("d1", "f1", -10);

        RecordedRequest request = mock.take();
        assertEquals("/api/v1/admin/dealers/d1/stock/f1/adjust", request.getPath());
        assertEquals(-10.0, MockServer.body(request).get("delta").getAsDouble(), 0.0);
    }

    @Test
    public void adjustBelowZeroIsNegativeStock() throws Exception {
        mock.fail(400, "Stock cannot go below zero", "delta");
        try {
            repository.adjustStock("d1", "f1", -999);
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.NEGATIVE_STOCK, e.getReason());
        }
    }
}
