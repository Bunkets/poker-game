<div align="center">

# ♠️ ♥️ Texas Hold'em ♦️ ♣️

**No-limit poker against three bots with very different personalities.**

![Java 17](https://img.shields.io/badge/Java-17-e76f00?style=for-the-badge&logo=openjdk&logoColor=white)
![Swing](https://img.shields.io/badge/GUI-Swing-1e6e3c?style=for-the-badge)
![Maven](https://img.shields.io/badge/Build-Maven-c71a36?style=for-the-badge&logo=apachemaven&logoColor=white)
![JUnit 5](https://img.shields.io/badge/Tests-JUnit%205-25a162?style=for-the-badge&logo=junit5&logoColor=white)

<img src="docs/table.png" alt="The poker table on the turn: four board cards, a pot of 400, and the player to act" width="760">

</div>

---

## 🃏 The game

Everyone sits down with **1,000 chips**. Blinds are **10/20**. Win every chip and you win the game; run out and you're done.

- **Full no-limit betting**, with minimum raises, all-ins, side pots and split pots
- **Save and load mid-hand**: the deck order, cards and bets all come back exactly as you left them
- **Live hand log** showing every move at the table
- **Hidden bot cards** until showdown

## 🤖 Meet the table

| Seat | Style | How they play |
|:--|:--|:--|
| **Tight Tina** | 🧊 Careful | Waits for pairs, high cards or a suited ace. Bets when she has a real hand. |
| **Aggro Al** | 🔥 Aggressive | Raises often, bets the whole pot, and bluffs about 30% of the time when checked to. |
| **Tight Ted** | 🧊 Careful | Same strategy as Tina. If he's raising, take the hint. |

## 🚀 Quick start

You need **JDK 17+** and **Maven**.

```bash
git clone https://github.com/Bunkets/poker-game.git
cd poker-game
mvn compile exec:java
```

<details>
<summary><b>No Maven? Plain Java works too</b></summary>

<br>

On macOS or Linux:

```bash
javac -d out $(find src/main -name "*.java")
java -cp out org.cis1200.Game
```

</details>

## 🎮 Controls

| Button | What it does |
|:--|:--|
| **Fold** | Give up the hand |
| **Check** | Pass when there's no bet to match |
| **Call** | Match the current bet |
| **Min-raise** | Raise by the smallest legal amount |
| **All-in** | Push every chip you have |
| **Next Hand** | Deal again, or start a new game once this one is over |
| **Save / Load** | Store or restore the game in `saves/holdem_save.txt` |

Moves that aren't legal right now are greyed out.

<details>
<summary><b>🏆 Hand rankings, best to worst</b></summary>

<br>

| | Hand | Example |
|:-:|:--|:--|
| 1 | Straight flush | `9♠ 8♠ 7♠ 6♠ 5♠` |
| 2 | Four of a kind | `Q♠ Q♥ Q♦ Q♣ 4♠` |
| 3 | Full house | `K♠ K♥ K♦ 7♣ 7♠` |
| 4 | Flush | `A♥ J♥ 8♥ 5♥ 2♥` |
| 5 | Straight | `10♠ 9♦ 8♣ 7♥ 6♠` |
| 6 | Three of a kind | `8♠ 8♥ 8♦ K♣ 3♠` |
| 7 | Two pair | `J♠ J♦ 4♣ 4♥ A♠` |
| 8 | Pair | `A♠ A♦ 9♣ 6♥ 2♠` |
| 9 | High card | `A♠ Q♦ 9♣ 6♥ 3♠` |

</details>

## 🧩 How it works

The rules live in a model with no GUI code, so every part of the game can be tested without opening a window.

```mermaid
flowchart LR
    UI["RunPoker<br/>window and buttons"] -->|your move| M["PokerModel<br/>rules and state"]
    UI --> T["TablePanel<br/>draws the table"]
    T -->|reads| M
    M -->|"decide()"| P["Player"]
    P --- H["HumanPlayer"]
    P --- B["TightBot"]
    P --- A["AggressiveBot"]
    M --> E["HandEvaluator<br/>best 5 of 7"]
    M --> D["Deck"]
```

- **One loop, many players.** `PokerModel` calls `decide()` on whoever is next. Bots answer immediately; the human returns `null` until a button is clicked, which pauses the loop.
- **Side pots from a single map.** Each player's total contribution is tracked per hand, and the pots are sliced from those totals at showdown.
- **Hand evaluation.** With seven cards, the evaluator scores all 21 five-card combinations and keeps the best.
- **Safe loading.** Save files are checked for 52 unique cards, a constant 4,000 chips and a hand that could really happen. Bad files show an error instead of crashing.

## 🧪 Tests

```bash
mvn test
```

The suite covers hand rankings and tie-breakers, betting rules, side and split pots, save/load round trips, and a run of up to 50 hands checking that no chips appear or vanish.

---

<div align="center">
<sub>Built for CIS 1200 at the University of Pennsylvania.</sub>
</div>
