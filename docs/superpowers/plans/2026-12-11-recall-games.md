# Recall games and teaching effects Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Drill highlight, Film Strip, Signal Board and Kid 1 pictures, so learners see and handle each lesson's plays instead of re-reading words.

**Architecture:** Game rules are pure functions in `:shared:core` (`engine/`), seeded from the injected `Rng`; boards are JSON content signed like steps; screens are Compose Multiplatform in `:shared:ui`, reusing `FieldDiagram(motion = { t })` for frames and films. Four PRs: A, B (stacked on A) and C (stacked on B) are the games; D (Kid 1 pictures) is off `main` and merges only after the owner signs its steps.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, kotlinx.serialization, kotlin.test, `runComposeUiTest`, `ImageComposeScene` render tests, Python 3 (`tools/review.py`).

**Spec:** `docs/superpowers/specs/2026-12-11-recall-games-design.md`

## Global Constraints

- `:shared:core` commonMain: no `android.*`/`java.*`/`javax.*`, no `kotlin.random`, clocks or `Math.random`; shuffle only through `Rng`. `checkDeterminism` enforces it.
- Recall-game seeds follow `gateSeed`: `(id.hashCode().toLong() * SEED_MIX + today()) * SEED_MIX + attempts` with a session attempt counter per game.
- Lesson text, board text and labels only in JSON. All copy in `composeResources/values/strings.xml`, Kid and adult variants (`_kid` / `_adult`) where the voice differs (DESIGN 11).
- Never the names, art or wording of the commercial games the mechanics resemble, anywhere (code, docs, commits, strings). Our names: Film Strip, Signal Board, Drill highlight, Recall games.
- Every game is one player.
- Recall games never gate, never add XP, never touch streak, mastery, review queue or the save format.
- Reduced motion (`Gridiron.reducedMotion`): no slide, flip or film; cross-fade or instant end state. Colour never the only carrier: right = check icon + word, miss/trap = dash icon + word, amber never red.
- Touch targets from `Gridiron.skin.touchTarget`; no required drag; every control has a TalkBack label.
- Tests before proposing: `./gradlew :shared:core:jvmTest :shared:ui:jvmTest` (and `:androidApp-learner:compileDebugKotlin` before each PR). Never weaken a failing test.
- SPEC/DESIGN/CURRICULUM and an ADR in `docs/DECISIONS.md` change in the same PR as the behaviour.
- Commits as `itstrue54 <itstrue54@users.noreply.github.com>`, prefixes `feat: fix: test: docs: content: refactor: chore:`, ending `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Never merge a PR.
- New PNGs in `shared/ui/build/screen-renders/` are viewed before each PR opens.

## Review Focus

1. **200% text on the done screen with a field and idea chips:** the screen scrolls, nothing clips. Pinned by render `f2-7-done-highlight-kid` (Task A3).
2. **Reduced motion in Film Strip:** the order still reads (numbered frames, "moved here" outline) with no slide or film. Pinned by render `72-film-strip-reduced-kid` and a UI test (Task B3).
3. **TalkBack-only play:** both games are fully playable through labelled buttons, no drag. Pinned by `FilmStripUiTest.playableByLabelsAlone` and `SignalBoardUiTest.playableByLabelsAlone` (Tasks B3, C5).
4. **Leaving mid-game:** Back leaves at once with no Leave dialog and nothing is recorded. Pinned by `LearnerAppStateTest.recallGamesLeaveWithoutDialogAndRecordNothing` (Task B2).
5. **A level with nothing to recall:** no passed drill with a qualifying play, no order step and no unlocked board means no Recall row and no crash. Pinned by `LearnerAppStateTest.noRecallRowWithoutMaterial` (Task B2) and `boardsNeedTheirDrillsPassed` (Task C5).

---

## Part A: Drill highlight (PR 1, branch `recall-games`, base `main`)

### Task A1: Highlight pick and the `highlight` lesson field

**Files:**
- Modify: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/model/Curriculum.kt` (`Lesson`)
- Create: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/engine/Highlight.kt`
- Modify: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/content/ContentValidator.kt`
- Test: `shared/core/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/HighlightTest.kt`

**Interfaces:**
- Produces:
  - `Lesson.highlight: String? = null`
  - `fun Step.picture(): Diagram?`: Learn/MultipleChoice → `diagram`; DiagramTap → `diagram`; ReadDefense → `reveal`; others → null. Task D1 extends it to TrueFalse and Situation.
  - `fun Diagram.moves(): Boolean = routes.isNotEmpty() || ball.size > 1`
  - `data class Highlight(val stepId: String, val diagram: Diagram, val moves: Boolean)`
  - `object Highlights { fun of(lesson: Lesson): Highlight?; fun ideas(content: Content, lesson: Lesson): List<GlossaryEntry> }`. `ideas` returns `content.conceptsOf(lesson)` mapped to glossary entries, at most `MAX_IDEAS = 3`.

