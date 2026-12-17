package com.sarbondhu.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.Shop;

import java.util.Arrays;

import org.junit.Test;

public class RemoteMapperTest {

    private static JsonObject obj(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    @Test
    public void clusterFertilizerWithoutBanglaFieldsMapsSafely() {
        Fertilizer f = RemoteMapper.fertilizer(obj(Fixtures.CLUSTER_UREA));

        assertEquals("f1", f.getId());
        assertEquals("Mock Urea", f.getName());
        assertEquals("Urea", f.getType());
        assertEquals("", f.getCategory());
        assertEquals("", f.getUsage());
        assertTrue(f.getRecommendedCrops().isEmpty());
        assertEquals("46-0-0", f.getNpkRatio());
        assertEquals(27.0, f.getUnitPrice(), 0.0);
        assertEquals("কেজি", f.getUnit());
    }

    @Test
    public void banglaFieldsAreKept() {
        Fertilizer f = RemoteMapper.fertilizer(obj(Fixtures.BANGLA_TSP));

        assertEquals("ফসফরাস জাতীয় সার", f.getCategory());
        assertEquals("০-৪৬-০", f.getNpkRatio());
        assertEquals("জমি তৈরির সময়", f.getUsage());
        assertEquals(Arrays.asList("ধান", "গম"), f.getRecommendedCrops());
        assertEquals("বস্তা", f.getUnit());
    }

    @Test
    public void npkIsEmptyWhenNoComposition() {
        Fertilizer f = RemoteMapper.fertilizer(obj("{\"_id\":\"x\",\"name\":\"X\",\"pricePerUnit\":1}"));
        assertEquals("", f.getNpkRatio());
        assertEquals("", f.getUnit());
    }

    @Test
    public void unitCodesRoundTrip() {
        assertEquals("kg", RemoteMapper.unitCode("কেজি"));
        assertEquals("bag", RemoteMapper.unitCode("বস্তা"));
        assertEquals("ton", RemoteMapper.unitCode("টন"));
        assertEquals("kg", RemoteMapper.unitCode(""));
    }

    @Test
    public void dealerMapsToShopPreferringShopPhone() {
        Shop shop = RemoteMapper.shop(obj(Fixtures.DEALER_ROW).getAsJsonObject("dealer"));

        assertEquals("d1", shop.getId());
        assertEquals("Mock Agro Store", shop.getShopName());
        assertEquals("Karim", shop.getOwnerName());
        assertEquals("01810000001", shop.getPhone());
        assertEquals("ঢাকা", shop.getDistrict());
        assertEquals("মিরপুর", shop.getUpazila());
        assertEquals("Mirpur 10", shop.getAddress());
        assertTrue(shop.isActive());
    }

    @Test
    public void dealerWithoutShopPhoneUsesAccountPhone() {
        Shop shop = RemoteMapper.shop(obj("{\"_id\":\"d2\",\"shopName\":\"S\",\"user\":{\"name\":\"N\","
                + "\"phone\":\"01700000000\",\"isActive\":false}}"));
        assertEquals("01700000000", shop.getPhone());
        assertEquals(false, shop.isActive());
    }
}
