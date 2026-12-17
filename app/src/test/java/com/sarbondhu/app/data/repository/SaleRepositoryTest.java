package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sarbondhu.app.data.model.CartLine;
import com.sarbondhu.app.data.model.DealerDashboard;
import com.sarbondhu.app.data.model.DealerStockRow;
import com.sarbondhu.app.data.model.Sale;
import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.Fixtures;
import com.sarbondhu.app.data.remote.RemoteMapper;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class SaleRepositoryTest {

    private MockWebServer server;
    private SaleRepository repository;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        repository = new SaleRepository(new ApiClient(server.url("/api/v1/").toString(), new OkHttpClient()));
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private void enqueue(int code, String body) {
        server.enqueue(new MockResponse().setResponseCode(code).setBody(body));
    }

    @Test
    public void createSalePostsItemsAndReturnsInvoice() throws Exception {
        enqueue(201, Fixtures.ok("{\"invoice\":" + Fixtures.INVOICE + "}"));

        Sale sale = repository.createSale("req-1", " করিম ", "",
                Arrays.asList(new CartLine("f1", 10), new CartLine("f2", 5)));

        assertEquals("SB-0001", sale.getInvoiceNo());
        assertEquals(525.0, sale.getTotal(), 0.0);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/dealer/invoices", request.getPath());
        JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals("করিম", body.get("buyerName").getAsString());
        assertEquals("req-1", body.get("requestId").getAsString());
        assertFalse(body.has("buyerPhone"));
        assertEquals("f2", body.getAsJsonArray("items").get(1).getAsJsonObject().get("fertilizerId").getAsString());
        assertEquals(5.0, body.getAsJsonArray("items").get(1).getAsJsonObject().get("quantity").getAsDouble(), 0.0);
    }

    @Test
    public void insufficientStockIsReported() throws Exception {
        enqueue(400, "{\"success\":false,\"message\":\"Insufficient available stock\","
                + "\"errors\":[{\"field\":\"items[1].quantity\",\"message\":\"Insufficient available stock\"}]}");
        try {
            repository.createSale("req-1", "", "", Collections.singletonList(new CartLine("f1", 999)));
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.INSUFFICIENT_STOCK, e.getReason());
        }
    }

    @Test
    public void emptyCartIsRejectedWithoutCallingServer() throws Exception {
        try {
            repository.createSale("req-1", "", "", Collections.emptyList());
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.EMPTY_CART, e.getReason());
        }
        assertEquals(0, server.getRequestCount());
    }

    @Test
    public void networkFailureDuringSaleIsNetworkReason() throws Exception {
        server.shutdown();
        try {
            repository.createSale("req-1", "", "", Collections.singletonList(new CartLine("f1", 1)));
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.NETWORK, e.getReason());
        }
    }

    @Test
    public void salesHistoryComesFromInvoices() throws Exception {
        enqueue(200, Fixtures.ok("{\"invoices\":[" + Fixtures.INVOICE + "],\"pagination\":{\"total\":1}}"));

        List<Sale> sales = repository.getSales();

        assertEquals(1, sales.size());
        assertEquals("SB-0001", sales.get(0).getInvoiceNo());
        assertEquals("/api/v1/dealer/invoices?limit=100", server.takeRequest().getPath());
    }

    @Test
    public void dashboardMapsFiguresStockAndRecentSales() throws Exception {
        enqueue(200, Fixtures.ok("{\"today\":{\"count\":1,\"revenue\":525},\"month\":{\"count\":4,\"revenue\":1405},"
                + "\"stock\":[" + Fixtures.STOCK_ROW + "," + Fixtures.EMPTY_STOCK_ROW + "],"
                + "\"recentInvoices\":[" + Fixtures.INVOICE + "]}"));

        DealerDashboard dashboard = repository.getDealerDashboard();

        assertEquals(1, dashboard.getTodayCount());
        assertEquals(525.0, dashboard.getTodayRevenue(), 0.0);
        assertEquals(4, dashboard.getMonthCount());
        assertEquals(1405.0, dashboard.getMonthRevenue(), 0.0);
        assertEquals(1, dashboard.getStock().size());
        assertEquals(1, dashboard.getRecentSales().size());
    }

    @Test
    public void sellableStockSkipsEmptyRows() throws Exception {
        enqueue(200, Fixtures.ok("{\"today\":{},\"month\":{},\"stock\":[" + Fixtures.STOCK_ROW + ","
                + Fixtures.EMPTY_STOCK_ROW + "],\"recentInvoices\":[]}"));

        List<DealerStockRow> rows = repository.getSellableStock();

        assertEquals(1, rows.size());
        assertEquals("f1", rows.get(0).getFertilizer().getId());
    }

    @Test
    public void searchMatchesInvoiceCustomerAndFertilizer() {
        Sale sale = RemoteMapper.invoice(JsonParser.parseString(Fixtures.INVOICE).getAsJsonObject());

        assertTrue(SaleRepository.matches(sale, "sb-0001"));
        assertTrue(SaleRepository.matches(sale, "করিম"));
        assertTrue(SaleRepository.matches(sale, "urea"));
        assertTrue(SaleRepository.matches(sale, "  "));
        assertFalse(SaleRepository.matches(sale, "জিপসাম"));
    }
}