- [ ] **Step 1: Write the failing tests** in `HighlightTest`:
  - `explicitHighlightWins`: build a lesson with two moving learn cards and `highlight` = the first one; `Highlights.of(l)!!.stepId == first.id`.
  - `fallsBackToLastMovingLearnCard`: no `highlight`; returns the last learn step whose diagram `moves()`, with `moves == true`.
  - `fallsBackToLastPictureStill`: no moving card, one DiagramTap; returns it, with `moves == false`.
  - `noPictureNoHighlight`: text-only lesson; returns `null`.
  - `ideasAreFirstThreeConcepts`: a lesson whose steps' concepts are `touchdown, touchdown, field-goal, punt, snap` gives terms `[touchdown, field-goal, punt]`.
  - `validatorRejectsBadHighlight`: one lesson whose `highlight` is `"nope"` and one whose highlight is a TrueFalse step. Errors contain `"highlight nope is not a step of"` and `"highlight … has no picture"`.
  - `everyShippedLessonWithAMovingCardHighlightsIt`: over loaded content, `of(l)?.moves == true` for each lesson that has a moving learn card.
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:core:jvmTest --tests '*HighlightTest*'`. Expected: FAIL (unresolved `Highlights`).
- [ ] **Step 3: Implement** the field, `Highlight.kt` and the validator check. The check belongs in the per-lesson loop of `validateUnit`.
- [ ] **Step 4: Run** `./gradlew :shared:core:jvmTest`. Expected: PASS. `ReviewLogTest` must also still pass, because the field is optional and absent from all JSON.
- [ ] **Step 5: Commit:** `feat: pick each drill's highlight play and the ideas it taught`.

### Task A2: `FilmPlayer` extracted, and a term sheet

**Files:**
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/field/FilmPlayer.kt`
- Modify: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/lesson/StepViews.kt` (delete the private `FilmDiagram` and its two constants; `LearnView` calls `FilmPlayer`)
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/components/TermSheet.kt`
- Modify: `shared/ui/src/commonMain/composeResources/values/strings.xml`

**Interfaces:**
- Produces:
  - `@Composable fun FilmPlayer(key: String, diagram: Diagram, modifier: Modifier = Modifier)`. It has the same behaviour as today's `FilmDiagram`. Constants `FILM_TO_REVEAL = 3` and `FILM_LEAD_MS = 500L` move with it, made `internal`.
  - `@Composable fun TermSheet(entry: GlossaryEntry, onClose: () -> Unit)`. It shows the entry's `term`, then `kid` when `Gridiron.skin.voice == Voice.KID` and `full` otherwise, plus a close button. Use the modal pattern the Leave dialog already uses.
  - Strings: `close`, if no existing string covers it.

- [ ] **Step 1: Make the refactor and run the render tests.** Move the code, then run `./gradlew :shared:ui:jvmTest --tests '*ScreenRenderTest*' --tests '*FieldRenderTest*'`. Before the move, copy `shared/ui/build/screen-renders` to the scratchpad. After it, `cmp` every learn-card PNG (`06-*`, `15*`, `61-*` and the film renders) against the copy. Expected: identical bytes.
- [ ] **Step 2: Write `TermSheet`** and a `runComposeUiTest` test `TermSheetUiTest.showsKidLineForKidAndFullForAdult`. It asserts the `touchdown` entry's `kid` text in the Kid skin and its `full` text in the Adult skin.
- [ ] **Step 3: Run** `./gradlew :shared:ui:jvmTest`. Expected: PASS.
- [ ] **Step 4: Commit:** `refactor: film playback and a term sheet usable outside lessons`.

### Task A3: The drill done screen shows the highlight

**Files:**
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/screens/DrillHighlight.kt`
- Modify: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/app/LearnerApp.kt` (`LessonDoneScreen`: make the column `verticalScroll`, top-aligned, and put `DrillHighlight` above the score)
- Modify: `strings.xml`, `ScreenRenderTest.kt`, `docs/SPEC.md` §6.2, `docs/DESIGN.md` §9.7 and §10, `docs/CURRICULUM.md` (the `highlight` field), `docs/DECISIONS.md` (ADR: recall games never gate or score)
- Test: `shared/ui/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/ui/DrillHighlightUiTest.kt`

**Interfaces:**
- Consumes: `Highlights.of`, `Highlights.ideas` (A1); `FilmPlayer`, `TermSheet` (A2).
- Produces:
  - `@Composable fun DrillHighlight(state: LearnerAppState, levelId: String, lessonId: String, modifier: Modifier = Modifier)`
  - `@Composable fun IdeaChips(ideas: List<GlossaryEntry>)`: a row of chips. Each chip has the label `"<term>, open"` and opens a `TermSheet`.
  - Strings: `ideas_from_drill_kid` ("You learned"), `ideas_from_drill_adult` ("Ideas in this drill")

- [ ] **Step 1: Write the failing UI tests:**
  - `showsHighlightAndIdeas`: the done screen of `k1-scoring` (the lesson holding `k1-scoring-01`) shows the text "Touchdown" and a node whose content description starts with the play's spoken description.
  - `textOnlyDrillShowsIdeasOnly`: no field node, but the chips are present.
  - `chipOpensTermSheet`: clicking the chip shows the glossary `kid` text.
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:ui:jvmTest --tests '*DrillHighlightUiTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement.** A moving highlight goes in `FilmPlayer`. A still highlight goes in `FieldDiagram` with `fitToCard = true`. In Prime Time, put a 1dp `gold` rule above the card. In Kid, the chips enter with the skin's spring; under reduced motion they don't animate.
- [ ] **Step 4: Run** `./gradlew :shared:ui:jvmTest`. Expected: PASS.
- [ ] **Step 5: Add the renders:**
  - `62-done-highlight-kid` (passed, light)
  - `63-done-highlight-adult` (dark, not passed)
  - `64-done-ideas-only-adult`
  - `65-term-sheet-kid`
  - `f2-7-done-highlight-kid` at `fontScale = 2f`

  Run the render test, open each PNG, and check: nothing clips, the field doesn't crowd the buttons, the primary button stays reachable by scrolling, and the chips wrap.
- [ ] **Step 6: Update the docs.** Write the SPEC, DESIGN and CURRICULUM text and the ADR "Recall games never gate or score" (why: no save-format change, and recall stays play, not test).
- [ ] **Step 7: Verify and open PR 1.**
  - Run `./gradlew :shared:core:jvmTest :shared:ui:jvmTest :androidApp-learner:compileDebugKotlin`. Expected: BUILD SUCCESSFUL.
  - Commit `feat: the drill done screen replays the drill's key play and names its ideas`.
  - Push `recall-games` and open the PR against `main`. The body says it rebases over #46 if that merges first.

