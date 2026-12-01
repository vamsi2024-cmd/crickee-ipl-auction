package com.crickee.auction;

import org.springframework.stereotype.Component;

/**
 * Authentic IPL auction bid increment slabs (all amounts in INR Lakhs):
 * - First bid: Base Price
 * - Below ₹1 Cr (< 100 L): +₹5 L
 * - ₹1 Cr to < ₹2 Cr (100–199 L): +₹10 L
 * - ₹2 Cr to < ₹5 Cr (200–499 L): +₹20 L
 * - ₹5 Cr and above (>= 500 L): +₹25 L
 */
@Component
public class BidIncrementPolicy {

    public int getNextMinimumBid(int currentBidLakhs, int basePriceLakhs) {
        if (currentBidLakhs <= 0) {
            return basePriceLakhs;
        }
        return currentBidLakhs + getIncrementFor(currentBidLakhs);
    }

    public int getIncrementFor(int currentBidLakhs) {
        if (currentBidLakhs < 100) {
            return 5;
        } else if (currentBidLakhs < 200) {
            return 10;
        } else if (currentBidLakhs < 500) {
            return 20;
        } else {
            return 25;
        }
    }

    public boolean isValidBid(int proposedBidLakhs, int currentBidLakhs, int basePriceLakhs) {
        int nextMin = getNextMinimumBid(currentBidLakhs, basePriceLakhs);
        return proposedBidLakhs >= nextMin;
    }
}
