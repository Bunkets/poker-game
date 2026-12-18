package org.cis1200.poker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.TreeSet;

/**
 * All the game state and rules (no GUI). Bots play right away inside the
 * model until it's the human's turn again or the hand ends.
 */
public class PokerModel {
    public static final int NUM_SEATS = 4;
    public static final int SMALL_BLIND = 10;
    public static final int BIG_BLIND = 20;
    public static final int STARTING_CHIPS = 1000;
    private static final String HEADER = "HOLDEM_SAVE";

    private final List<Player> players;
    private final Random rng;
    private Deck deck;
    private final List<Card> board = new ArrayList<>();
    /** Chips each player put in this hand. */
    private final LinkedHashMap<Player, Integer> contributions = new LinkedHashMap<>();
    /** Chips each player bet this round. */
    private final LinkedHashMap<Player, Integer> streetBets = new LinkedHashMap<>();
    private final List<String> log = new ArrayList<>();

    private int dealer;
    private int current;
    private Stage stage = Stage.HAND_OVER;
    private int currentBet;
    private int lastRaise;
    private int handNumber;

    /** New game with these 4 players (seat 0 is the human). Nothing is dealt yet. */
    public PokerModel(List<Player> players, Random rng) {
        if (players == null || players.size() != NUM_SEATS) {
            throw new IllegalArgumentException("Need exactly " + NUM_SEATS + " players");
        }
        this.players = new ArrayList<>(players);
        this.rng = rng;
        this.deck = new Deck(rng);
        this.dealer = NUM_SEATS - 1;
        this.lastRaise = BIG_BLIND;
        for (Player p : this.players) {
            contributions.put(p, 0);
            streetBets.put(p, 0);
        }
    }

    /** The normal game: you vs. Tight, Aggressive and Tight bots. */
    public static PokerModel standardGame(long seed) {
        List<Player> ps = new ArrayList<>();
        ps.add(new HumanPlayer("Player", STARTING_CHIPS));
        ps.add(new TightBot("Tight Tina", STARTING_CHIPS));
        ps.add(new AggressiveBot("Aggro Al", STARTING_CHIPS, new Random(seed + 1)));
        ps.add(new TightBot("Tight Ted", STARTING_CHIPS));
        return new PokerModel(ps, new Random(seed));
    }

    // Starting a hand

    /** New hand with a shuffled deck. */
    public void startHand() {
        startHand(new Deck(rng));
    }

    /**
     * New hand from this deck: move the dealer, post blinds, deal, then let the
     * bots play. Throws if a hand is still going or the game is over.
     */
    public void startHand(Deck newDeck) {
        if (stage != Stage.HAND_OVER || isGameOver()) {
            throw new IllegalStateException("Can't start a hand now");
        }
        deck = newDeck;
        handNumber++;
        board.clear();
        for (Player p : players) {
            p.resetForHand();
            contributions.put(p, 0);
            streetBets.put(p, 0);
        }
        dealer = nextWithChips(dealer);
        int sb = nextWithChips(dealer);
        int bb = nextWithChips(sb);
        addLog("--- Hand " + handNumber + " ---");
        putIn(players.get(sb), Math.min(SMALL_BLIND, players.get(sb).getStack()));
        putIn(players.get(bb), Math.min(BIG_BLIND, players.get(bb).getStack()));
        currentBet = BIG_BLIND;
        lastRaise = BIG_BLIND;
        stage = Stage.PREFLOP;

        // Two cards each, one at a time, starting left of the dealer.
        for (int round = 0; round < 2; round++) {
            for (int i = 1; i <= NUM_SEATS; i++) {
                Player p = players.get((dealer + i) % NUM_SEATS);
                if (!p.isFolded()) {
                    p.receive(deck.deal());
                }
            }
        }
        current = nextToAct(bb);
        runUntilHumanOrHandOver();
    }

    // Acting

    /** Can the current player make this move right now? */
    public boolean isLegal(Action a) {
        if (a == null || stage == Stage.HAND_OVER) {
            return false;
        }
        Player p = players.get(current);
        if (!p.canAct()) {
            return false;
        }
        switch (a.getType()) {
            case FOLD:
                return true;
            case CHECK:
                return amountToCall(p) == 0;
            case CALL:
                return amountToCall(p) > 0;
            case RAISE:
                int max = maxRaiseTo(p);
                int amount = a.getAmount();
                return canRaise(p) && amount <= max
                        && (amount >= getMinRaiseTo() || amount == max);
            default:
                return false;
        }
    }

