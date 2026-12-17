package com.sarbondhu.app.ui.admin;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.sarbondhu.app.util.NumberInput;

import org.junit.Test;

public class DealerFormViewModelTest {

    @Test
    public void acceptsBangladeshiMobileNumbers() {
        assertTrue(DealerFormViewModel.isValidPhone("01810000001"));
        assertTrue(DealerFormViewModel.isValidPhone(NumberInput.toAsciiDigits("০১৮১০০০০০০১")));
    }

    @Test
    public void rejectsWrongLengthOrPrefix() {
        assertFalse(DealerFormViewModel.isValidPhone("0181000000"));
        assertFalse(DealerFormViewModel.isValidPhone("018100000011"));
        assertFalse(DealerFormViewModel.isValidPhone("02810000001"));
        assertFalse("must be normalised first", DealerFormViewModel.isValidPhone("+8801810000001"));
        assertFalse(DealerFormViewModel.isValidPhone(""));
    }
}