---

## Part B: Film Strip (PR 2, branch `recall-film-strip` off `recall-games`, PR base `recall-games`)

### Task B1: Film Strip rules in core

**Files:**
- Create: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/engine/FilmStrip.kt`
- Test: `shared/core/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/FilmStripTest.kt`

**Interfaces:**
- Produces:
  - `object FilmStripRules { const val KID_FRAMES = 3; const val ADULT_FRAMES = 4; const val MIN_FRAME_MOVE_YARDS = 3f }`. The value 3 yards is the builder's call. It is tuned in B2 against the shipped plays.
  - `data class Placement(val card: Int, val chosenGap: Int, val trueGap: Int) { val right: Boolean get() = chosenGap == trueGap }`
  - `data class FilmStripState(val strip: List<Int>, val deck: List<Int>, val placements: List<Placement>) { val done: Boolean; val rightFirstTime: Int; val toPlace: Int }`. Cards are true-order indices `0 until n`. `strip` is always sorted ascending. `toPlace: Int get() = placements.size + deck.size` (every card dealt after the first).
  - `object FilmStrip { fun start(cards: Int, rng: Rng): FilmStripState; fun place(s: FilmStripState, gap: Int): FilmStripState; fun frameTimes(frames: Int): List<Float> }`. `gap` is in `0..strip.size`. `place` takes `deck.first()`. `trueGap` = the number of strip cards below the card.
  - `sealed interface StripDeck { val stepId: String; data class Play(override val stepId: String, val diagram: Diagram) : StripDeck; data class Words(override val stepId: String, val items: List<String>) : StripDeck }`
  - `object StripDecks { fun candidates(content: Content, level: Level, passed: (String) -> Boolean): List<StripDeck> }`. Play decks come from the moving learn cards (`Diagram.moves()`) in passed lessons. Words decks come from the `Order` steps in passed lessons. Course order.

- [ ] **Step 1: Write the failing tests:**
  - `startPutsOneCardDownAndDealsTheRest`: `start(4, Rng(1))` has `strip.size == 1`, `deck.size == 3`, and `strip + deck` sorted is `[0,1,2,3]`.
  - `sameSeedSameDeal`
  - `rightGapCounts`
  - `wrongGapLandsInTrueSpot`: after a wrong placement, `strip` is still sorted and `placements.last().right == false`.
  - `gapOutOfRangeThrows`
  - `doneWhenDeckEmpty`
  - `frameTimes`: `frameTimes(3) == [0f, .5f, 1f]` and `frameTimes(4) == [0f, 1/3f, 2/3f, 1f]`.
  - `candidatesOnlyFromPassedLessons`: using the real content and kid-1 with only `k1-moving` passed, every candidate's step is in `k1-moving`.
  - `wordsDeckFromOrderStep`: kid-1 with `k1-downs` passed includes `Words("k1-downs-07", [1st…4th down])`.
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:core:jvmTest --tests '*FilmStripTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:core:jvmTest`. Expected: PASS, and `checkDeterminism` is green.
- [ ] **Step 5: Commit:** `feat: Film Strip rules: deal, place, and the true spot`.

