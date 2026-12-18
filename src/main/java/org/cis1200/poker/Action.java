package org.cis1200.poker;

/** One move. For a raise, the amount is the new total bet this round, not the extra. */
public final class Action {
    /** Kinds of move. */
    public enum Type {
        FOLD, CHECK, CALL, RAISE
    }

    private final Type type;
    private final int amount;

    private Action(Type type, int amount) {
        this.type = type;
        this.amount = amount;
    }

    public static Action fold() {
        return new Action(Type.FOLD, 0);
    }

    public static Action check() {
        return new Action(Type.CHECK, 0);
    }

    public static Action call() {
        return new Action(Type.CALL, 0);
    }

    /** Bet or raise so this player's bet this round becomes raiseTo. */
    public static Action raiseTo(int raiseTo) {
        return new Action(Type.RAISE, raiseTo);
    }

    public Type getType() {
        return type;
    }

    /** Raise-to amount (0 if it isn't a raise). */
    public int getAmount() {
        return amount;
    }

    @Override
    public String toString() {
        if (type == Type.RAISE) {
            return "RAISE to " + amount;
        }
        return type.toString();
    }
}
