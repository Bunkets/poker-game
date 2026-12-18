package org.cis1200.poker;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.util.List;
import javax.swing.JPanel;

/** Draws the table, seats, cards and pot. Bot cards stay hidden until showdown. */
public class TablePanel extends JPanel {
    private static final int WIDTH = 820;
    private static final int HEIGHT = 520;
    private static final int CARD_W = 46;
    private static final int CARD_H = 64;
    private static final Color FELT = new Color(30, 110, 60);
    private static final Color HIGHLIGHT = new Color(255, 215, 0);
    private static final Color PLATE = new Color(15, 30, 20);
    private static final Color EMPTY_SLOT = new Color(70, 150, 95);
    private static final Color FOLDED_CARD = new Color(50, 50, 50);

    /** Where each seat goes: bottom, left, top, right. */
    private static final int[][] SEAT_POS = { { 410, 440 }, { 110, 260 }, { 410, 80 },
        { 710, 260 } };

    private PokerModel model;

    public TablePanel(PokerModel model) {
        this.model = model;
        setBackground(new Color(20, 40, 30));
    }

    /** Switches to a new game (after Load or New Game). */
    public void setModel(PokerModel model) {
        this.model = model;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        g.setColor(new Color(90, 50, 20));
        g.fillOval(60, 50, WIDTH - 120, HEIGHT - 100);
        g.setColor(FELT);
        g.fillOval(75, 65, WIDTH - 150, HEIGHT - 130);

        drawBoard(g);
        List<Player> players = model.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            drawSeat(g, players.get(i), i);
        }
    }

    private void drawBoard(Graphics g) {
        List<Card> board = model.getBoard();
        int total = 5 * CARD_W + 4 * 8;
        int x = (WIDTH - total) / 2;
        int y = HEIGHT / 2 - CARD_H / 2 - 10;
        for (int i = 0; i < 5; i++) {
            if (i < board.size()) {
                drawCard(g, board.get(i), x + i * (CARD_W + 8), y);
            } else {
                g.setColor(EMPTY_SLOT);
                g.drawRoundRect(x + i * (CARD_W + 8), y, CARD_W, CARD_H, 8, 8);
            }
        }
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        centerText(g, "Pot: " + model.getPot(), WIDTH / 2, y + CARD_H + 26);
    }

    private void drawSeat(Graphics g, Player p, int seat) {
        int cx = SEAT_POS[seat][0];
        int cy = SEAT_POS[seat][1];
        boolean isTurn = model.getStage() != Stage.HAND_OVER && model.getCurrent() == seat;

        // Hole cards
        List<Card> hole = p.getHoleCards();
        boolean faceUp = p instanceof HumanPlayer
                || (model.isRevealed() && !p.isFolded());
        int cardsY = cy - CARD_H - 4;
        for (int i = 0; i < hole.size(); i++) {
            int x = cx - CARD_W - 3 + i * (CARD_W + 6);
            if (faceUp) {
                drawCard(g, hole.get(i), x, cardsY);
            } else if (p.isFolded()) {
                g.setColor(FOLDED_CARD);
                g.fillRoundRect(x, cardsY, CARD_W, CARD_H, 8, 8);
            } else {
                drawCardBack(g, x, cardsY);
            }
        }

        // Name plate
        int w = 170;
        int h = 46;
        g.setColor(PLATE);
        g.fillRoundRect(cx - w / 2, cy, w, h, 14, 14);
        if (isTurn) {
            // Thick yellow border: 3 outlines next to each other.
            g.setColor(HIGHLIGHT);
            for (int i = 0; i < 3; i++) {
                g.drawRoundRect(cx - w / 2 + i, cy + i, w - 2 * i, h - 2 * i, 14, 14);
            }
        }
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        String name = p.getName();
        if (model.getDealer() == seat && model.getHandNumber() > 0) {
            name = name + "  (D)";
        }
        centerText(g, name, cx, cy + 18);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        String info;
        if (p.getStack() == 0 && p.getHoleCards().isEmpty()) {
            info = "out of chips";
        } else if (p.isFolded() && model.getStage() != Stage.HAND_OVER) {
            info = p.getStack() + " chips - folded";
        } else if (p.isAllIn() && model.getStage() != Stage.HAND_OVER) {
            info = "ALL-IN";
        } else {
            info = p.getStack() + " chips";
        }
        centerText(g, info, cx, cy + 36);

        // Bet this round
        int bet = model.getStreetBet(p);
        if (bet > 0) {
            g.setColor(HIGHLIGHT);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            int by = seat == 0 ? cardsY - 12 : cy + h + 16;
            centerText(g, "Bet " + bet, cx, by);
        }
    }

    private static void drawCard(Graphics g, Card c, int x, int y) {
        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g.setColor(Color.DARK_GRAY);
        g.drawRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g.setColor(c.isRed() ? new Color(200, 0, 0) : Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        centerText(g, c.rankText(), x + CARD_W / 2, y + 26);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 22));
        centerText(g, c.suitSymbol(), x + CARD_W / 2, y + 52);
    }

    private static void drawCardBack(Graphics g, int x, int y) {
        g.setColor(new Color(40, 60, 160));
        g.fillRoundRect(x, y, CARD_W, CARD_H, 8, 8);
        g.setColor(Color.WHITE);
        g.drawRoundRect(x + 3, y + 3, CARD_W - 6, CARD_H - 6, 6, 6);
    }

    private static void centerText(Graphics g, String text, int cx, int baseline) {
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, cx - width / 2, baseline);
    }
}
