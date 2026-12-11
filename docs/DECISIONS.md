# Decisions

Short records of choices that are not obvious from the code. Newest last. SPEC 11.6
lists the ones still to be written.

## ADR-003: Kotlin Multiplatform core, with iOS targets declared early (2026-10-14)

**Context.** The apps ship on Android first but must reach iOS and a web coach
dashboard without a rewrite (SPEC 1.3, 11.3). The engine was a pure Kotlin/JVM module.

**Decision.** `:engine` became `:shared:core`, a KMP module with `jvm`, `android` and
`iosArm64`/`iosSimulatorArm64` targets. Everything except content reading lives in
`commonMain`.

**Why declare iOS now.** With only JVM-family targets (jvm + android), Kotlin does not
compile `commonMain` on its own, so `java.util.UUID` or `Math.round` in common code
compiles happily and breaks only when iOS is added months later. Declaring the iOS
targets turns on `compileCommonMainKotlinMetadata`, which rejects them today. The iOS
targets cannot link on Linux; `kotlin.native.ignoreDisabledTargets` keeps the build
quiet, and no Kotlin/Native toolchain is downloaded for the metadata compile.

**Consequences.** `jvmTest` and `check` both depend on the common compile and on
`checkDeterminism`, so the usual commands enforce both house rules.
Compose stays out of `core`. Content JSON is packaged once as Java resources and read
on jvm and Android by `ClasspathContentSource` in a shared `jvmShared` source set;
iOS needs its own reader at M5.

## ADR-007: Field diagrams stay to scale; crowding is solved with zoom (2026-10-14)

**Context.** A full-width formation on a 360dp phone is about 6dp per yard, so linemen
1.6 yards apart are about 10dp apart and a defensive lineman a yard off the ball
touches the man across from him. Marks already shrink to 18dp, which is not enough.

**Options.** (a) Keep one uniform scale and add pinch zoom. (b) Stretch the area
around the ball (a piecewise "box lens") so the line reads at 1x, at the cost of
true distances and angles near the ball.

**Decision.** (a), chosen by the product owner. Football is taught spatially
(DESIGN 1.1): depth, splits, leverage and alignment are the lesson, and a
lens would quietly misteach them. Zoom is pinch plus +/− buttons (DESIGN 7.10).

**Consequences.** Crowded diagrams look busy until zoomed; the buttons appear only
then. Grading of tap, `align` and `draw_route` steps uses the zoomed transform, so
answers are the same in yards at any zoom.

## ADR-008: Prime Time look for teens and adults (2026-10-15)

**Context.** The Adult skin ("Film Room") was a quieter version of the kid look. The
product owner asked for a redesign that makes the app enticing to teenagers and adults.

**Options.** Three directions were mocked up with Nano Banana (`docs/design/concepts/`):
A Prime Time (night-game broadcast), B Chalk Talk (coach's chalkboard), C Season Mode
(sports video game menu).

**Decision.** A mix of A and C, chosen by the product owner: Prime Time's always-dark
broadcast look with Season Mode's shield rank badges and XP bars (DESIGN 2.2). The
kid look is unchanged.

**Consequences.** Adults lose the light theme: Prime Time is a night game by design. A
"Daylight for adults" setting can return with profile settings if people ask. The
field diagrams keep their turf, so content and the renderer are untouched; contrast is
re-measured and tested for the new palette.

## ADR-009: Build the Coach app against a repository seam and a demo account (2026-10-16)

**Context.** M3's Coach app needs a backend (SPEC 8.2: Supabase or Firebase, still
open), accounts and verifiable parental consent (SPEC 5.4: vendor is a legal decision).
None of those are decided, but the dashboards, the planner and the assign flow are.

**Decision.** The coach screens read a `CoachRepository` (in a new `:shared:data`
module) that exposes one `CoachSnapshot` of synced events, and compute every number
with the shared engine (`CoachDashboard`). Until the backend exists the app runs on
`DemoCoachRepository`: a deterministic, fictional parent-who-coaches with a
high-school team, generated from a seed and the date. The app says it is a demo on
Players and More, and has no INTERNET permission.

