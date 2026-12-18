package org.cis1200.poker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The cards left to deal, kept in an ArrayDeque. */
public class Deck {
    private final ArrayDeque<Card> cards;

    /** All 52 cards, shuffled. */
    public Deck(Random rng) {
        List<Card> all = fullDeck();
        Collections.shuffle(all, rng);
        cards = new ArrayDeque<>(all);
    }

    /** Deals these cards in this order (for tests and loading). */
    public Deck(List<Card> order) {
        cards = new ArrayDeque<>(order);
    }

    /** All 52 cards in a fixed order. */
    public static List<Card> fullDeck() {
        List<Card> all = new ArrayList<>();
        for (char s : new char[] { 's', 'h', 'd', 'c' }) {
            for (int r = 2; r <= 14; r++) {
                all.add(new Card(r, s));
            }
        }
        return all;
    }

    /** Takes the top card. Throws if the deck is empty. */
    public Card deal() {
        if (cards.isEmpty()) {
            throw new IllegalStateException("The deck is empty");
        }
        return cards.pollFirst();
    }

    public int size() {
        return cards.size();
    }

    /** Copy of the cards left, top card first. */
    public List<Card> remaining() {
        return new ArrayList<>(cards);
    }
}