    /** Plays the human's move, then the bots'. Returns false if it's not allowed. */
    public boolean humanAct(Action a) {
        if (!isHumanTurn() || !isLegal(a)) {
            return false;
        }
        ((HumanPlayer) players.get(current)).setPending(a);
        runUntilHumanOrHandOver();
        return true;
    }

    /**
     * Main loop. Each player's own decide() runs (dynamic dispatch). A human
     * with no move returns null, which pauses the loop.
     */
    private void runUntilHumanOrHandOver() {
        while (stage != Stage.HAND_OVER) {
            if (bettingRoundComplete()) {
                advanceStage();
                continue;
            }
            Player p = players.get(current);
            Action a = p.decide(this);
            if (a == null) {
                break;
            }
            if (!isLegal(a)) {
                // A bot tried something illegal, so check or fold instead.
                a = amountToCall(p) == 0 ? Action.check() : Action.fold();
            }
            apply(a);
        }
    }

    private void apply(Action a) {
        Player p = players.get(current);
        if (a.getType() == Action.Type.FOLD) {
            p.setFolded(true);
            addLog(p + " folds");
        } else if (a.getType() == Action.Type.CHECK) {
            addLog(p + " checks");
        } else if (a.getType() == Action.Type.CALL) {
            int paid = Math.min(amountToCall(p), p.getStack());
            putIn(p, paid);
            addLog(p + " calls " + paid);
        } else {
            int raiseTo = a.getAmount();
            putIn(p, raiseTo - getStreetBet(p));
            lastRaise = Math.max(lastRaise, raiseTo - currentBet);
            currentBet = raiseTo;
            // Everyone has to answer the raise.
            for (Player other : players) {
                other.setActed(false);
            }
            addLog(p + " raises to " + raiseTo);
        }
        p.setActed(true);

        List<Player> live = livePlayers();
        if (live.size() == 1) {
            Player winner = live.get(0);
            addLog(winner + " wins " + getPot() + " (everyone else folded)");
            winner.win(getPot());
            endHand();
        } else {
            current = nextToAct(current);
        }
    }

    private void putIn(Player p, int amount) {
        p.pay(amount);
        streetBets.put(p, getStreetBet(p) + amount);
        contributions.put(p, getContribution(p) + amount);
    }

    /**
     * The round is over when everyone who can still bet has acted and matched
     * the bet. If only one player can still bet, they just need to match.
     */
    private boolean bettingRoundComplete() {
        List<Player> actors = new ArrayList<>();
        for (Player p : players) {
            if (p.canAct()) {
                actors.add(p);
            }
        }
        if (actors.size() == 1) {
            return getStreetBet(actors.get(0)) >= currentBet;
        }
        for (Player p : actors) {
            if (!p.hasActed() || getStreetBet(p) != currentBet) {
                return false;
            }
        }
        return true;
    }

    /** Goes to the next street (deals cards) or the showdown. */
    private void advanceStage() {
        for (Player p : players) {
            streetBets.put(p, 0);
            p.setActed(false);
        }
        currentBet = 0;
        lastRaise = BIG_BLIND;
        if (stage == Stage.PREFLOP) {
            stage = Stage.FLOP;
            dealBoard(3);
        } else if (stage == Stage.FLOP) {
            stage = Stage.TURN;
            dealBoard(1);
        } else if (stage == Stage.TURN) {
            stage = Stage.RIVER;
            dealBoard(1);
        } else {
            showdown();
            return;
        }
        current = nextToAct(dealer);
    }

    private void dealBoard(int n) {
        for (int i = 0; i < n; i++) {
            board.add(deck.deal());
        }
        String text = stage + ":";
        for (Card c : board) {
            text += " " + c.pretty();
        }
        addLog(text);
    }

    // Ending a hand