### Task B2: Frames that differ, app state, the Recall row

**Files:**
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/field/FilmFrames.kt`
- Modify: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/app/LearnerAppState.kt`
- Modify: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/screens/LevelScreen.kt`
- Test: `shared/ui/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/ui/FilmFramesTest.kt`, `LearnerAppStateTest.kt`

**Interfaces:**
- Consumes: B1.
- Produces:
  - `object FilmFrames { fun movement(d: Diagram, from: Float, to: Float): Float; fun qualifies(d: Diagram, frames: Int): Boolean }`. `movement` is the summed yards moved by all players and the ball between the two moments. It uses `FieldGeometry.along`/`ballAt` with the film kinds and stagger 0, exactly as `FieldDiagram` draws film. `qualifies` = every consecutive pair of `FilmStrip.frameTimes(frames)` moves at least `MIN_FRAME_MOVE_YARDS`.
  - `Screen.FilmStripPlay(val levelId: String, val stepId: String)`. A Words or Play deck is chosen by its `stepId`.
  - `LearnerAppState`:
    - `fun stripDecks(level: Level): List<StripDeck>`: candidates whose Play decks qualify for the profile's frame count (Kid skin 3, else 4).
    - `fun startFilmStrip(level: Level, deck: StripDeck? = null)`: null draws one deck with the seeded `Rng`.
    - `fun filmStripControllerOrNull(levelId: String, stepId: String): FilmStripController?`
    - `fun finishRecall()`: goes back.
    - `fun highlightStrip(levelId: String, lessonId: String): StripDeck?`: the drill's highlight as a Play deck if it qualifies.
  - `class FilmStripController(val deck: StripDeck, rng: Rng)` in `ui/app/`. It has `state: FilmStripState` as Compose state, `fun place(gap: Int)`, and `fun again()`, which deals a new order from the same `Rng`.
  - `answeredHere()` returns 0 on `FilmStripPlay`, so Back never asks.
  - `LevelScreen`: a `RecallGamesCard` item after the units, shown only when `stripDecks(level)` is non-empty. In C5 it also lists boards. It has a "Film Strip" button.

- [ ] **Step 1: Write the failing tests:**
  - `FilmFramesTest.stillDiagramNeverQualifies`
  - `FilmFramesTest.aRunningPlayQualifies` (`k1-moving-02`)
  - `FilmFramesTest.reportShippedPlays`: prints how many of the 88 moving cards qualify at 3 and at 4 frames, and asserts at least one per kid level that has a moving card. If fewer than half qualify, lower `MIN_FRAME_MOVE_YARDS` and note it in the commit.
  - `LearnerAppStateTest.recallGamesLeaveWithoutDialogAndRecordNothing`: start a film strip, place one card, `requestBack()` is true and leaves, and the save's attempts and xp are unchanged.
  - `LearnerAppStateTest.noRecallRowWithoutMaterial`: a fresh kid profile on kid-1 gives `stripDecks(kid1).isEmpty()`.
  - `LearnerAppStateTest.sameAttemptSameDeal`: two states on the same day and the first attempt get equal `state.deck`.
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:ui:jvmTest --tests '*FilmFramesTest*' --tests '*LearnerAppStateTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:ui:jvmTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: Film Strip decks, app state and the level's Recall games row`.

### Task B3: Film Strip screen

