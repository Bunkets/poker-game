package org.cis1200.poker;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Pushy bot: raises a lot, bets the pot, and sometimes bluffs. */
public class AggressiveBot extends Player {
    private final Random rng;

    public AggressiveBot(String name, int stack, Random rng) {
        super(name, stack);
        this.rng = rng;
    }

    @Override
    public Action decide(PokerModel view) {
        List<Card> hole = getHoleCards();
        if (view.getStage() == Stage.PREFLOP) {
            return preflop(view, hole.get(0), hole.get(1));
        }
        return postflop(view, hole);
    }

    private Action preflop(PokerModel view, Card a, Card b) {
        int hi = Math.max(a.getRank(), b.getRank());
        int lo = Math.min(a.getRank(), b.getRank());
        boolean decent = hi == lo || hi >= 13 || lo >= 8
                || (a.getSuit() == b.getSuit() && hi - lo <= 2);
        if (decent) {
            if (view.getCurrentBet() < 4 * PokerModel.BIG_BLIND) {
                return raiseOrCall(view, 3 * view.getCurrentBet());
            }
            return Action.call();
        }
        if (view.amountToCall(this) == 0) {
            return Action.check();
        }
        if (view.amountToCall(this) <= PokerModel.BIG_BLIND && rng.nextInt(100) < 30) {
            return Action.call();
        }
        return Action.fold();
    }

    private Action postflop(PokerModel view, List<Card> hole) {
        List<Card> all = new ArrayList<>(hole);
        all.addAll(view.getBoard());
        int category = HandEvaluator.best(all).getCategory();

        if (view.amountToCall(this) == 0) {
            boolean bluff = rng.nextInt(100) < 30;
            if (category >= HandValue.PAIR || bluff) {
                return raiseOrCall(view, view.getPot());
            }
            return Action.check();
        }
        if (category >= HandValue.TWO_PAIR) {
            return raiseOrCall(view, view.getCurrentBet() * 2);
        }
        if (category == HandValue.PAIR || rng.nextInt(100) < 15) {
            return Action.call();
        }
        return Action.fold();
    }

    @Override
    public String typeCode() {
        return "AGGRESSIVE";
    }
}