    private void showdown() {
        for (Player p : livePlayers()) {
            List<Card> hole = p.getHoleCards();
            addLog(p + " shows " + hole.get(0).pretty() + " " + hole.get(1).pretty()
                    + " (" + handValueOf(p).categoryName() + ")");
        }
        awardPots();
        endHand();
    }

    private void endHand() {
        stage = Stage.HAND_OVER;
        // The pot is paid out, so clear all the bets.
        for (Player p : players) {
            streetBets.put(p, 0);
            contributions.put(p, 0);
        }
        currentBet = 0;
        if (isGameOver()) {
            addLog("Game over!");
        }
    }

    /**
     * Pays the main pot and any side pots. Each pot goes up to one live
     * player's total bet, and only players who bet at least that much can win
     * it. That way an all-in player can only win what they could match.
     */
    private void awardPots() {
        List<Player> live = livePlayers();
        TreeSet<Integer> levels = new TreeSet<>();
        for (Player p : live) {
            levels.add(getContribution(p));
        }
        int prev = 0;
        List<Player> winners = new ArrayList<>();
        for (int level : levels) {
            int pot = 0;
            for (Player p : players) {
                pot += Math.max(0, Math.min(getContribution(p), level) - prev);
            }
            winners = bestHands(live, level);
            payOut(pot, winners);
            prev = level;
        }
        // Chips above every live player's total (from folded players) go to
        // the last winners. This almost never happens.
        int leftover = 0;
        for (Player p : players) {
            leftover += Math.max(0, getContribution(p) - prev);
        }
        if (leftover > 0) {
            payOut(leftover, winners);
        }
    }

    /** The best hands among live players who put in at least this much. */
    private List<Player> bestHands(List<Player> live, int level) {
        List<Player> winners = new ArrayList<>();
        HandValue best = null;
        for (Player p : live) {
            if (getContribution(p) < level) {
                continue;
            }
            HandValue v = handValueOf(p);
            if (best == null || v.compareTo(best) > 0) {
                best = v;
                winners.clear();
                winners.add(p);
            } else if (v.compareTo(best) == 0) {
                winners.add(p);
            }
        }
        return winners;
    }

    /** Splits a pot evenly. Any odd chips go to the first winner. */
    private void payOut(int pot, List<Player> winners) {
        int share = pot / winners.size();
        int odd = pot % winners.size();
        for (Player w : winners) {
            w.win(share + odd);
            addLog(w + " wins " + (share + odd));
            odd = 0;
        }
    }

    private HandValue handValueOf(Player p) {
        List<Card> seven = new ArrayList<>(p.getHoleCards());
        seven.addAll(board);
        return HandEvaluator.best(seven);
    }

    // Seat helpers

    private int nextWithChips(int from) {
        for (int i = 1; i <= NUM_SEATS; i++) {
            int seat = (from + i) % NUM_SEATS;
            if (players.get(seat).getStack() > 0) {
                return seat;
            }
        }
        return from;
    }

    private int nextToAct(int from) {
        for (int i = 1; i <= NUM_SEATS; i++) {
            int seat = (from + i) % NUM_SEATS;
            if (players.get(seat).canAct()) {
                return seat;
            }
        }
        return from;
    }

    private List<Player> livePlayers() {
        List<Player> live = new ArrayList<>();
        for (Player p : players) {
            if (!p.isFolded()) {
                live.add(p);
            }
        }
        return live;
    }

    private void addLog(String line) {
        log.add(line);
    }

    // Getters used by the bots and the GUI

    /** Chips bet this round. */
    public int getStreetBet(Player p) {
        return streetBets.get(p);
    }

    /** Chips put in this hand. */
    public int getContribution(Player p) {
        return contributions.get(p);
    }

    /** Chips needed to call. */
    public int amountToCall(Player p) {
        return Math.max(0, currentBet - getStreetBet(p));
    }

    /** Smallest raise-to amount. */
    public int getMinRaiseTo() {
        return currentBet + Math.max(lastRaise, BIG_BLIND);
    }

    /** Biggest raise-to amount (all-in). */
    public int maxRaiseTo(Player p) {
        return getStreetBet(p) + p.getStack();
    }

    /** A player can raise if they have chips past the current bet. */
    public boolean canRaise(Player p) {
        return p.canAct() && maxRaiseTo(p) > currentBet;
    }