**Files:**
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/games/FilmStripScreen.kt`
- Modify: `LearnerApp.kt` (route `Screen.FilmStripPlay`; on `LessonDoneScreen`, add a `SecondaryButton` "Put it in order" when `highlightStrip(...) != null`), `strings.xml`, `ScreenRenderTest.kt`, `docs/SPEC.md` §4.3 and §6.3, `docs/DESIGN.md` §9.6.1 and §10
- Test: `shared/ui/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/ui/FilmStripUiTest.kt`

**Interfaces:**
- Consumes: B1, B2.
- Produces:
  - `@Composable fun FilmStripScreen(state: LearnerAppState, levelId: String, stepId: String)`
  - **Layout, top to bottom:** a HUD with "Put it in order" and "card 2 of 4"; the dealt card, large; the strip, a horizontal row of placed cards scrolling sideways, with a gap button before, between and after them; and **Place**. A Play card is a `FieldDiagram(motion = { t }, fitToCard = true, motionKinds = FILM_KINDS, motionStaggerMs = 0)` with no zoom buttons. A Words card is a `Card` with the item text.
  - **After a placement:**
    - The card animates into the chosen gap.
    - If wrong, it slides to the true gap over 220 ms.
    - Then, for Play decks, the two neighbours run as film from the earlier time to the later one in the big viewer, over `revealMillis * FILM_TO_REVEAL * (t2 - t1)`.
    - Reduced motion: the card appears in its true gap with a 2dp `gold` "moved here" outline, every card shows its number "1, 2, 3", and nothing animates.
    - A verdict line uses the icon and word: "Right spot" or "It goes here".
  - **End:** "N of M in the right place first time"; the whole play runs once (Play decks, unless reduced motion); then **Play another** (primary), which calls `again()` for the same level with a new seeded deck, and **Done**.
  - **Labels:**
    - Gap buttons: "Put it first" / "Put it between card 1 and card 2" / "Put it last".
    - Play cards: their moment, "At the snap" / "Early in the play" / "Late in the play" / "End of the play". With 3 frames, the middle one is "Middle of the play".
    - The play's `spoken()` description is announced once when the round starts.
  - Strings: `film_strip`, `put_in_order`, `card_n_of_m`, `place`, `put_first`, `put_between`, `put_last`, `right_spot`, `goes_here`, `moment_snap`, `moment_early`, `moment_middle`, `moment_late`, `moment_end`, `strip_result`, `play_another`, `done`. Use Kid/adult variants only where the voice differs.

- [ ] **Step 1: Write the failing UI tests:**
  - `FilmStripUiTest.playableByLabelsAlone`: on a Words deck with a fixed seed, place every card through the gap-button labels and Place; "of 4 in the right place" shows.
  - `FilmStripUiTest.reducedMotionNumbersTheStrip`: with reduced motion on, after one placement every strip card shows its number.
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:ui:jvmTest --tests '*FilmStripUiTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement the screen** and the done-screen button.
- [ ] **Step 4: Run** `./gradlew :shared:ui:jvmTest`. Expected: PASS.
- [ ] **Step 5: Add the renders:**
  - `66-film-strip-kid` (mid-round, light)
  - `67-film-strip-adult` (dark)
  - `68-film-strip-moved-kid` (after a wrong placement, settled)
  - `69-film-strip-done-adult`
  - `70-film-strip-words-kid`
  - `71-level-recall-row-kid`
  - `72-film-strip-reduced-kid`
  - `f2-8-film-strip-kid`

  Open each one. Check that the frames are visibly different, that 3 Kid cards and 4 Adult cards fit across the strip or it scrolls, and that the gap buttons meet the touch target.
- [ ] **Step 6: Update the docs.** In SPEC 4.3, add a Film Strip row (levels: any with a moving play or order step; not a gate). In DESIGN 9.6.1, add Film Strip; in DESIGN 10, add the slide and between-frame film.
- [ ] **Step 7: Verify and open PR 2.**
  - Run the full test command and `:androidApp-learner:compileDebugKotlin`.
  - Commit `feat: Film Strip, put a play's frames in order`.
  - Push `recall-film-strip` and open the PR with base `recall-games`. Its body says it is stacked on PR 1.

---

## Part C: Signal Board (PR 3, branch `recall-signal-board` off `recall-film-strip`, PR base `recall-film-strip`)

### Task C1: Board model, loading, validation, release filtering

