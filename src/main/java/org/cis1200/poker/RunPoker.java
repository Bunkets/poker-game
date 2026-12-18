package org.cis1200.poker;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** The window: table, status line, buttons and log. The rules are in PokerModel. */
public class RunPoker implements Runnable {
    private static final String SAVE_FILE = "saves/holdem_save.txt";

    private PokerModel model;
    private JFrame frame;
    private TablePanel table;
    private JLabel status;
    private JTextArea logArea;
    private JButton foldButton;
    private JButton checkButton;
    private JButton callButton;
    private JButton raiseButton;
    private JButton allInButton;
    private JButton nextHandButton;

    @Override
    public void run() {
        model = PokerModel.standardGame(System.currentTimeMillis());
        frame = new JFrame("Texas Hold'em");
        frame.setLocation(200, 100);

        // Top: status line and game buttons
        JPanel top = new JPanel();
        status = new JLabel("Setting up...");
        nextHandButton = new JButton("Next Hand");
        nextHandButton.addActionListener(e -> nextHand());
        JButton save = new JButton("Save");
        save.addActionListener(e -> save());
        JButton load = new JButton("Load");
        load.addActionListener(e -> load());
        JButton instructions = new JButton("Instructions");
        instructions.addActionListener(e -> showInstructions());
        top.add(status);
        top.add(nextHandButton);
        top.add(save);
        top.add(load);
        top.add(instructions);
        frame.add(top, BorderLayout.NORTH);

        // Middle: the table
        table = new TablePanel(model);
        frame.add(table, BorderLayout.CENTER);

        // Right: the log
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(280, 520));
        frame.add(scroll, BorderLayout.EAST);

        // Bottom: action buttons
        JPanel actions = new JPanel();
        foldButton = new JButton("Fold");
        foldButton.addActionListener(e -> act(Action.fold()));
        checkButton = new JButton("Check");
        checkButton.addActionListener(e -> act(Action.check()));
        callButton = new JButton("Call");
        callButton.addActionListener(e -> act(Action.call()));
        raiseButton = new JButton("Min-raise");
        raiseButton.addActionListener(e -> raise(model.getMinRaiseTo()));
        allInButton = new JButton("All-in");
        allInButton.addActionListener(e -> raise(model.maxRaiseTo(model.getHuman())));
        actions.add(foldButton);
        actions.add(checkButton);
        actions.add(callButton);
        actions.add(raiseButton);
        actions.add(allInButton);
        frame.add(actions, BorderLayout.SOUTH);

        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);

        model.startHand();
        refresh();
        showInstructions();
    }

    private void act(Action a) {
        if (model.humanAct(a)) {
            refresh();
        }
    }

    private void raise(int amount) {
        act(Action.raiseTo(model.clampRaise(model.getHuman(), amount)));
    }

    /** Deals the next hand, or starts a new game if this one is over. */
    private void nextHand() {
        if (model.isGameOver()) {
            model = PokerModel.standardGame(System.currentTimeMillis());
            table.setModel(model);
        }
        model.startHand();
        refresh();
    }

    private void save() {
        new File("saves").mkdirs();
        try {
            BufferedWriter out = new BufferedWriter(new FileWriter(SAVE_FILE));
            model.writeTo(out);
            out.close();
            JOptionPane.showMessageDialog(frame, "Game saved to " + SAVE_FILE);
        } catch (IOException e) {
            error("Could not save the game: " + e.getMessage());
        }
    }

    private void load() {
        try {
            BufferedReader in = new BufferedReader(new FileReader(SAVE_FILE));
            PokerModel loaded = PokerModel.readFrom(in);
            in.close();
            model = loaded;
            table.setModel(model);
            refresh();
        } catch (FileNotFoundException e) {
            error("No saved game found at " + SAVE_FILE);
        } catch (SaveFormatException e) {
            error("The save file is broken: " + e.getMessage());
        } catch (IOException e) {
            error("Could not read the save file: " + e.getMessage());
        }
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(frame, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    /** Updates everything on screen from the model. */
    private void refresh() {
        Player human = model.getHuman();
        boolean myTurn = model.isHumanTurn();
        boolean handOver = model.getStage() == Stage.HAND_OVER;

        // Grey out anything that isn't allowed right now.
        foldButton.setEnabled(myTurn);
        checkButton.setEnabled(myTurn && model.isLegal(Action.check()));
        callButton.setEnabled(myTurn && model.isLegal(Action.call()));
        raiseButton.setEnabled(myTurn && model.canRaise(human));
        allInButton.setEnabled(myTurn && model.canRaise(human));
        nextHandButton.setEnabled(handOver);
        nextHandButton.setText(model.isGameOver() ? "New Game" : "Next Hand");

        String text = "Hand " + model.getHandNumber() + " | Pot " + model.getPot() + " | ";
        if (model.isGameOver()) {
            text += human.getStack() == 0 ? "GAME OVER - you lost" : "GAME OVER - you won!";
        } else if (handOver) {
            text += "Hand over";
        } else if (myTurn) {
            text += model.getStage() + " | Your turn, " + model.amountToCall(human) + " to call";
        } else {
            text += model.getStage();
        }
        status.setText(text);

        String logText = "";
        for (String line : model.getLog()) {
            logText += line + "\n";
        }
        logArea.setText(logText);
        table.repaint();
    }

    private void showInstructions() {
        String text = "TEXAS HOLD'EM - you vs. three bots\n\n"
                + "Everyone starts with 1000 chips. Blinds are 10/20.\n"
                + "Win every chip to win. Run out and you lose.\n\n"
                + "You get 2 cards. 5 shared cards come out in stages (3, then 1, then 1),\n"
                + "with betting before each stage and after the last. Best 5-card hand\n"
                + "wins, unless everyone else folds first.\n\n"
                + "Hands, best first: straight flush, four of a kind, full house, flush,\n"
                + "straight, three of a kind, two pair, pair, high card.\n\n"
                + "Buttons:\n"
                + "  Fold - give up the hand\n"
                + "  Check - pass when there's no bet\n"
                + "  Call - match the bet\n"
                + "  Min-raise - raise the smallest amount allowed\n"
                + "  All-in - bet all your chips\n"
                + "  Next Hand - deal the next hand\n"
                + "  Save / Load - save or load the game, even mid-hand\n\n"
                + "Tight Tina and Tight Ted only play good hands. Aggro Al raises a lot\n"
                + "and bluffs. The log on the right shows every move.";
        JOptionPane.showMessageDialog(frame, text, "Instructions",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
