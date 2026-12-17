package com.sarbondhu.app.ui.admin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;

public class FertilizerFormViewModelTest {

    @Test
    public void splitCropsTrimsAndDropsEmptyParts() {
        assertEquals(Arrays.asList("ধান", "গম", "ভুট্টা"),
                FertilizerFormViewModel.splitCrops(" ধান, গম ,, ভুট্টা ,"));
    }

    @Test
    public void splitCropsOfBlankIsEmpty() {
        assertTrue(FertilizerFormViewModel.splitCrops("   ").isEmpty());
    }

    @Test
    public void typeCodesMatchTheServerList() {
        assertEquals(Arrays.asList("Urea", "TSP", "MOP", "DAP", "NPK", "Gypsum", "Zinc", "Other"),
                Arrays.asList(FertilizerFormViewModel.TYPE_CODES));
    }

    @Test
    public void typeIndexFindsCodeOrNothing() {
        assertEquals(3, FertilizerFormViewModel.typeIndex("DAP"));
        assertEquals(-1, FertilizerFormViewModel.typeIndex(""));
        assertEquals(-1, FertilizerFormViewModel.typeIndex(null));
    }
}
