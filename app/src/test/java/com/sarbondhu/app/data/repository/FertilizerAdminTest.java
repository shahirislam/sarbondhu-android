package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.remote.Fixtures;
import com.sarbondhu.app.data.remote.MockServer;

import java.util.Arrays;
import java.util.List;

import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class FertilizerAdminTest {

    private final MockServer mock = new MockServer();
    private FertilizerRepository repository;

    @Before
    public void setUp() throws Exception {
        repository = new FertilizerRepository(mock.start());
    }

    @After
    public void tearDown() throws Exception {
        mock.stop();
    }

    private static Fertilizer draft(String id) {
        return new Fertilizer(id, "ইউরিয়া", "Urea", "নাইট্রোজেন জাতীয় সার", "৪৬-০-০", "বর্ণনা",
                "উপরি প্রয়োগ", Arrays.asList("ধান", "গম"), 27, "কেজি");
    }

    @Test
    public void listsActiveFertilizers() throws Exception {
        mock.ok("{\"fertilizers\":[" + Fixtures.CLUSTER_UREA + "," + Fixtures.BANGLA_TSP + "]}");

        List<Fertilizer> all = repository.getAllFertilizers();

        assertEquals(2, all.size());
        assertEquals("বস্তা", all.get(1).getUnit());
        assertEquals("/api/v1/admin/fertilizers?isActive=true&limit=100", mock.take().getPath());
    }

    @Test
    public void addSendsUnitCodeAndType() throws Exception {
        mock.ok("{\"fertilizer\":" + Fixtures.CLUSTER_UREA + "}");

        assertEquals("f1", repository.addFertilizer(draft(null)));

        RecordedRequest request = mock.take();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/admin/fertilizers", request.getPath());
        JsonObject body = MockServer.body(request);
        assertEquals("kg", body.get("unit").getAsString());
        assertEquals("Urea", body.get("type").getAsString());
        assertEquals("৪৬-০-০", body.get("npkRatio").getAsString());
        assertEquals(27.0, body.get("pricePerUnit").getAsDouble(), 0.0);
        assertEquals(2, body.getAsJsonArray("recommendedCrops").size());
    }

    @Test
    public void updatePatchesById() throws Exception {
        mock.ok("{\"fertilizer\":" + Fixtures.CLUSTER_UREA + "}");

        repository.updateFertilizer(draft("f1"));

        RecordedRequest request = mock.take();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/admin/fertilizers/f1", request.getPath());
    }

    @Test
    public void deleteDeactivates() throws Exception {
        mock.ok("{}");

        repository.deleteFertilizer("f1");

        RecordedRequest request = mock.take();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/admin/fertilizers/f1", request.getPath());
    }

    @Test
    public void missingFertilizerIsNotFound() throws Exception {
        mock.fail(404, "Fertilizer not found", null);
        try {
            repository.updateFertilizer(draft("gone"));
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.NOT_FOUND, e.getReason());
        }
    }
}