**Consequences.** The backend choice only adds a second repository; screens and engine
don't change. Mastery in the coach app needs per-question attempt events, which the
learner app doesn't record yet: that is the next learner change, with a save
migration (SPEC 9). Prerequisite warm-ups wait for the concept graph.

## ADR-004: Supabase for the backend (2026-10-16)

**Context.** The Coach app needs accounts, linking, an event log readable by parents and
coaches, and team aggregates (SPEC 8). SPEC 8.2 recommended Supabase over Firebase.

**Decision.** Supabase, chosen by the product owner. Postgres row-level security carries
every access rule (SPEC 5.4, 8.5) in `backend/supabase/migrations/`, so a bug in an app
can't widen access. The rules are tested on PGlite, real Postgres in Node, against a
small stand-in for Supabase's `auth` schema (`backend/test/`, `npm test`), because the
local Supabase stack needs Docker.

**Consequences.** Team reports can be SQL views. The app clients use supabase-kt (KMP)
behind `CoachRepository`. Learner devices without an account (children) authenticate
with a token scoped to one learner (`learner_id` claim) minted at linking by an edge
function. Team membership has a status the coach can't set: the parent (or a teen) approves
through `set_membership`, which refuses a child without consent on file. The consent
method itself (VPC vendor) is still a legal decision.

## ADR-010: A prerequisite below the learner's level counts as known (2026-10-19)

**Context.** Assignment warm-ups (SPEC 7.4) add lessons for prerequisites a learner hasn't
mastered. "Mastered" is strict (several right first tries on two days), and the answer
log only began with save schema 2, so a Level 6 quarterback, or anyone whose progress
predates the log, showed as missing Level 1 to 3 basics and got warm-ups for them.

**Decision.** A prerequisite is known if it's mastered, or if it's first taught at a level
below the learner's current level. Warm-ups cover only basics at or above where the
learner is, capped at four lessons, with the rest counted in the preview.

**Consequences.** Experienced players get no busywork; a beginner assigned an advanced
pack still gets the nearest basics first, and the coach sees how many more exist and the
"more than two levels above" warning. If passing a level ever stops implying its basics
(test-outs are already gated by an 80% Checkpoint), this rule would need revisiting.

## ADR-011: The Playbook map lays out by depth, one tab per side (2026-10-20)

**Context.** DESIGN 9.14 asks for the concept graph as a vertical skill tree. The graph
has 152 concepts and 220 links, and some depths hold 17 concepts; a general graph layout
on a phone is a tangle.

**Decision.** Each glossary term carries a `side` (content). A tab draws only its side:
a concept's row is one below its deepest same-side prerequisite, a row holds at most four
nodes (wider depths wrap), and order within a depth follows the prerequisites' positions.
Cross-side prerequisites are named in the concept's sheet instead of drawn. Lines are
faint until a node is tapped. The validator forbids a prerequisite that another direct
prerequisite already implies, so no line is drawn twice.

**Consequences.** The layout is pure, deterministic and tested in core; it needs no graph
library. Long hub edges (Offense to everything) still cross rows, which is why lines stay
faint and List mode exists. A side changes only in glossary.json.

## ADR-012: The Supabase client lives in its own module, outside the learner app (2026-10-22)

**Context.** The learner app promises that an unlinked child's data never leaves the device
and declares no INTERNET permission (SPEC 5.4). The pre-launch review found the release APK
asking for INTERNET anyway: `:shared:data` carried supabase-kt and the OkHttp engine for the
Coach app, `:shared:ui` exposes `:shared:data`, and the libraries' manifests merged the
permission and three start-up initializers into the learner app, with about 4 MB of unused
code. Nothing called the network, but a kids' app is judged on what it can do.

