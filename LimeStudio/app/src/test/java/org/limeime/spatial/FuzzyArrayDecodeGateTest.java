package org.limeime.spatial;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FuzzyArrayDecodeGateTest {

    @Test
    public void armed_onlyForArraySoftWithCoords() {
        assertTrue(FuzzyArrayDecodeGate.isArmed(
                true, "array", false, false, "arraynum", 40, 60));
    }

    @Test
    public void rejects_prefOff() {
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                false, "array", false, false, "arraynum", 40, 60));
    }

    @Test
    public void rejects_array10AndPhonenumAndPhysicalAndZeroCoords() {
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "array10", false, false, "phonenum", 40, 60));
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "array", false, false, "phonenum", 40, 60));
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "array", false, true, "arraynum", 40, 60));
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "array", false, false, "arraynum", 0, 0));
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "array", true, false, "arraynum", 40, 60));
        assertFalse(FuzzyArrayDecodeGate.isArmed(
                true, "cj", false, false, "arraynum", 40, 60));
    }
}
