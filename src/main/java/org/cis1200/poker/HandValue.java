package org.cis1200.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** How strong a 5-card hand is: category 0 (high card) to 8 (straight flush), then tie-breakers. */
public final class HandValue implements Comparable<HandValue> {
    public static final int HIGH_CARD = 0;
    public static final int PAIR = 1;
    public static final int TWO_PAIR = 2;
    public static final int TRIPS = 3;
    public static final int STRAIGHT = 4;
    public static final int FLUSH = 5;
    public static final int FULL_HOUSE = 6;
    public static final int QUADS = 7;
    public static final int STRAIGHT_FLUSH = 8;

    private static final String[] NAMES = { "High card", "Pair", "Two pair",
        "Three of a kind", "Straight", "Flush", "Full house", "Four of a kind",
        "Straight flush" };

    private final int category;
    private final List<Integer> tieBreaks;

    public HandValue(int category, List<Integer> tieBreaks) {
        if (category < HIGH_CARD || category > STRAIGHT_FLUSH) {
            throw new IllegalArgumentException("Bad category: " + category);
        }
        this.category = category;
        this.tieBreaks = Collections.unmodifiableList(new ArrayList<>(tieBreaks));
    }

    public int getCategory() {
        return category;
    }

    /** Read-only tie-breakers. */
    public List<Integer> getTieBreaks() {
        return tieBreaks;
    }

    public String categoryName() {
        return NAMES[category];
    }

    @Override
    public int compareTo(HandValue other) {
        if (category != other.category) {
            return Integer.compare(category, other.category);
        }
        int n = Math.min(tieBreaks.size(), other.tieBreaks.size());
        for (int i = 0; i < n; i++) {
            int c = Integer.compare(tieBreaks.get(i), other.tieBreaks.get(i));
            if (c != 0) {
                return c;
            }
        }
        return Integer.compare(tieBreaks.size(), other.tieBreaks.size());
    }

    @Override
    public String toString() {
        return categoryName() + " " + tieBreaks;
    }
}
