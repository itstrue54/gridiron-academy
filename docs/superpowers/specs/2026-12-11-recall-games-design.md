# Recall games and teaching effects: design

Status: draft for the owner's approval (2026-12-11). Branch `recall-games`, off `main` at 319fc60.

## 1. Why

The owner: "kids and adults forget when they just see words over and over." What people
remember is a picture they saw move or a thing they did with their hands. The course today
is mostly reading:

| | Count |
|---|---|
| Lessons with no picture at all | 38 of 109 |
| Graded steps with no picture | 361 of 478 (Kid 1: 37 of 42) |
| Teaching cards with a moving play (signed) | 88, in 47 of 109 lessons |
| Concepts with two or more signed pictures | 62 |
| Signed `order` steps | 5 |

A drill ends on stars, a percent and XP: nothing on the last screen shows what was learned.
The four games exist only as each level's Big Game.

Success: after a drill, and when coming back to a level, a learner *sees and handles* the
plays and ideas again instead of re-reading them; the owner judges on the phone that the
games feel like play, not homework, in both looks.

## 2. Goals, non-goals, anti-goals

**Goals**
1. **Drill highlight:** the drill's done screen replays the drill's key moving play with the
   ideas it taught.
2. **Film Strip:** a put-it-in-order game. Freeze-frames from a signed moving play, or the
   items of a signed `order` step, are placed one at a time on a growing strip; each placed
   card then slides to its true spot.
3. **Signal Board:** a one-clue-links-several game. A grid of signed pictures and terms; a
   sideline signal and a count; tap the cards that fit; one card is a trap.
4. **Pictures on text-only questions,** one level at a time, starting with Kid 1.
5. Both looks (Kid, Prime Time) from the same components (DESIGN principle 4).
6. **Every game is one player** (owner, 2026-12-11). The app gives the signal and deals
   the cards; nobody else is needed to play.

**Non-goals (this round)**
- No change to how a drill, Checkpoint, Big Game or level is passed. Recall games never gate.
- No XP, streak, mastery or review-queue effect from recall games, so no save-format change
  (AGENTS scope rule). A later change can add that with its own migration.
- Not in Daily practice yet; Level 0 / Picture Play still has no content and stays out.
- No teams, opponents, pass-the-phone turns, or a learner giving clues to another player.
- No other board-game ports. The two mechanics are the owner's pick.

**Anti-goals (a failure even if it works)**
- **Any name, art or wording from the commercial games these mechanics resemble** in the
  app, docs, code identifiers, commit messages or store text. The repo and app are public.
  Our names: *Film Strip*, *Signal Board*, *Drill highlight*.
- **A board that teaches something false.** A card that fits the signal but is marked as
  not fitting (or the reverse) is worse than no game (AGENTS rule 7).
- **Decoration.** DESIGN 10: motion teaches or confirms. Every effect here shows the
  football (a play moving, a card's true place, a card's concept), never sparkle for its own sake.
- **Punishment.** No red, no lives, no buzzer (DESIGN 1.3). The trap card ends a board
  gently and explains the mix-up.

## 3. Constraints that bind

- `:shared:core` stays pure common Kotlin; all shuffling from the injected `Rng`, seeded the
  way gates are seeded today (`gateSeed`: an id, the epoch day passed in, and the session's
  attempt counter); no clocks in core.
- Lesson text only in JSON. New boards and new pictures are content and need the owner's
  sign-off in `tools/review.py` (SPEC 13.3).
- Reduced motion respected everywhere; no sound is ever the only cue (DESIGN 12).
- Kid track follows NFL FLAG where it differs (ADR-015): Kid boards and Kid pictures use
  flag rules and 5v5/7v7 pictures where the Kid lessons do.
- Every new screen has `ScreenRenderTest` renders in both looks, and big-text (200%) where
  the layout can wrap; the PNGs are viewed before a PR opens.
- Open PRs that touch the same files: #46 (`LearnerApp.kt` done screens, `strings.xml`),
  #45 (`StepViews.kt`), #50 (`FieldDiagram.kt`, field drawing), #42 (`SPEC.md`). Each
  recall PR rebases on whatever has merged when it opens; none of them waits.

## 4. Approaches considered

| | What | Trade-off | Picked? |
|---|---|---|---|
| A | Games and effects only from already-signed material | No review work; text-only lessons stay text-only | Part of it: Drill highlight, Film Strip |
| B | A + new pictures on text-only questions, level by level | Fixes the root cause; 30-60 steps per level to sign | Yes, Kid 1 first |
| C | The spec's planned step types (`draw_route`, `spot_foul`, `align`) | Most memorable; most build and most review | Not this round |
| Signal Board, auto-built from concept tags | 0 review | A card can truly fit a signal it isn't tagged with (a Tampa 2 picture is also a two-deep shell): teaches falsehoods | **No** |
| Signal Board, authored boards signed like steps | Accurate; about 2-3 boards per level to sign | | **Yes** |

