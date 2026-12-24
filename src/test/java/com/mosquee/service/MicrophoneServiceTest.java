package com.mosquee.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MicrophoneServiceTest {

    @Test
    void shouldMeasureSilenceAndSaturation() {
        byte[] loud = new byte[3200];
        for (int i = 0; i < loud.length; i += 2) {
            loud[i] = (byte) 0xff;
            loud[i + 1] = 0x7f;
        }
        assertEquals(0, MicrophoneService.level(new byte[3200], 3200));
        assertEquals(100, MicrophoneService.level(loud, loud.length));
        assertEquals(0, MicrophoneService.level(loud, 0));
    }
}
