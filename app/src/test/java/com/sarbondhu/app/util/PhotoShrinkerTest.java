package com.sarbondhu.app.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PhotoShrinkerTest {

    @Test
    public void bigPhotoIsDecodedAtHalfSize() {
        assertEquals(2, PhotoShrinker.sampleSize(4000, 3000, 1200));
    }

    @Test
    public void hugePhotoIsDecodedSmallerButNotBelowTheTarget() {
        assertEquals(4, PhotoShrinker.sampleSize(8000, 6000, 1200));
    }

    @Test
    public void smallPhotoIsDecodedAsIs() {
        assertEquals(1, PhotoShrinker.sampleSize(800, 600, 1200));
    }

    @Test
    public void landscapeIsScaledToTheLongSide() {
        assertArrayEquals(new int[]{1200, 900}, PhotoShrinker.targetSize(4000, 3000, 1200));
    }

    @Test
    public void portraitIsScaledToTheLongSide() {
        assertArrayEquals(new int[]{900, 1200}, PhotoShrinker.targetSize(3000, 4000, 1200));
    }

    @Test
    public void smallPhotoIsNeverEnlarged() {
        assertArrayEquals(new int[]{800, 600}, PhotoShrinker.targetSize(800, 600, 1200));
    }
}
