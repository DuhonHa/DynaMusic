package com.duhonha.dynamusic.ambiance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.duhonha.dynamusic.model.AuraSlot;
import org.junit.jupiter.api.Test;

class DropHintTest {

    @Test
    void namesTheMood() {
        assertEquals("Background for Normal", DropHint.text(AuraSlot.NORMAL));
        assertEquals("Background for Advantage", DropHint.text(AuraSlot.ADVANTAGE));
        assertEquals("Background for On demand", DropHint.text(AuraSlot.ON_DEMAND));
    }
}