The owner picked all four pieces ("All four", 2026-12-11).

## 5. Design

### 5.1 Drill highlight (effect)

On the drill done screen (`LessonDoneScreen`), above the score, a field card replays the
drill's **highlight play** once, half a second after the screen appears, then holds on the
last frame with a **Replay** chip (the same film playback as teaching cards, DESIGN 7.8).
Under it, the **ideas from this drill**: one chip per distinct `concept` of the drill's
steps, in order of first appearance, at most three, showing the glossary `term`. Tapping a
chip opens a small **term sheet** (new: the glossary has no single-entry screen today) with
the term and its Kid or full line.

- **Which play:** the lesson's optional `highlight` field (a step id) when set; else the
  last `learn` step whose diagram moves (routes, or two or more ball spots); else the last
  step with any diagram (shown still); else no field, chips only. `highlight` is a lesson
  field, not a step field, so it isn't fingerprinted and needs no sign-off; the validator
  checks it names a step in that lesson with a diagram.
- Kid: helmets, springy entrance of the chips. Prime Time: a thin gold rule above the card.
- Reduced motion: the play's still end picture, no replay chip (as teaching cards).
- Screen reader: the diagram's existing description and "The ball goes from QB to RB.",
  then "Ideas from this drill: …".
- Shown on pass and on a not-yet (it is a recap, not a reward).

### 5.2 Film Strip (game)

**Deck.** A Film Strip round is one deck of 3-5 cards with a true order:
- **Play deck:** from one signed moving `learn` diagram, the field at motion 0 (the snap),
  evenly spaced moments, and 1 (the end). Kid 3 frames, Prime Time 4. A play qualifies only
  if consecutive frames differ visibly: the summed player movement between them is at least
  `FilmStripRules.MIN_FRAME_MOVE_YARDS` (core, unit-tested), so no two cards look the same.
- **Order deck:** the items of a signed `order` step (5 exist), shown as word cards.

**Play.** The first card (by the `Rng`) sits on the strip. The rest are dealt one at a time.
The learner taps a gap on the strip (or drags the card to it) and taps **Place**. The card
drops in; if it was the wrong gap it then slides to its true gap, and in a play deck the
two neighbouring frames run as film between them so the learner sees *why*. A card's
order is final once placed; the strip grows until every card is down.

**End.** "3 of 4 in the right place first time", then the whole play runs once in full
(play deck) and **Play another** / **Done**. No score is stored.