    /** Fits a raise amount into the legal range. */
    public int clampRaise(Player p, int desired) {
        int max = maxRaiseTo(p);
        int min = Math.min(getMinRaiseTo(), max);
        return Math.max(min, Math.min(desired, max));
    }

    /** Total chips in the pot. */
    public int getPot() {
        int pot = 0;
        for (int c : contributions.values()) {
            pot += c;
        }
        return pot;
    }

    public int getCurrentBet() {
        return currentBet;
    }

    public Stage getStage() {
        return stage;
    }

    public int getHandNumber() {
        return handNumber;
    }

    public int getDealer() {
        return dealer;
    }

    /** Seat whose turn it is. */
    public int getCurrent() {
        return current;
    }

    /** True after a showdown, so the hands still in are shown. */
    public boolean isRevealed() {
        return stage == Stage.HAND_OVER && handNumber > 0 && livePlayers().size() >= 2;
    }

    /** Read-only copy of the board. */
    public List<Card> getBoard() {
        return Collections.unmodifiableList(new ArrayList<>(board));
    }

    /** Read-only list of players. */
    public List<Player> getPlayers() {
        return Collections.unmodifiableList(players);
    }

    /** Read-only copy of the log. */
    public List<String> getLog() {
        return Collections.unmodifiableList(new ArrayList<>(log));
    }

    /** The human always sits in seat 0. */
    public Player getHuman() {
        return players.get(0);
    }

    /** Is it a human's turn? */
    public boolean isHumanTurn() {
        return stage != Stage.HAND_OVER && players.get(current) instanceof HumanPlayer;
    }

    /** Game over when the human or every bot is out of chips. */
    public boolean isGameOver() {
        if (stage != Stage.HAND_OVER) {
            return false;
        }
        int botChips = 0;
        for (int i = 1; i < NUM_SEATS; i++) {
            botChips += players.get(i).getStack();
        }
        return getHuman().getStack() == 0 || botChips == 0;
    }

    // Saving and loading

    /**
     * Saves the whole game as text:
     * HOLDEM_SAVE
     * hand dealer stage current currentBet lastRaise
     * board cards (or "none")
     * deck cards, in order (or "none")
     * one line per player: type,name,stack,cards,folded,acted,contrib,street
     */
    public void writeTo(BufferedWriter out) throws IOException {
        out.write(HEADER);
        out.newLine();
        out.write(handNumber + " " + dealer + " " + stage + " " + current + " " + currentBet
                + " " + lastRaise);
        out.newLine();
        out.write(cardsToText(board));
        out.newLine();
        out.write(cardsToText(deck.remaining()));
        out.newLine();
        for (Player p : players) {
            out.write(p.typeCode() + "," + p.getName() + "," + p.getStack() + ","
                    + cardsToText(p.getHoleCards()) + "," + (p.isFolded() ? 1 : 0) + ","
                    + (p.hasActed() ? 1 : 0) + "," + getContribution(p) + ","
                    + getStreetBet(p));
            out.newLine();
        }
        out.flush();
    }

    private static String cardsToText(List<Card> cards) {
        if (cards.isEmpty()) {
            return "none";
        }
        String text = "";
        for (Card c : cards) {
            text += c + " ";
        }
        return text.trim();
    }

