package com.crickee.auction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BidIncrementPolicyTest {

    private final BidIncrementPolicy policy = new BidIncrementPolicy();

    @Test
    void appliesAuthenticIplBidIncrementSlabs() {
        // Opening bid equals base price
        assertEquals(50, policy.getNextMinimumBid(0, 50));
        // Below 1 Cr: +5L
        assertEquals(55, policy.getNextMinimumBid(50, 50));
        assertEquals(100, policy.getNextMinimumBid(95, 50));
        // 1 Cr to <2 Cr: +10L
        assertEquals(110, policy.getNextMinimumBid(100, 50));
        assertEquals(200, policy.getNextMinimumBid(190, 50));
        // 2 Cr to <5 Cr: +20L
        assertEquals(220, policy.getNextMinimumBid(200, 200));
        assertEquals(500, policy.getNextMinimumBid(480, 200));
        // 5 Cr+: +25L
        assertEquals(525, policy.getNextMinimumBid(500, 200));
        assertEquals(1525, policy.getNextMinimumBid(1500, 200));

        assertTrue(policy.isValidBid(220, 200, 200));
        assertFalse(policy.isValidBid(210, 200, 200));
    }
}