**Where.**
- The drill done screen shows **Put it in order** under the highlight when the highlight
  play qualifies (plays that drill's own play).
- The level screen gets a **Recall games** row once a drill is passed: Film Strip draws a
  play deck from a passed drill of that level, or an order deck if the level has one.

**Core.** `FilmStrip.deal(cards, rng)` (dealt order, first card) and `FilmStrip.place(strip,
card, gap)` -> new strip + whether it was right. Pure, deterministic, unit-tested. Frame
times are evenly spaced (`FilmStripRules`). *Builder's call:* the "frames differ visibly"
check stays in `:shared:ui` next to `FieldGeometry.along/ballAt`, where the play maths
already lives (unit-tested in `ui` jvmTest), instead of moving that maths into core and
colliding with open PR #50. UI renders each frame with `FieldDiagram(motion = { t })` at
thumbnail size.

**Effects.** The slide to the true gap (220 ms standard easing), the film between frames
(the film timing, scaled to the gap's share of the play). Reduced motion: the card appears
in its true place with a "moved here" outline and the two neighbouring frames get the
numbered labels "1, 2, 3" so the order still reads; no film.

**Accessibility.** The play's existing description is read once when the round starts;
each frame card is then announced by its moment ("At the snap", "Early in the play", "Late
in the play", "End of the play") and "card 2 of 4" (the describer only knows the start
picture, so no per-frame description); gaps are buttons "Put it before frame
1 / between 1 and 2 / after 2". No drag is required.

### 5.3 Signal Board (game)

**Board (content).** New file per level, `content/<level>/boards.json`:

```json
{ "boards": [
  { "id": "k1-board-01",
    "signal": "Points",
    "cards": [
      { "step": "k1-scoring-01", "label": "Touchdown" },
      { "term": "field-goal" },
      { "step": "k1-scoring-04", "label": "Safety" },
      { "term": "first-down" },
      { "step": "k1-moving-03", "label": "Incomplete pass" }, ...
    ],
    "fits": [0, 1, 2],
    "trap": 3,
    "trapWhy": "A first down keeps the drive going, but it puts no points on the board.",
    "why": "A touchdown, a field goal and a safety all put points on the board." } ] }
```
(Illustrative; the real boards are written in the build and signed by the owner.)

- A card is a signed step's picture (`step`, drawn still at its end frame if it moves, with
  an authored `label` that its flip shows, because a step's `concept` is often broader than
  the picture) or a glossary term (`term`, shown as a word card with the Kid or full line).
- Kid boards are 3x3 (9 cards, 2-3 fit); Prime Time 4x4 (16, 3-4 fit). A board names its
  track by its level.
- Validator: ids unique and never reused (like steps), every `step` exists and has a
  diagram and is in this level or an earlier one, every `term` is in the glossary, `fits`
  and `trap` in range and disjoint, 2-4 fits, a `why` and a `trapWhy`.
- **Sign-off:** a board is fingerprinted and signed like a step, but its fingerprint covers
  the **resolved cards** too (each picture card's step fingerprint, each term card's
  glossary text), so editing a picture or a glossary line a board uses makes the board
  stale and re-queues it. Sign-offs gain an item id beside `step` (a board id) in
  `review.json`; the content loader treats a missing `boards.json` as no boards (level ids
  like `kid-1` map to folders like `kid1` as unit files already do). `review.py`
  lists boards after the level's steps, and `ReviewLogTest` covers them. **An unsigned
  board is hidden in release builds; it does not hold its level back,** because boards
  never gate (a deliberate difference from steps, recorded as an ADR).
- Shared levels (4-8) are out of the pilot; their board size is settled when they get boards.
- First boards: **Kid 1, three boards** (the pilot). More levels follow after the owner
  plays the pilot.

**Play.** The signal and count sit on a sideline sign at the top ("SCORE · 3"). The learner
taps cards; each tapped card flips to show its term. A card that fits locks green-check
(icon and word, never colour alone). A card that doesn't fit flips amber with its term and
the board continues. Tapping the trap ends the board: the trap flips with a dash icon and
`trapWhy`, then every card flips to show its term, the fits get their checks, and `why`
shows. Finding all fits ends it the same way, without the trap line.

**Where.** The level screen's **Recall games** row: Signal Board appears when the level has
a signed board whose cards all come from drills the learner has passed.

**Core.** `SignalBoard.layout(board, rng)` (card positions), `SignalBoard.tap(state, card)`
-> new state (found, misses, ended, trapHit). Pure, deterministic, unit-tested.

**Effects.** The card flip (180 ms per half, Kid springy, Prime Time linear-out); at the end
the cards flip in reading order, 40 ms apart, so the eye sweeps the board and sees which
ideas belonged together. Reduced motion: cross-fade to the face, all at once.

### 5.4 Pictures on text-only questions (content)

Kid 1 first: its 37 text-only graded steps get a field picture where a picture can carry
the idea (expected 25-35; some, like "How many points is a touchdown?", gain a picture of
the scoring play rather than a picture *of the answer*). The picture never gives the
answer away. Needs:
- `TrueFalse` and `Situation` gain an optional `diagram` (as `MultipleChoice` has); the
  step views show it above the statement; existing JSON is unchanged, so no fingerprint
  moves except on steps that get a picture.
- Every changed step loses its sign-off (that is how `review.py prune` works) and is
  queued. Release builds drop a level with any unsigned step *and every level that needs
  it*, so an unsigned Kid 1 would take Kid 2 and Kid 3 with it. So this ships as its own PR
  that **merges only after the owner has signed the batch** from the branch
  (`tools/review.py page`); a release never loses the Kid track.
- Kid pictures follow flag football (ADR-015).
- *Builder's call:* the new pictures show wherever the step views render (drills,
  Checkpoint, Daily practice, glossary quiz). The Speed round stays text-only, as it is today
  for multiple choice with pictures: it is a quick-fire game.

## 6. Order of work, one PR each

1. **Drill highlight** (UI + `highlight` lesson field + validator). 0 steps to sign.
2. **Film Strip** (core + UI + level-screen Recall row). 0 steps to sign.
3. **Signal Board** (board model, validator, `review.py`, release filtering, core, UI, three
   Kid 1 boards). 3 boards to sign.
4. **Kid 1 pictures** (model fields + content). About 25-35 steps to sign.

SPEC (4.3 games table, 6.2/6.3, 13.3) and DESIGN (9.6.1, 9.3 done screen, 10) change in the
same PR as the behaviour; ADRs for "recall games never gate or score" and "unsigned boards
hide instead of holding the level back".

## 7. Left to the builder

Exact copy strings (Kid and Prime Time voices, DESIGN 11), card sizes within the touch-target
rules, the evenly spaced frame times, the frame-difference threshold value, and which
Kid 1 drills the three pilot boards draw on.
