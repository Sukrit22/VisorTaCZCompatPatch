package dev.visorcompat.tacz;

import dev.visorcompat.tacz.physical.HandOwnership;
import org.junit.jupiter.api.Test;

import static dev.visorcompat.tacz.physical.HandOwnership.Content.*;
import static dev.visorcompat.tacz.physical.HandOwnership.canAssist;
import static org.junit.jupiter.api.Assertions.*;

class HandOwnershipTest {
    @Test void onlyOneHandCanOwnTheItemDuringAssistance() {
        for (int slot=0; slot<9; slot++) {
            int other = (slot+1)%9;
            assertTrue(canAssist(slot,other,true,false,EMPTY,EMPTY));
            assertTrue(canAssist(other,slot,true,false,PROFILED,EMPTY));
            assertFalse(canAssist(slot,other,true,true,PROFILED,EMPTY));
            assertFalse(canAssist(slot,other,false,false,EMPTY,EMPTY));
            assertFalse(canAssist(slot,slot,true,false,EMPTY,EMPTY));
        }
    }

    @Test void occupiedHandVetoesBothRoutes() {
        for (var item : new HandOwnership.Content[]{EMPTY,PROFILED,OTHER}) {
            assertFalse(canAssist(1,3,true,false,item,OTHER));
            assertFalse(canAssist(3,1,true,false,OTHER,item));
        }
        assertTrue(canAssist(1,3,true,false,PROFILED,PROFILED));
    }

    @Test void virtualEmptySlotIsOnlyValidForUnassignedHelper() {
        assertTrue(canAssist(0,-1,true,false,EMPTY,EMPTY));
        assertFalse(canAssist(0,-1,true,false,PROFILED,EMPTY));
        assertFalse(canAssist(-1,0,true,false,EMPTY,EMPTY));
        assertFalse(canAssist(0,-2,true,false,EMPTY,EMPTY));
        assertFalse(canAssist(9,1,true,false,EMPTY,EMPTY));
        assertFalse(canAssist(1,9,true,false,EMPTY,EMPTY));
    }

    @Test void onlyDualCanTreatAStowedProfileAsEmpty() {
        assertTrue(HandOwnership.permits(false, EMPTY));
        assertFalse(HandOwnership.permits(false, PROFILED));
        assertFalse(HandOwnership.permits(false, OTHER));
        assertTrue(HandOwnership.permits(true, PROFILED));
    }

    @Test void heldInputCannotFollowAnItemToAnotherHandOrHelperSlot() {
        var claim = new HandOwnership.Claim(1,6,2);
        assertTrue(claim.matches(1,6,2));
        assertFalse(claim.matches(0,6,2));
        assertFalse(claim.matches(1,6,3));
        assertFalse(claim.matches(1,2,6));
    }

    @Test void changesOnEitherHandInvalidatePendingAssistance() {
        assertTrue(HandOwnership.sameBinding(2,6,2,6));
        assertFalse(HandOwnership.sameBinding(2,6,1,6));
        assertFalse(HandOwnership.sameBinding(2,6,2,1));
        assertFalse(HandOwnership.sameBinding(2,6,6,2));
        assertFalse(HandOwnership.sameBinding(2,-1,2,6));
    }
}
