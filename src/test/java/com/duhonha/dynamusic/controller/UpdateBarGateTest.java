package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpdateBarGateTest {

    @Test
    void nothingIsShownWithoutAnUpdate() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.listening(true);
        assertFalse(gate.visible());
    }

    @Test
    void anUpdateReadyInSessionStaysPending() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.listening(false);
        gate.updateReady();
        assertFalse(gate.visible());
    }

    @Test
    void thePendingUpdateShowsWhenSwitchingToListen() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.updateReady();
        gate.listening(true);
        assertTrue(gate.visible());
    }

    @Test
    void aVisibleBarHidesInSessionAndComesBackInListen() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.listening(true);
        gate.updateReady();
        assertTrue(gate.visible());
        gate.listening(false);
        assertFalse(gate.visible());
        gate.listening(true);
        assertTrue(gate.visible());
    }

    @Test
    void aDismissedUpdateNeverComesBack() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.listening(true);
        gate.updateReady();
        gate.dismiss();
        gate.listening(false);
        gate.listening(true);
        assertFalse(gate.visible());
    }

    @Test
    void inSessionTheMenuHintsAndRevealShowsTheBar() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.listening(false);
        gate.updateReady();
        assertFalse(gate.visible());
        assertTrue(gate.menuHint());
        gate.reveal();
        assertTrue(gate.visible());
        assertFalse(gate.menuHint());
        gate.dismiss();
        assertFalse(gate.visible());
        assertFalse(gate.menuHint());
    }

    @Test
    void revealDoesNothingWithoutAnUpdate() {
        UpdateBarGate gate = new UpdateBarGate();
        gate.reveal();
        gate.updateReady();
        assertFalse(gate.visible());
    }
}
