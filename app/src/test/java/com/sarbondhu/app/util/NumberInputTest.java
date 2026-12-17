package com.sarbondhu.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class NumberInputTest {

    @Test
    public void parsesAsciiDigits() {
        assertEquals(27.5, NumberInput.parse(" 27.5 "), 0.0001);
    }

    @Test
    public void parsesBanglaDigits() {
        assertEquals(500.0, NumberInput.parse("৫০০"), 0.0001);
        assertEquals(12.5, NumberInput.parse("১২.৫"), 0.0001);
    }

    @Test
    public void parsesNegative() {
        assertEquals(-40.0, NumberInput.parse("-৪০"), 0.0001);
    }

    @Test
    public void rejectsEmptyAndGarbage() {
        assertNull(NumberInput.parse(""));
        assertNull(NumberInput.parse(null));
        assertNull(NumberInput.parse("abc"));
        assertNull(NumberInput.parse("NaN"));
        assertNull(NumberInput.parse("Infinity"));
    }

    @Test
    public void rejectsNumbersTooLargeToBeFinite() {
        StringBuilder huge = new StringBuilder("1");
        for (int i = 0; i < 400; i++) {
            huge.append('0');
        }
        assertNull(NumberInput.parse(huge.toString()));
    }

    @Test
    public void toAsciiDigitsConvertsBanglaAndTrimsSpaces() {
        assertEquals("01810000001", NumberInput.toAsciiDigits(" ০১৮১০০০০০০১ "));
        assertEquals("01810000001", NumberInput.toAsciiDigits("01810 000001"));
        assertEquals("", NumberInput.toAsciiDigits(null));
    }

    @Test
    public void phoneBecomesLocalElevenDigits() {
        assertEquals("01810000001", NumberInput.toLocalPhone("01810000001"));
        assertEquals("01810000001", NumberInput.toLocalPhone("+8801810000001"));
        assertEquals("01810000001", NumberInput.toLocalPhone("8801810000001"));
        assertEquals("01810000001", NumberInput.toLocalPhone(" 01810-000001 "));
        assertEquals("01810000001", NumberInput.toLocalPhone("০১৮১০০০০০০১"));
        assertEquals("", NumberInput.toLocalPhone(null));
    }
}
