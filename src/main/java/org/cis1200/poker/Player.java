package org.cis1200.poker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** One seat: name, chips, hole cards and two flags. Each subclass decides differently. */
public abstract class Player {
    private final String name;
    private int stack;
    private final List<Card> holeCards = new ArrayList<>();
    private boolean folded;
    private boolean acted;

    protected Player(String name, int stack) {
        if (name == null || name.trim().isEmpty() || name.contains(",")) {
            throw new IllegalArgumentException("Bad player name: " + name);
        }
        if (stack < 0) {
            throw new IllegalArgumentException("Stack cannot be negative");
        }
        this.name = name;
        this.stack = stack;
    }

    /** Picks the next move. Returns null if the player hasn't chosen yet. */
    public abstract Action decide(PokerModel view);

    /** Type name for save files, like "TIGHT". */
    public abstract String typeCode();

    public String getName() {
        return name;
    }

    public int getStack() {
        return stack;
    }

    /** Read-only copy of the hole cards. */
    public List<Card> getHoleCards() {
        return Collections.unmodifiableList(new ArrayList<>(holeCards));
    }

    public boolean isFolded() {
        return folded;
    }

    public boolean hasActed() {
        return acted;
    }

    /** All-in means still in the hand with 0 chips. */
    public boolean isAllIn() {
        return !folded && stack == 0;
    }

    /** True if this player can still bet this hand. */
    public boolean canAct() {
        return !folded && stack > 0;
    }

    /** Takes chips from the stack. Throws if the amount is negative or too big. */
    int pay(int amount) {
        if (amount < 0 || amount > stack) {
            throw new IllegalArgumentException("Cannot pay " + amount + " from " + stack);
        }
        stack -= amount;
        return amount;
    }

    /** Adds chips won. */
    void win(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Cannot win a negative amount");
        }
        stack += amount;
    }

    void receive(Card c) {
        if (holeCards.size() >= 2) {
            throw new IllegalStateException(name + " already has two cards");
        }
        holeCards.add(c);
    }

    void setFolded(boolean folded) {
        this.folded = folded;
    }

    void setActed(boolean acted) {
        this.acted = acted;
    }

    /** Clears cards and flags. No chips means sitting out. */
    void resetForHand() {
        holeCards.clear();
        acted = false;
        folded = stack == 0;
    }

    // Helpers for the bots

    /** Check if it's free, else fold. */
    protected Action checkOrFold(PokerModel view) {
        if (view.amountToCall(this) == 0) {
            return Action.check();
        }
        return Action.fold();
    }

    /** Check if it's free, else call. */
    protected Action checkOrCall(PokerModel view) {
        if (view.amountToCall(this) == 0) {
            return Action.check();
        }
        return Action.call();
    }

    /** Raise to about the target if allowed, else check or call. */
    protected Action raiseOrCall(PokerModel view, int target) {
        if (view.canRaise(this)) {
            return Action.raiseTo(view.clampRaise(this, target));
        }
        return checkOrCall(view);
    }

    @Override
    public String toString() {
        return name;
    }
}
