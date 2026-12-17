package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.Shop;
import com.sarbondhu.app.data.remote.MockServer;

import java.util.List;

import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DealerRepositoryTest {

    private static final String DEALER = "{\"_id\":\"d1\",\"shopName\":\"Mock Agro\",\"licenseNumber\":\"LIC-1\","
            + "\"shopAddress\":\"Mirpur\",\"district\":\"ঢাকা\",\"upazila\":\"মিরপুর\",\"contactPhone\":\"01700000000\","
            + "\"user\":{\"name\":\"Karim\",\"phone\":\"01810000001\",\"isActive\":false}}";

    private final MockServer mock = new MockServer();
    private DealerRepository repository;

    @Before
    public void setUp() throws Exception {
        repository = new DealerRepository(mock.start());
    }

    @After
    public void tearDown() throws Exception {
        mock.stop();
    }

    private static Shop draft(String id) {
        return new Shop(id, "নতুন দোকান", "রহিম", "01999999999", "ঢাকা", "সাভার", "বাজার রোড", "LIC-9", true);
    }

    @Test
    public void listMapsLoginPhoneLicenceAndActive() throws Exception {
        mock.ok("{\"dealers\":[" + DEALER + "]}");

        List<Shop> dealers = repository.getAllDealers();

        Shop shop = dealers.get(0);
        assertEquals("LIC-1", shop.getLicenseNumber());
        assertEquals("01810000001", shop.getPhone());
        assertFalse(shop.isActive());
        assertEquals("/api/v1/admin/dealers?limit=100", mock.take().getPath());
    }

    @Test
    public void addPostsAccountAndShop() throws Exception {
        mock.ok("{\"dealer\":" + DEALER + "}");

        repository.addDealer(draft(null), "secret123");

        RecordedRequest request = mock.take();
        assertEquals("/api/v1/admin/dealers", request.getPath());
        JsonObject body = MockServer.body(request);
        assertEquals("রহিম", body.get("name").getAsString());
        assertEquals("01999999999", body.get("phone").getAsString());
        assertEquals("01999999999", body.get("contactPhone").getAsString());
        assertEquals("secret123", body.get("password").getAsString());
        assertEquals("LIC-9", body.get("licenseNumber").getAsString());
        assertEquals("বাজার রোড", body.get("shopAddress").getAsString());
        assertEquals("সাভার", body.get("upazila").getAsString());
    }

    @Test
    public void takenPhoneIsReported() throws Exception {
        mock.fail(409, "An account with this phone already exists", "phone");
        try {
            repository.addDealer(draft(null), "secret123");
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.PHONE_TAKEN, e.getReason());
        }
    }

    @Test
    public void takenLicenceIsReported() throws Exception {
        mock.fail(409, "A dealer with this license number already exists", "licenseNumber");
        try {
            repository.updateDealer(draft("d1"));
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.LICENSE_TAKEN, e.getReason());
        }
    }

    @Test
    public void updatePatchesWithoutPassword() throws Exception {
        mock.ok("{\"dealer\":" + DEALER + "}");

        repository.updateDealer(draft("d1"));

        RecordedRequest request = mock.take();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/admin/dealers/d1", request.getPath());
        assertFalse(MockServer.body(request).has("password"));
    }

    @Test
    public void setActiveSendsOnlyTheFlag() throws Exception {
        mock.ok("{\"dealer\":" + DEALER + "}");

        repository.setActive("d1", false);

        JsonObject body = MockServer.body(mock.take());
        assertEquals(1, body.size());
        assertFalse(body.get("isActive").getAsBoolean());
    }

    @Test
    public void resetPasswordUsesAdminEndpoint() throws Exception {
        mock.ok("{}");

        repository.resetPassword("d1", "newpass123");

        RecordedRequest request = mock.take();
        assertEquals("PATCH", request.getMethod());
        assertEquals("/api/v1/admin/dealers/d1/password", request.getPath());
        assertEquals("newpass123", MockServer.body(request).get("newPassword").getAsString());
    }
}
