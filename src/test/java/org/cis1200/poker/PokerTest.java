package org.cis1200.poker;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Model tests (no GUI). In hand 1, seat 0 deals, seat 1 is the small blind,
 * seat 2 the big blind, and seat 3 goes first. No burn cards.
 */
public class PokerTest {

    // Helpers

    private static List<Card> cards(String... codes) {
        List<Card> list = new ArrayList<>();
        for (String c : codes) {
            list.add(Card.parse(c));
        }
        return list;
    }

    private static HandValue eval(String... codes) {
        return HandEvaluator.evaluate5(cards(codes));
    }

    /** 52-card deck: these hole cards (by seat), then the board, then the rest. */
    private static Deck deckFor(String[][] holes, String... board) {
        List<Card> order = new ArrayList<>();
        for (int round = 0; round < 2; round++) {
            for (int i = 1; i <= 4; i++) {
                order.add(Card.parse(holes[i % 4][round]));
            }
        }
        order.addAll(cards(board));
        for (Card c : Deck.fullDeck()) {
            if (!order.contains(c)) {
                order.add(c);
            }
        }
        return new Deck(order);
    }

    private static final String[][] PLAIN_HOLES = { { "2c", "7d" }, { "3c", "8d" },
        { "4c", "9d" }, { "5c", "Td" } };

