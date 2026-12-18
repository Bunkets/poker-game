package org.cis1200.poker;

/** The person playing. Holds their clicked move until the model asks for it. */
public class HumanPlayer extends Player {
    private Action pending;

    public HumanPlayer(String name, int stack) {
        super(name, stack);
    }

    /** Saves the clicked move (used once). */
    void setPending(Action action) {
        pending = action;
    }

    /** Gives back the clicked move once, or null so the model waits. */
    @Override
    public Action decide(PokerModel view) {
        Action a = pending;
        pending = null;
        return a;
    }

    @Override
    public String typeCode() {
        return "HUMAN";
    }
}
