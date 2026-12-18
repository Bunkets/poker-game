package org.cis1200.poker;

import java.util.ArrayList;
import java.util.List;

/** Scores poker hands. */
public final class HandEvaluator {

    private HandEvaluator() {
    }

    /** Scores exactly 5 cards. Throws if there aren't 5. */
    public static HandValue evaluate5(List<Card> cards) {
        if (cards == null || cards.size() != 5) {
            throw new IllegalArgumentException("evaluate5 needs exactly 5 cards");
        }
        int[] counts = new int[15];
        boolean flush = true;
        char suit = cards.get(0).getSuit();
        for (Card c : cards) {
            counts[c.getRank()]++;
            if (c.getSuit() != suit) {
                flush = false;
            }
        }

        // Each rank once, sorted by how many there are, then by rank.
        List<Integer> groups = new ArrayList<>();
        for (int count = 4; count >= 1; count--) {
            for (int r = 14; r >= 2; r--) {
                if (counts[r] == count) {
                    groups.add(r);
                }
            }
        }

        int straightHigh = 0;
        if (groups.size() == 5) {
            if (groups.get(0) - groups.get(4) == 4) {
                straightHigh = groups.get(0);
            } else if (groups.get(0) == 14 && groups.get(1) == 5) {
                straightHigh = 5; // the wheel: A-2-3-4-5
            }
        }

        if (straightHigh > 0 && flush) {
            return new HandValue(HandValue.STRAIGHT_FLUSH, listOf(straightHigh));
        }
        int top = counts[groups.get(0)];
        if (top == 4) {
            return new HandValue(HandValue.QUADS, groups);
        }
        if (top == 3 && groups.size() == 2) {
            return new HandValue(HandValue.FULL_HOUSE, groups);
        }
        if (flush) {
            return new HandValue(HandValue.FLUSH, groups);
        }
        if (straightHigh > 0) {
            return new HandValue(HandValue.STRAIGHT, listOf(straightHigh));
        }
        if (top == 3) {
            return new HandValue(HandValue.TRIPS, groups);
        }
        if (top == 2 && groups.size() == 3) {
            return new HandValue(HandValue.TWO_PAIR, groups);
        }
        if (top == 2) {
            return new HandValue(HandValue.PAIR, groups);
        }
        return new HandValue(HandValue.HIGH_CARD, groups);
    }

    /**
     * Best 5-card hand out of 5 to 7 cards. Tries every group of 5;
     * a < b < c < d < e means each group comes up once.
     */
    public static HandValue best(List<Card> cards) {
        if (cards == null || cards.size() < 5 || cards.size() > 7) {
            throw new IllegalArgumentException("best needs 5 to 7 cards");
        }
        int n = cards.size();
        HandValue best = null;
        for (int a = 0; a < n; a++) {
            for (int b = a + 1; b < n; b++) {
                for (int c = b + 1; c < n; c++) {
                    for (int d = c + 1; d < n; d++) {
                        for (int e = d + 1; e < n; e++) {
                            List<Card> pick = new ArrayList<>();
                            pick.add(cards.get(a));
                            pick.add(cards.get(b));
                            pick.add(cards.get(c));
                            pick.add(cards.get(d));
                            pick.add(cards.get(e));
                            HandValue v = evaluate5(pick);
                            if (best == null || v.compareTo(best) > 0) {
                                best = v;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** A list with one number in it. */
    private static List<Integer> listOf(int value) {
        List<Integer> list = new ArrayList<>();
        list.add(value);
        return list;
    }
}