    /** 4 human players, so the test picks every move. */
    private static PokerModel humans(int... stacks) {
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            ps.add(new HumanPlayer("P" + i, stacks[i]));
        }
        return new PokerModel(ps, new Random(0));
    }

    private static PokerModel startedHand() {
        PokerModel m = humans(1000, 1000, 1000, 1000);
        m.startHand(deckFor(PLAIN_HOLES, "Ah", "Ks", "Qd", "Jc", "6h"));
        return m;
    }

    private static Player seat(PokerModel m, int i) {
        return m.getPlayers().get(i);
    }

    private static String save(PokerModel m) throws IOException {
        StringWriter sw = new StringWriter();
        m.writeTo(new BufferedWriter(sw));
        return sw.toString();
    }

    private static PokerModel load(String text) throws IOException {
        return PokerModel.readFrom(new BufferedReader(new StringReader(text)));
    }

    // Basic tests

    @Test
    public void testNewDeckHas52UniqueCards() {
        Deck d = new Deck(new Random(42));
        assertEquals(52, d.size());
        assertEquals(52, new HashSet<>(d.remaining()).size());
    }

    @Test
    public void testFixedDeckDealsInOrder() {
        Deck d = new Deck(cards("As", "Kd", "2c"));
        assertEquals(Card.parse("As"), d.deal());
        assertEquals(Card.parse("Kd"), d.deal());
        assertEquals(Card.parse("2c"), d.deal());
        assertEquals(0, d.size());
        assertThrows(IllegalStateException.class, () -> d.deal());
    }

    @Test
    public void testPayReducesStackAndAllInAtZero() {
        Player p = new HumanPlayer("Test", 100);
        p.pay(40);
        assertEquals(60, p.getStack());
        assertFalse(p.isAllIn());
        p.pay(60);
        assertEquals(0, p.getStack());
        assertTrue(p.isAllIn());
        assertThrows(IllegalArgumentException.class, () -> p.pay(1));
    }

    // Hand ranking

    @Test
    public void testStraightFlushBeatsQuads() {
        HandValue sf = eval("5h", "6h", "7h", "8h", "9h");
        HandValue quads = eval("As", "Ah", "Ad", "Ac", "Kd");
        assertEquals(HandValue.STRAIGHT_FLUSH, sf.getCategory());
        assertEquals(HandValue.QUADS, quads.getCategory());
        assertTrue(sf.compareTo(quads) > 0);
    }

    @Test
    public void testFlushBeatsStraight() {
        HandValue flush = eval("2d", "7d", "9d", "Jd", "Kd");
        HandValue straight = eval("Ts", "Jh", "Qd", "Kc", "As");
        assertEquals(HandValue.FLUSH, flush.getCategory());
        assertEquals(HandValue.STRAIGHT, straight.getCategory());
        assertTrue(flush.compareTo(straight) > 0);
    }

    @Test
    public void testWheelIsAStraight() {
        HandValue wheel = eval("As", "2d", "3c", "4h", "5s");
        assertEquals(HandValue.STRAIGHT, wheel.getCategory());
        assertEquals(5, wheel.getTieBreaks().get(0));
        assertEquals(1, wheel.getTieBreaks().size());
    }

    @Test
    public void testWheelLosesToSixHighStraight() {
        HandValue wheel = eval("As", "2d", "3c", "4h", "5s");
        HandValue sixHigh = eval("2s", "3d", "4c", "5h", "6s");
        assertTrue(sixHigh.compareTo(wheel) > 0);
    }

    @Test
    public void testFullHouseComparesTripsFirst() {
        HandValue tripsNines = eval("9s", "9h", "9d", "2c", "2d");
        HandValue tripsEights = eval("8s", "8h", "8d", "Ac", "Ad");
        assertEquals(HandValue.FULL_HOUSE, tripsNines.getCategory());
        assertTrue(tripsNines.compareTo(tripsEights) > 0);
    }

    @Test
    public void testKickerBreaksTieBetweenEqualPairs() {
        HandValue aceKicker = eval("Ks", "Kh", "Ad", "7c", "3d");
        HandValue queenKicker = eval("Kd", "Kc", "Qd", "7h", "3s");
        assertEquals(HandValue.PAIR, aceKicker.getCategory());
        assertTrue(aceKicker.compareTo(queenKicker) > 0);
    }

    @Test
    public void testIdenticalHandsTieExactly() {
        HandValue a = eval("As", "Kd", "9c", "7h", "3d");
        HandValue b = eval("Ac", "Kh", "9d", "7s", "3c");
        assertEquals(0, a.compareTo(b));
        assertEquals(0, b.compareTo(a));
    }

    @Test
    public void testBestFindsFlushHiddenInSevenCards() {
        HandValue v = HandEvaluator.best(cards("Ah", "Kc", "2h", "9h", "Qs", "5h", "Jh"));
        assertEquals(HandValue.FLUSH, v.getCategory());
        int[] expected = { 14, 11, 9, 5, 2 };
        List<Integer> tieBreaks = v.getTieBreaks();
        assertEquals(expected.length, tieBreaks.size());
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], tieBreaks.get(i));
        }
    }

    // Betting rules

    @Test
    public void testBlindsArePosted() {
        PokerModel m = startedHand();
        assertEquals(Stage.PREFLOP, m.getStage());
        assertEquals(10, m.getStreetBet(seat(m, 1)));
        assertEquals(990, seat(m, 1).getStack());
        assertEquals(20, m.getStreetBet(seat(m, 2)));
        assertEquals(980, seat(m, 2).getStack());
        assertEquals(30, m.getPot());
        assertEquals(20, m.getCurrentBet());
        assertEquals(3, m.getCurrent());
    }

    @Test
    public void testCheckFacingBetIsIllegal() {
        PokerModel m = startedHand();
        assertFalse(m.isLegal(Action.check()));
        assertTrue(m.isLegal(Action.call()));
        assertFalse(m.humanAct(Action.check()));
        assertEquals(3, m.getCurrent());
        assertEquals(1000, seat(m, 3).getStack());
    }

    @Test
    public void testRaiseBelowMinimumIsIllegal() {
        PokerModel m = startedHand();
        assertEquals(40, m.getMinRaiseTo());
        assertFalse(m.isLegal(Action.raiseTo(30)));
        assertTrue(m.isLegal(Action.raiseTo(40)));
        assertTrue(m.isLegal(Action.raiseTo(1000)));
        assertFalse(m.isLegal(Action.raiseTo(1001)));
    }

    @Test
    public void testEveryoneCallsThenFlopIsDealt() {
        PokerModel m = startedHand();
        assertTrue(m.humanAct(Action.call()));
        assertTrue(m.humanAct(Action.call()));
        assertTrue(m.humanAct(Action.call()));
        assertEquals(Stage.PREFLOP, m.getStage()); // big blind still gets to act
        assertTrue(m.humanAct(Action.check()));
        assertEquals(Stage.FLOP, m.getStage());
        assertEquals(cards("Ah", "Ks", "Qd"), m.getBoard());
        assertEquals(80, m.getPot());
        assertEquals(0, m.getCurrentBet());
        assertEquals(1, m.getCurrent());
    }

    @Test
    public void testLastPlayerWinsPotWhenOthersFold() {
        PokerModel m = startedHand();
        m.humanAct(Action.fold());
        m.humanAct(Action.fold());
        m.humanAct(Action.fold());
        assertEquals(Stage.HAND_OVER, m.getStage());
        assertEquals(1010, seat(m, 2).getStack());
        assertEquals(990, seat(m, 1).getStack());
        assertEquals(0, m.getPot()); // pot was paid out
        assertFalse(m.isRevealed());
        assertTrue(m.getBoard().isEmpty());
    }

    @Test
    public void testShortAllInCreatesSidePot() {
        PokerModel m = humans(100, 1000, 1000, 1000);
        String[][] holes = { { "As", "Ah" }, { "2c", "7d" }, { "3c", "8d" }, { "Ks", "Kh" } };
        m.startHand(deckFor(holes, "4s", "9h", "Jd", "2h", "5c"));
        m.humanAct(Action.raiseTo(200)); // seat 3
        m.humanAct(Action.call()); // seat 0 calls all-in for 100
        m.humanAct(Action.fold()); // seat 1
        m.humanAct(Action.fold()); // seat 2
        assertEquals(Stage.HAND_OVER, m.getStage());
        assertEquals(5, m.getBoard().size());
        assertTrue(m.isRevealed());
        // Main pot: 100 + 100 + 10 + 20 = 230 to the aces.
        assertEquals(230, seat(m, 0).getStack());
        // Side pot: seat 3 gets its extra 100 back.
        assertEquals(900, seat(m, 3).getStack());
        int total = 0;
        for (Player p : m.getPlayers()) {
            total += p.getStack();
        }
        assertEquals(3100, total);
    }

    @Test
    public void testSplitPotDividesEvenly() {
        PokerModel royal = humans(1000, 1000, 1000, 1000);
        royal.startHand(deckFor(PLAIN_HOLES, "As", "Ks", "Qs", "Js", "Ts"));
        royal.humanAct(Action.call()); // seat 3
        royal.humanAct(Action.fold()); // seat 0
        royal.humanAct(Action.fold()); // seat 1 loses its small blind
        royal.humanAct(Action.check()); // seat 2
        for (int i = 0; i < 6; i++) {
            assertTrue(royal.humanAct(Action.check()));
        }
        assertEquals(Stage.HAND_OVER, royal.getStage());
        // Royal flush on the board, so they split 50.
        assertEquals(1005, seat(royal, 2).getStack());
        assertEquals(1005, seat(royal, 3).getStack());
        assertEquals(990, seat(royal, 1).getStack());
        assertEquals(1000, seat(royal, 0).getStack());
    }

    @Test
    public void testSaveThenLoadGivesSameState() throws IOException {
        PokerModel m = startedHand();
        m.humanAct(Action.raiseTo(60));
        m.humanAct(Action.call());
        m.humanAct(Action.call());
        m.humanAct(Action.call());
        assertEquals(Stage.FLOP, m.getStage());

        String text = save(m);
        PokerModel copy = load(text);
        assertEquals(text, save(copy));
        assertEquals(m.getPot(), copy.getPot());
        assertEquals(m.getBoard(), copy.getBoard());
        assertEquals(m.getCurrent(), copy.getCurrent());
        assertEquals(seat(m, 3).getHoleCards(), seat(copy, 3).getHoleCards());

        // Same moves, same turn card.
        for (PokerModel g : new PokerModel[] { m, copy }) {
            for (int i = 0; i < 4; i++) {
                g.humanAct(Action.check());
            }
        }
        assertEquals(Stage.TURN, copy.getStage());
        assertEquals(m.getBoard(), copy.getBoard());
    }

    @Test
    public void testMalformedFilesThrow() throws IOException {
        String good = save(startedHand());
        assertThrows(SaveFormatException.class, () -> load(""));
        assertThrows(SaveFormatException.class,
                () -> load(good.replace("HOLDEM_SAVE", "NOT_A_SAVE")));
        // A missing value, then a value that isn't a number.
        assertThrows(SaveFormatException.class,
                () -> load(good.replace("1 0 PREFLOP 3 20 20", "1 0 PREFLOP 3 20")));
        assertThrows(SaveFormatException.class,
                () -> load(good.replace("1 0 PREFLOP 3 20 20", "x 0 PREFLOP 3 20 20")));
        // Seat 1 gets seat 0's cards, so cards repeat.
        String dup = good.replace(",3c 8d,", ",2c 7d,");
        assertThrows(SaveFormatException.class, () -> load(dup));
    }

    @Test
    public void testInconsistentSavesThrow() throws IOException {
        String good = save(startedHand());
        // Chips from nowhere.
        assertThrows(SaveFormatException.class,
                () -> load(good.replace(",P0,1000,", ",P0,5000,")));
        // Everyone folded except the player to act (seat 3).
        String oneLeft = good.replace("2c 7d,0,", "2c 7d,1,").replace("3c 8d,0,", "3c 8d,1,")
                .replace("4c 9d,0,", "4c 9d,1,");
        assertThrows(SaveFormatException.class, () -> load(oneLeft));
    }

    @Test
    public void testLoadIgnoresBlankLines() throws IOException {
        PokerModel m = startedHand();
        String text = save(m);
        String spaced = "\n" + text.replace("\n", "\n   \n");
        assertEquals(text, save(load(spaced)));
    }

    @Test
    public void testTightBotFoldsJunkThroughDynamicDispatch() {
        List<Player> ps = new ArrayList<>();
        ps.add(new HumanPlayer("You", 1000));
        ps.add(new HumanPlayer("P1", 1000));
        ps.add(new HumanPlayer("P2", 1000));
        ps.add(new TightBot("Bot", 1000));
        PokerModel m = new PokerModel(ps, new Random(0));
        String[][] holes = { { "As", "Ah" }, { "3c", "8d" }, { "4c", "9d" }, { "7c", "2d" } };
        m.startHand(deckFor(holes, "Kh", "Qs", "Jd", "6c", "5h"));
        // The bot went first and folded 7-2.
        assertTrue(seat(m, 3).isFolded());
        assertEquals(0, m.getCurrent());
        assertTrue(m.isHumanTurn());
    }

    @Test
    public void testStandardGamePlaysManyHandsWithoutLosingChips() {
        PokerModel m = PokerModel.standardGame(7);
        for (int hand = 0; hand < 50 && !m.isGameOver(); hand++) {
            m.startHand();
            while (m.isHumanTurn()) {
                Action a = m.isLegal(Action.check()) ? Action.check() : Action.call();
                assertTrue(m.humanAct(a));
            }
            assertEquals(Stage.HAND_OVER, m.getStage());
            int total = 0;
            for (Player p : m.getPlayers()) {
                total += p.getStack();
            }
            assertEquals(4 * PokerModel.STARTING_CHIPS, total);
        }
    }
}