**Files:**
- Create: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/model/Board.kt`
- Modify: `model/Curriculum.kt` (`Level.boardFile: String? = null`), `content/Content.kt` (the `boardsByLevel` constructor param with default `emptyMap()`; the loader reads `boardFile` when set), `content/ContentValidator.kt`, `content/ReleaseContent.kt`
- Test: `shared/core/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/BoardTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class BoardCard(val step: String? = null, val term: String? = null, val label: String? = null)`
  - `@Serializable data class Board(val id: String, val signal: String, val cards: List<BoardCard>, val fits: List<Int>, val trap: Int, val trapWhy: String, val why: String)`
  - `@Serializable data class Boards(val boards: List<Board>)`
  - `Content.boardsOf(level: Level): List<Board>`
  - `object BoardRules { const val KID_CARDS = 9; const val ADULT_CARDS = 16; const val MIN_FITS = 2; const val MAX_FITS = 4 }`
  - **Validator errors** (all prefixed `<board id>:`):
    - "id used twice", checked across steps and boards
    - "card N has both step and term", or "neither"
    - "no such step X"
    - "step X has no picture", via `Step.picture()`
    - "step X is taught after this level"
    - "picture card N needs a label"
    - "no such term X"
    - "needs 9 cards (kid)" / "needs 16 cards (adult)"
    - "boards on shared levels are not designed yet"
    - "fits must be 2-4 distinct cards in range"
    - "trap must be in range and not a fit"
    - "needs why" / "needs trapWhy"
  - `reviewedOnly()` keeps the levels as today and keeps only signed boards (`signedOff(board.id)`).

- [ ] **Step 1: Write the failing tests:**
  - one test per validator error above, on hand-built boards
  - `loaderReadsBoardFile`: a fake `ContentSource` with `boardFile`
  - `missingBoardFileFieldMeansNoBoards`
  - `releaseKeepsOnlySignedBoardsAndNeverDropsALevelForABoard`
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:core:jvmTest --tests '*BoardTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:core:jvmTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: Signal Board content: model, loading, validation, release filter`.

### Task C2: Boards are signed like steps, cards included