**Decision.** `SupabaseCoachRepository` and the backend dependencies move to
`:shared:data-supabase`, which only `androidApp-coach` depends on. `:shared:data` keeps the
interfaces, the demo repository, the pure snapshot assembler and save migrations. The
learner build fails if its merged manifest declares INTERNET (`check<Variant>NoInternet`),
and CI builds release so the check runs on every change.

**Consequences.** The learner APK has no network stack (12.3 MB to 9.2 MB before R8) and its
Data safety answer is "no data collected". When sync ships, the learner app will add a
network module and the permission deliberately, removing the check in the same change.


## ADR-013: The learner release is shrunk by R8, and packs only what it reads (2026-10-22)

**Context.** The learner release shipped with R8 off: 9.2 MB, two dex files of mostly unused
library code, every AndroidX translation, the Compose resources twice (as assets and as Java
resources) and the preview units that only tests read.

**Decision.** The learner release turns on R8 code and resource shrinking with the default
optimize rules plus `androidApp-learner/keep-rules.pro`, which is empty on purpose: content
and saves go through kotlinx.serialization's generated serializers, which its bundled rules
keep, and the app uses no reflection. `localeFilters` keeps English only. Packaging drops the
Java-resource copy of `composeResources/**` (Compose reads the asset copy) and
`content/preview/**`. Any change to keep rules, serialization or resource loading needs an
on-device smoke test of the release build: onboarding, a lesson of each step type, a restart
to read the save back, the glossary and map, and the grown-up zone.

**Consequences.** 9.2 MB to 2.1 MB. Smoke-tested on a Galaxy phone on 2026-10-21; cold start
about 170 ms. The Coach app keeps R8 off until its Supabase path can be smoke-tested against a
real project, since Ktor and supabase-kt lean on reflection-adjacent serialization.


## ADR-014: The upload key lives outside the repo; Google holds the app signing key (2026-10-23)

**Context.** The learner app needs a release key before it can go to Play. The repo is
public, and CI builds release unsigned.

**Decision.** Play App Signing: Google holds the key that signs what users install, and the
owner holds only an upload key. The build reads the upload key's path and passwords from
`~/.gradle/gridiron-signing.properties` on the owner's machine; without that file the release
builds unsigned, so CI and other machines are unaffected. The keystore and that file are never
committed. The owner made the key with `keytool` and typed the passwords themselves.

**Consequences.** A lost upload key can be reset through Play support, since Google keeps the
app signing key. Back up the keystore and its passwords somewhere other than this laptop.


## ADR-015: Launch the learner app alone, for ages 6 and up (2026-10-23)

**Context.** The pre-launch review found that the store's "4+" claim outruns the app: every
card is text, and a 4-5 year old can't read it yet. The Coach & Parent app still needs a
Supabase project, a parental-consent vendor and pricing.

**Decision.** The owner's calls: the learner app launches first, on its own, claiming ages 6
and up. New profiles pick from 6-7 upward (`AgeBand.offered`); a save that already has 4-5
still loads and keeps it. Read-aloud with the phone's own speech engine (no network) comes
next, and with it 4-5 and the 4+ claim. The Checkpoint pass mark stays 80% on every track,
kids included. Where flag football differs from tackle, the kid course follows NFL FLAG rules
and says "your league may differ".

**Consequences.** The Families target age groups on Play are 6-8 and up. The coach app, sync
and the INTERNET permission stay out of the learner app until the coach app launches.

## ADR-016: Recall games and effects never gate, score or record (2026-12-11)

**Context.** The owner: learners forget when they only see words. The recall work adds a
drill highlight, Film Strip and Signal Board (design: `docs/superpowers/specs/2026-12-11-recall-games-design.md`).

**Decision.** Recall features are play, not tests: they never open or close a level,
give no XP, don't count toward the streak, don't feed mastery or the review queue, and
write nothing to the save. Leaving one part-way never asks first.

**Consequences.** No save-format change and no migration. A learner can replay them as
often as they like without gaming XP. If recall should count toward the streak later, that
is a new change with its own save migration.

