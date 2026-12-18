package org.cis1200.poker;

/** One card. Rank is 2 to 14 (ace is 14). Suit is s, h, d or c. */
public final class Card {
    private static final String RANKS = "23456789TJQKA";
    private static final String SUITS = "shdc";

    private final int rank;
    private final char suit;

    public Card(int rank, char suit) {
        if (rank < 2 || rank > 14) {
            throw new IllegalArgumentException("Bad rank: " + rank);
        }
        if (SUITS.indexOf(suit) < 0) {
            throw new IllegalArgumentException("Bad suit: " + suit);
        }
        this.rank = rank;
        this.suit = suit;
    }

    /** Reads a card code like "As" or "Td". Throws if it isn't a card. */
    public static Card parse(String text) {
        if (text == null || text.length() != 2) {
            throw new IllegalArgumentException("Bad card: " + text);
        }
        int r = RANKS.indexOf(Character.toUpperCase(text.charAt(0)));
        if (r < 0) {
            throw new IllegalArgumentException("Bad card: " + text);
        }
        return new Card(r + 2, Character.toLowerCase(text.charAt(1)));
    }

    public int getRank() {
        return rank;
    }

    public char getSuit() {
        return suit;
    }

    /** Hearts and diamonds are red. */
    public boolean isRed() {
        return suit == 'h' || suit == 'd';
    }

    /** Rank for the screen: "A", "10", "7". */
    public String rankText() {
        if (rank == 10) {
            return "10";
        }
        return String.valueOf(RANKS.charAt(rank - 2));
    }

    /** Suit as a symbol. */
    public String suitSymbol() {
        switch (suit) {
            case 's':
                return "♠";
            case 'h':
                return "♥";
            case 'd':
                return "♦";
            default:
                return "♣";
        }
    }

    /** Screen text like "A♠". */
    public String pretty() {
        return rankText() + suitSymbol();
    }

    /** Save-file code like "As". */
    @Override
    public String toString() {
        return "" + RANKS.charAt(rank - 2) + suit;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Card)) {
            return false;
        }
        Card other = (Card) o;
        return rank == other.rank && suit == other.suit;
    }

    @Override
    public int hashCode() {
        return rank * 31 + suit;
    }
}
