package com.example.moneymate.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PinHasherTest {
    @Test
    public void verifiesOnlyCorrectPin() {
        String stored = PinHasher.hash("1234");
        assertTrue(PinHasher.verify("1234", stored));
        assertFalse(PinHasher.verify("1235", stored));
        assertNotEquals(stored, PinHasher.hash("1234"));
    }

    @Test
    public void acceptsPinSavedByVersion1() {
        String v1 = "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4"; // sha256("1234")
        assertEquals(v1, PinHasher.legacyHash("1234"));
        assertTrue(PinHasher.verify("1234", v1));
        assertFalse(PinHasher.verify("0000", v1));
    }
}