**Files:**
- Modify: `tools/review.py` (`steps()` → also yields boards after their level's steps; `fingerprint` of a board = fingerprint of `{"board": <board json>, "cards": [<resolved>...]}`, where a resolved step card is `{"step": id, "hash": <step fingerprint>}` and a term card is `{"term": id, "text": [term, kid, full]}`), `shared/core/.../model/ContentReview.kt` (doc only: `step` holds a step or board id), `ContentValidator.kt` (a sign-off may name a board), `shared/core/src/jvmTest/.../ReviewLogTest.kt`
- Test: `ReviewLogTest`, plus `python3 tools/review.py selftest`

**Interfaces:**
- Consumes: C1.
- Produces: `python3 tools/review.py export --levels kid-1` lists boards (`"kind": "board"`) with their resolved cards shown. `page` renders each one as a 3x3 grid of card names, fits ticked, trap marked, `why` and `trapWhy`. `apply` signs boards.

- [ ] **Step 1: Write the failing Kotlin tests** in `ReviewLogTest`:
  - `boardFingerprintCoversItsCards`: changing a referenced step's JSON, or a referenced glossary `kid` line, changes the board fingerprint.
  - `noSignedBoardHasChanged`
  - `validatorAcceptsBoardSignoffs`

  Extend `selftest` in `review.py` with a fixed board fixture, and assert the same hash in Kotlin (`boardFingerprintMatchesTool`).
- [ ] **Step 2: Run them to verify they fail.** Run `./gradlew :shared:core:jvmTest --tests '*ReviewLogTest*'` and `python3 tools/review.py selftest`. Expected: FAIL.
- [ ] **Step 3: Implement** in both languages.
- [ ] **Step 4: Run** both commands. Expected: PASS, and the same printed hash.
- [ ] **Step 5: Commit:** `feat: boards are signed off like steps, and go stale when a card changes`.

### Task C3: Signal Board rules in core

**Files:**
- Create: `shared/core/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/engine/SignalBoard.kt`
- Test: `shared/core/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/SignalBoardTest.kt`

**Interfaces:**
- Produces:
  - `data class SignalBoardState(val board: Board, val order: List<Int>, val flipped: Set<Int>, val trapHit: Boolean) { val found: Set<Int>; val missed: Set<Int>; val ended: Boolean }`. `order` holds the card indices in grid position order. `found = flipped ∩ fits`. `ended = trapHit || found == fits.toSet()`.
  - `object SignalBoard { fun start(board: Board, rng: Rng): SignalBoardState; fun tap(s: SignalBoardState, card: Int): SignalBoardState; fun boardsFor(content: Content, level: Level, passed: (lessonId: String) -> Boolean): List<Board> }`. `boardsFor` returns the boards whose every picture card's step and every term card's first-teaching lesson in that level is passed. Term cards whose concept was taught in an earlier level count as passed.
  - Tapping an already flipped card, or tapping after `ended`, returns `s` unchanged.

- [ ] **Step 1: Write the failing tests:**
  - `startShufflesWithSeed`
  - `fitFlipsAndCounts`
  - `nonFitFlipsAndContinues`
  - `trapEnds`
  - `allFitsEnds`
  - `tapAfterEndIsNoOp`
  - `boardsNeedTheirDrillsPassed`, on a hand-built level
- [ ] **Step 2: Run them to verify they fail.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:core:jvmTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: Signal Board rules: flip, find, trap`.

### Task C4: Three Kid 1 boards

**Files:**
- Create: `shared/core/src/commonMain/resources/content/kid1/boards.json`
- Modify: `curriculum.json` (kid-1 `"boardFile": "kid1/boards.json"`), `docs/CURRICULUM.md` (the boards section)

**Content rules:** 9 cards and 2-3 fits each. Picture cards come only from Kid 1's picture steps (`k1-field-07`, `k1-scoring-01/04`, `k1-downs-02/03`, `k1-moving-01..04`, `k1-turnovers-02/03`, `k1-positions-03/07..10`). Term cards come from Kid-1-level glossary ids. Use flag-football wording wherever Kid 1's lessons do (ADR-015). Each `trap` is the idea most often mixed up with the signal, and `trapWhy` says why in one Kid sentence. Proposed signals: **Points** (touchdown, field goal, safety; trap: first down), **Lose the ball** (interception, fumble; trap: incomplete pass), **Starts a play** (snap, kickoff, punt?). The last is the builder's call after checking that each fit is football-true. Any doubt goes to the review notes, not into the board.

- [ ] **Step 1: Write the boards.**
- [ ] **Step 2: Run** `./gradlew :shared:core:jvmTest`. Expected: `ContentTest` PASS (the validator is clean). The boards are unsigned, so `ReviewLogTest` is unaffected.
- [ ] **Step 3: Write the review notes.** Run `python3 tools/review.py export --levels kid-1 -o <scratchpad>/boards-queue.json`. Then add a pre-read note per board to the scratchpad notes file, saying what to check: whether each fit truly fits, and whether the trap truly doesn't.
- [ ] **Step 4: Commit:** `content: three Kid 1 Signal Boards for the owner to sign`.

### Task C5: Signal Board screen

**Files:**
- Create: `shared/ui/src/commonMain/kotlin/io/github/itstrue54/gridironacademy/ui/games/SignalBoardScreen.kt`
- Modify: `LearnerAppState.kt` (`Screen.SignalBoardPlay(levelId, boardId)`, `boards(level)`, `startSignalBoard`, `signalBoardControllerOrNull`, `answeredHere` = 0), `LevelScreen.kt` (`RecallGamesCard` lists "Signal Board" when `boards(level)` is non-empty, and shows when either game has material), `LearnerApp.kt` route, `strings.xml`, `ScreenRenderTest.kt`, `docs/SPEC.md` §3.3, §4.3, §6.3 and §13.3, `docs/DESIGN.md` §9.6.1 and §10, `docs/DECISIONS.md` (ADR: an unsigned board hides instead of holding its level back)
- Test: `shared/ui/src/jvmTest/kotlin/io/github/itstrue54/gridironacademy/ui/SignalBoardUiTest.kt`, `LearnerAppStateTest.kt`

**Interfaces:**
- Consumes: C1, C3.
- Produces:
  - `class SignalBoardController(board: Board, rng: Rng)` with `state`, `fun tap(card: Int)` and `fun again()`.
  - **Layout:**
    - A sideline sign at the top: the signal in display type, then "· N". Kid: a rounded gold board. Prime Time: a volt italic capitals strip.
    - The grid: 3x3 for Kid, 4x4 for adult.
    - Face-down cards show a picture card's still end-frame field (`FieldDiagram`, no labels, no zoom) or a term card's term word.
    - When flipped, a card shows its label or term plus a check icon and "Fits", or a dash icon and "Not this one".
    - The trap shows a dash and "Mix-up!" plus `trapWhy`.
  - **End:** the remaining cards flip in reading order 40 ms apart, then `why` shows, then **Play another** (the next unlocked board, or the same board re-dealt) and **Done**.
  - **Motion:** flip at 180 ms per half (Kid spring, Prime Time linear-out). Under reduced motion it is a cross-fade, and the end flips happen all at once.
  - **Labels:** each card is "Card 3, picture: offense at the snap" (from `spoken()`) or "Card 4, field goal", then once flipped ", fits" / ", not this one" / ", mix-up". The signal is announced as a heading.
  - Strings: `signal_board`, `fits`, `not_this_one`, `mix_up`, `signal_count`, `play_another`, `done`, plus Kid/adult variants where the voice differs.

- [ ] **Step 1: Write the failing tests:**
  - `SignalBoardUiTest.playableByLabelsAlone`: with a fixed seed, tap the fits by label until "why" shows.
  - `SignalBoardUiTest.trapEndsGently`: the trap's `trapWhy` shows, and Done exists.
  - `LearnerAppStateTest.unsignedBoardsHiddenWhenReviewedOnly`: on `content.reviewedOnly()`, kid-1's `boards()` is empty. On the full content with kid-1 passed, there are 3.
- [ ] **Step 2: Run them to verify they fail.** Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:ui:jvmTest`. Expected: PASS.
- [ ] **Step 5: Add the renders:**
  - `73-signal-board-kid` (fresh)
  - `74-signal-board-mid-kid` (one fit, one miss)
  - `75-signal-board-trap-kid`
  - `76-signal-board-done-kid`
  - `77-signal-board-adult`, from a test-only 16-card adult board built in the test (no adult content yet)
  - `78-level-recall-row-both-kid`
  - `f2-9-signal-board-kid`

  Open each one. Check that the 9 cards fit at 720 px without scrolling at 100% text, that pictures are readable as thumbnails, and that nothing clips at 200%.
- [ ] **Step 6: Update the docs and ADR.**
- [ ] **Step 7: Verify and open PR 3.**
  - Run the full test command and `:androidApp-learner:compileDebugKotlin`.
  - Commit `feat: Signal Board, find the cards that fit the signal`.
  - Push `recall-signal-board` and open the PR with base `recall-film-strip`.
  - The PR body links the review page for the 3 boards (`tools/review.py page`, published privately) and says the boards stay hidden in release until signed.

---

## Part D: Kid 1 pictures (PR 4, branch `kid1-pictures` off `main`, merges only after sign-off)

### Task D1: Pictures on true/false and situation steps

**Files:**
- Modify: `model/Step.kt` (`TrueFalse.diagram: Diagram? = null`, `Situation.diagram: Diagram? = null`), `engine/Highlight.kt` `Step.picture()` (cover both; if Part A has not merged, define `picture()` here identically and let the later rebase dedupe), `ContentValidator.kt` (run the existing `diagram()` checks on them), `ui/lesson/StepViews.kt` (`TrueFalseView` and `SituationView` show `StepDiagram(step.diagram)` above the statement/prompt; `MultipleChoice` already does)
- Test: `EngineTest` or `ContentTest` (decode both with and without a diagram), `ScreenRenderTest` (`79-tf-picture-kid`, `80-situation-picture-adult`)

- [ ] **Step 1: Write the failing decode tests.**
- [ ] **Step 2: Run them to verify they fail.**
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :shared:core:jvmTest :shared:ui:jvmTest`. Expected: PASS, and `ReviewLogTest` green, because no JSON changed.
- [ ] **Step 5: Commit:** `feat: true/false and situation steps can carry a field picture`.

### Task D2: Kid 1 pictures (content)

**Files:**
- Modify: `shared/core/src/commonMain/resources/content/kid1/*.json`, `review.json` (via `tools/review.py prune` only), `docs/CURRICULUM.md`

**Rules:** For each of Kid 1's 37 text-only graded steps, add a `diagram` only where a picture carries the idea without giving the answer away. Use flag-football pictures where the lesson is about flag (ADR-015). Reuse the formations Kid 1's learn cards already use. List the skipped steps and why in the PR body.

- [ ] **Step 1: Add the pictures.** Render each changed step: add a temporary loop in `ScreenRenderTest` writing `k1pic-<id>.png`, keeping it out of the commit, or use `FieldRenderTest`'s helper. View every PNG; check that the picture doesn't reveal the answer and that the players are flag-correct.
- [ ] **Step 2: Prune and test.** Run `python3 tools/review.py prune`, then `./gradlew :shared:core:jvmTest :shared:ui:jvmTest`. Expected: PASS. `ReleaseContentTest` may show kid-1..3 dropped from the release course; that is expected, and is the reason for the merge rule.
- [ ] **Step 3: Build the review page.** Run `python3 tools/review.py export --levels kid-1 -o <scratchpad>/k1-pictures-queue.json` and `python3 tools/review.py page <scratchpad>/k1-pictures-queue.json -o <scratchpad>/k1-pictures.html --title "Kid 1 pictures"`. Publish the page privately and put its link in the PR body.
- [ ] **Step 4: Commit and open PR 4.**
  - Commit `content: field pictures on Kid 1's text-only questions`.
  - Push `kid1-pictures` and open the PR against `main`. The title starts `content:`; the body's first line is "Do not merge until the owner has signed these N steps; until then release builds lose the Kid track."