    /**
     * Loads a game saved by writeTo. Blank lines are skipped. Any bad or
     * missing value throws SaveFormatException.
     */
    public static PokerModel readFrom(BufferedReader in) throws IOException {
        try {
            if (!HEADER.equals(nextLine(in))) {
                throw new SaveFormatException("Not a save file");
            }
            String[] info = nextLine(in).split(" ");
            List<Card> boardCards = parseCards(nextLine(in));
            List<Card> deckCards = parseCards(nextLine(in));
            List<String[]> rows = new ArrayList<>();
            List<Player> ps = new ArrayList<>();
            for (int i = 0; i < NUM_SEATS; i++) {
                String[] f = nextLine(in).split(",");
                if (f.length != 8) {
                    throw new SaveFormatException("A player line needs 8 values");
                }
                rows.add(f);
                ps.add(makePlayer(f[0], f[1], Integer.parseInt(f[2])));
            }
            if (info.length != 6 || nextLine(in) != null) {
                throw new SaveFormatException("Wrong number of values or lines");
            }

            PokerModel m = new PokerModel(ps, new Random());
            m.handNumber = Integer.parseInt(info[0]);
            m.dealer = Integer.parseInt(info[1]);
            m.stage = Stage.valueOf(info[2]);
            m.current = Integer.parseInt(info[3]);
            m.currentBet = Integer.parseInt(info[4]);
            m.lastRaise = Integer.parseInt(info[5]);
            m.board.addAll(boardCards);
            m.deck = new Deck(deckCards);
            List<Card> allCards = new ArrayList<>(boardCards);
            allCards.addAll(deckCards);
            for (int i = 0; i < NUM_SEATS; i++) {
                Player p = ps.get(i);
                String[] f = rows.get(i);
                for (Card c : parseCards(f[3])) {
                    p.receive(c);
                    allCards.add(c);
                }
                p.setFolded(f[4].equals("1"));
                p.setActed(f[5].equals("1"));
                m.contributions.put(p, Integer.parseInt(f[6]));
                m.streetBets.put(p, Integer.parseInt(f[7]));
            }
            m.checkLoaded(allCards);
            m.addLog("Game loaded");
            m.runUntilHumanOrHandOver();
            return m;
        } catch (RuntimeException e) {
            // Bad numbers, bad cards, unknown stage, and so on.
            throw new SaveFormatException("Bad save file: " + e.getMessage());
        }
    }

    /** Checks that a loaded game makes sense, so it can't break later. */
    private void checkLoaded(List<Card> allCards) throws SaveFormatException {
        if (!(players.get(0) instanceof HumanPlayer)) {
            throw new SaveFormatException("Seat 0 must be the human");
        }
        if (allCards.size() != 52 || new HashSet<>(allCards).size() != 52) {
            throw new SaveFormatException("Cards must be 52 with no repeats");
        }
        if (dealer < 0 || dealer >= NUM_SEATS || current < 0 || current >= NUM_SEATS) {
            throw new SaveFormatException("Seat number out of range");
        }
        int total = 0;
        int maxStreet = 0;
        for (Player p : players) {
            if (getContribution(p) < 0 || getStreetBet(p) < 0
                    || getStreetBet(p) > getContribution(p)) {
                throw new SaveFormatException("Bad bet amounts");
            }
            total += p.getStack() + getContribution(p);
            maxStreet = Math.max(maxStreet, getStreetBet(p));
        }
        if (total != NUM_SEATS * STARTING_CHIPS) {
            throw new SaveFormatException("Chips don't add up to " + NUM_SEATS * STARTING_CHIPS);
        }
        if (stage == Stage.HAND_OVER) {
            return;
        }
        // A hand in progress must be one that could really happen.
        int[] boardSizes = { 0, 3, 4, 5 };
        if (board.size() != boardSizes[stage.ordinal()] || livePlayers().size() < 2
                || maxStreet > currentBet || !players.get(current).canAct()) {
            throw new SaveFormatException("The hand in progress doesn't make sense");
        }
        for (Player p : livePlayers()) {
            if (p.getHoleCards().size() != 2) {
                throw new SaveFormatException(p + " is in the hand without 2 cards");
            }
        }
    }

    private static Player makePlayer(String type, String name, int stack)
            throws SaveFormatException {
        if (type.equals("HUMAN")) {
            return new HumanPlayer(name, stack);
        } else if (type.equals("TIGHT")) {
            return new TightBot(name, stack);
        } else if (type.equals("AGGRESSIVE")) {
            return new AggressiveBot(name, stack, new Random());
        }
        throw new SaveFormatException("Unknown player type: " + type);
    }

    /** The next line that isn't blank, or null at the end of the file. */
    private static String nextLine(BufferedReader in) throws IOException {
        String line = in.readLine();
        while (line != null && line.trim().isEmpty()) {
            line = in.readLine();
        }
        return line == null ? null : line.trim();
    }

    private static List<Card> parseCards(String text) {
        List<Card> cards = new ArrayList<>();
        if (!text.equals("none")) {
            for (String code : text.split(" ")) {
                cards.add(Card.parse(code));
            }
        }
        return cards;
    }
}
