package com.metromind.simulation;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class DemoModeTest {

    @Test
    void resetStaysDisabledWhenTheDemoFlagIsUnset() {
        assertFalse(DemoMode.enabled());
    }
}
