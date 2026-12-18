package org.cis1200.poker;

import java.util.ArrayList;
import java.util.List;

/**
 * Careful bot. Before the flop: only pairs, two cards 10 or higher, or a
 * suited ace. After: bets with a real pair or better, else checks or folds.
 */
public class TightBot extends Player {

    public TightBot(String name, int stack) {
        super(name, stack);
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
        boolean pair = a.getRank() == b.getRank();
        boolean bothHigh = a.getRank() >= 10 && b.getRank() >= 10;
        boolean suitedAce = a.getSuit() == b.getSuit()
                && (a.getRank() == 14 || b.getRank() == 14);
        if (!pair && !bothHigh && !suitedAce) {
            return checkOrFold(view);
        }
        boolean premium = (pair && a.getRank() >= 10)
                || (a.getRank() + b.getRank() >= 27);
        if (premium && view.getCurrentBet() <= PokerModel.BIG_BLIND) {
            return raiseOrCall(view, 3 * PokerModel.BIG_BLIND);
        }
        return checkOrCall(view);
    }

    private Action postflop(PokerModel view, List<Card> hole) {
        List<Card> board = view.getBoard();
        List<Card> all = new ArrayList<>(hole);
        all.addAll(board);
        HandValue hv = HandEvaluator.best(all);

        boolean usesHoleCard = hole.get(0).getRank() == hole.get(1).getRank();
        for (Card h : hole) {
            for (Card c : board) {
                if (c.getRank() == h.getRank()) {
                    usesHoleCard = true;
                }
            }
        }
        boolean made = hv.getCategory() >= HandValue.PAIR && usesHoleCard
                || hv.getCategory() >= HandValue.STRAIGHT;

        if (!made) {
            return checkOrFold(view);
        }
        if (view.amountToCall(this) == 0) {
            return raiseOrCall(view, view.getPot() / 2);
        }
        if (hv.getCategory() >= HandValue.TRIPS) {
            return raiseOrCall(view, view.getMinRaiseTo());
        }
        return Action.call();
    }

    @Override
    public String typeCode() {
        return "TIGHT";
    }
}
