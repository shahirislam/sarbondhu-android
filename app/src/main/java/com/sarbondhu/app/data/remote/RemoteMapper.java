package com.sarbondhu.app.data.remote;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sarbondhu.app.data.model.ActivityEntry;
import com.sarbondhu.app.data.model.DealerStockRow;
import com.sarbondhu.app.data.model.Fertilizer;
import com.sarbondhu.app.data.model.Sale;
import com.sarbondhu.app.data.model.SaleItem;
import com.sarbondhu.app.data.model.Shop;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Turns API JSON into the app's models. Missing fields become empty values, never crashes. */
public final class RemoteMapper {

    private RemoteMapper() {
    }

    public static Fertilizer fertilizer(JsonObject json) {
        String npk = str(json, "npkRatio");
        if (npk.isEmpty()) {
            npk = npkFromComposition(obj(json, "nutrientComposition"));
        }
        Fertilizer fertilizer = new Fertilizer(str(json, "_id"), str(json, "name"), str(json, "type"),
                str(json, "category"), npk, str(json, "description"), str(json, "usage"),
                strings(json, "recommendedCrops"), num(json, "pricePerUnit"),
                unitLabel(str(json, "unit")));
        fertilizer.setImageUrl(photoUrl(json, "image"));
        return fertilizer;
    }

    /** A dealer document (with optional populated {@code user}) as a shop. */
    public static Shop shop(JsonObject dealer) {
        JsonObject user = obj(dealer, "user");
        String phone = str(dealer, "contactPhone");
        if (phone.isEmpty()) {
            phone = str(user, "phone");
        }
        boolean active = user == null || !user.has("isActive") || user.get("isActive").isJsonNull()
                || user.get("isActive").getAsBoolean();
        Shop shop = new Shop(str(dealer, "_id"), str(dealer, "shopName"), str(user, "name"), phone,
                str(dealer, "district"), str(dealer, "upazila"), str(dealer, "shopAddress"),
                str(dealer, "licenseNumber"), active);
        shop.setPhotoUrl(photoUrl(dealer, "profilePicture"));
        return shop;
    }

    /** A dealer as the admin edits it: the phone is the one the dealer logs in with. */
    public static Shop dealerAccount(JsonObject dealer) {
        Shop shop = shop(dealer);
        String loginPhone = str(obj(dealer, "user"), "phone");
        if (loginPhone.isEmpty()) {
            return shop;
        }
        Shop account = new Shop(shop.getId(), shop.getShopName(), shop.getOwnerName(),
                loginPhone, shop.getDistrict(), shop.getUpazila(), shop.getAddress(),
                shop.getLicenseNumber(), shop.isActive());
        account.setPhotoUrl(shop.getPhotoUrl());
        return account;
    }

    /** An activity log entry ({@code action, targetName, createdAt}). */
    public static ActivityEntry activity(JsonObject json) {
        return new ActivityEntry(str(json, "action"), str(json, "targetName"),
                timestamp(str(json, "createdAt")));
    }

    /** An invoice ({@code invoiceNo, buyerName, soldAt, items[]}) as a sale; its id is the invoice number. */
    public static Sale invoice(JsonObject json) {
        List<SaleItem> items = new ArrayList<>();
        for (JsonElement element : arr(json, "items")) {
            JsonObject item = element.getAsJsonObject();
            JsonObject fertilizer = obj(item, "fertilizer");
            items.add(new SaleItem(str(fertilizer, "_id"), num(item, "quantity"), num(item, "unitPrice"),
                    str(fertilizer, "name"), unitLabel(str(fertilizer, "unit"))));
        }
        String invoiceNo = str(json, "invoiceNo");
        String id = str(json, "id");
        return Sale.made(id.isEmpty() ? invoiceNo : id, invoiceNo, null, str(json, "buyerName"), str(json, "buyerPhone"),
                timestamp(str(json, "soldAt")), items);
    }

    /** A dealer stock row ({@code fertilizer, quantity, sellingPrice, hasStock}). */
    public static DealerStockRow stockRow(JsonObject json) {
        JsonObject fertilizer = obj(json, "fertilizer");
        return new DealerStockRow(fertilizer(fertilizer == null ? new JsonObject() : fertilizer),
                num(json, "quantity"), num(json, "sellingPrice"),
                json.has("hasStock") && json.get("hasStock").getAsBoolean());
    }

    /** ISO-8601 UTC time from the server in milliseconds; 0 when it cannot be read. */
    public static long timestamp(String iso) {
        if (iso == null || iso.isEmpty()) {
            return 0;
        }
        String[] patterns = {"yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX"};
        for (String pattern : patterns) {
            SimpleDateFormat format = new SimpleDateFormat(pattern, Locale.ROOT);
            format.setTimeZone(TimeZone.getTimeZone("UTC"));
            try {
                Date date = format.parse(iso);
                if (date != null) {
                    return date.getTime();
                }
            } catch (ParseException ignored) {
                // try the next pattern
            }
        }
        return 0;
    }

    public static String unitLabel(String code) {
        switch (code) {
            case "kg":
                return "কেজি";
            case "bag":
                return "বস্তা";
            case "ton":
                return "টন";
            default:
                return code;
        }
    }

    public static String unitCode(String label) {
        switch (label == null ? "" : label.trim()) {
            case "বস্তা":
            case "bag":
                return "bag";
            case "টন":
            case "ton":
                return "ton";
            default:
                return "kg";
        }
    }

    private static String npkFromComposition(JsonObject composition) {
        if (composition == null) {
            return "";
        }
        double n = num(composition, "nitrogen");
        double p = num(composition, "phosphorus");
        double k = num(composition, "potassium");
        if (n == 0 && p == 0 && k == 0) {
            return "";
        }
        return plain(n) + "-" + plain(p) + "-" + plain(k);
    }

    private static String plain(double value) {
        return value == Math.rint(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%s", value);
    }

    // ---- small JSON helpers, shared with repositories ----

    /** The {@code secureUrl} of a stored photo object ({@code {publicId, secureUrl}}), or null. */
    public static String photoUrl(JsonObject json, String key) {
        String url = str(obj(json, key), "secureUrl");
        return url.isEmpty() ? null : url;
    }

    public static String str(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return "";
        }
        JsonElement value = json.get(key);
        return value.isJsonPrimitive() ? value.getAsString() : "";
    }

    public static double num(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return 0;
        }
        try {
            return json.get(key).getAsDouble();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    public static JsonObject obj(JsonObject json, String key) {
        if (json == null || !json.has(key) || !json.get(key).isJsonObject()) {
            return null;
        }
        return json.getAsJsonObject(key);
    }

    public static JsonArray arr(JsonObject json, String key) {
        if (json == null || !json.has(key) || !json.get(key).isJsonArray()) {
            return new JsonArray();
        }
        return json.getAsJsonArray(key);
    }

    private static List<String> strings(JsonObject json, String key) {
        List<String> values = new ArrayList<>();
        for (JsonElement element : arr(json, key)) {
            if (element.isJsonPrimitive()) {
                values.add(element.getAsString());
            }
        }
        return values;
    }
}
