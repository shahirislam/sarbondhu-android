package com.sarbondhu.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.sarbondhu.app.data.remote.ApiClient;
import com.sarbondhu.app.data.remote.MockServer;

import java.nio.charset.StandardCharsets;

import okhttp3.mockwebserver.RecordedRequest;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class PhotoUploadTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
    private static final String STORED =
            "{\"publicId\":\"x\",\"secureUrl\":\"/uploads/x.jpg\"}";

    private final MockServer mock = new MockServer();
    private FertilizerRepository fertilizers;
    private DealerRepository dealers;

    @Before
    public void setUp() throws Exception {
        ApiClient api = mock.start();
        fertilizers = new FertilizerRepository(api);
        dealers = new DealerRepository(api);
    }

    @After
    public void tearDown() throws Exception {
        mock.stop();
    }

    private static void assertMultipart(RecordedRequest request, String path, String field) {
        assertEquals("POST", request.getMethod());
        assertEquals(path, request.getPath());
        assertTrue(request.getHeader("Content-Type").startsWith("multipart/form-data"));
        String body = request.getBody().readString(StandardCharsets.ISO_8859_1);
        assertTrue(body, body.contains("name=\"" + field + "\"; filename=\"photo.jpg\""));
        assertTrue(body, body.contains("Content-Type: image/jpeg"));
        assertTrue(body.contains(new String(JPEG, StandardCharsets.ISO_8859_1)));
    }

    @Test
    public void adminUploadsFertilizerImage() throws Exception {
        mock.ok("{\"fertilizer\":{\"_id\":\"f1\",\"image\":" + STORED + "}}");
        assertEquals("/uploads/x.jpg", fertilizers.uploadImage("f1", JPEG));
        assertMultipart(mock.take(), "/api/v1/admin/fertilizers/f1/image", "image");
    }

    @Test
    public void adminRemovesFertilizerImage() throws Exception {
        mock.ok("{\"fertilizer\":{\"_id\":\"f1\",\"image\":null}}");
        fertilizers.removeImage("f1");
        RecordedRequest request = mock.take();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/admin/fertilizers/f1/image", request.getPath());
    }

    @Test
    public void adminUploadsAndRemovesDealerPhoto() throws Exception {
        mock.ok("{\"profilePicture\":" + STORED + "}");
        assertEquals("/uploads/x.jpg", dealers.uploadPhoto("d1", JPEG));
        assertMultipart(mock.take(), "/api/v1/admin/dealers/d1/photo", "profilePicture");

        mock.ok("{\"profilePicture\":null}");
        dealers.removePhoto("d1");
        RecordedRequest request = mock.take();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/admin/dealers/d1/photo", request.getPath());
    }

    @Test
    public void dealerUploadsAndRemovesOwnPhoto() throws Exception {
        mock.ok("{\"profilePicture\":" + STORED + "}");
        assertEquals("/uploads/x.jpg", dealers.uploadOwnPhoto(JPEG));
        assertMultipart(mock.take(), "/api/v1/dealer/profile/picture", "profilePicture");

        mock.ok("{\"profilePicture\":null}");
        dealers.removeOwnPhoto();
        assertEquals("/api/v1/dealer/profile/picture", mock.take().getPath());
    }

    @Test
    public void removingOwnPhotoThatIsNotThereIsFine() throws Exception {
        mock.fail(404, "Profile picture not found", null);
        dealers.removeOwnPhoto();
    }

    @Test
    public void rejectedImageHasItsOwnReason() throws Exception {
        mock.fail(400, "Only JPEG, PNG and WEBP images are allowed", "file");
        try {
            fertilizers.uploadImage("f1", JPEG);
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.INVALID_IMAGE, e.getReason());
        }

        mock.fail(400, "Image size cannot exceed 5MB", "profilePicture");
        try {
            dealers.uploadOwnPhoto(JPEG);
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.INVALID_IMAGE, e.getReason());
        }
    }

    @Test
    public void tooLargeForTheProxyIsAlsoAnImageProblem() throws Exception {
        mock.server.enqueue(new okhttp3.mockwebserver.MockResponse().setResponseCode(413).setBody("<html>too large</html>"));
        try {
            dealers.uploadPhoto("d1", JPEG);
            fail("expected DataException");
        } catch (DataException e) {
            assertEquals(DataException.Reason.INVALID_IMAGE, e.getReason());
        }
    }
}
