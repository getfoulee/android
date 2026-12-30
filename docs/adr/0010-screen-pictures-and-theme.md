# ADR 0010: pictures of real screens on the JVM, and where the look lives

- Status: accepted (2026-12)

## Context

Epic #124 (milestone M2) makes the home, the goal and the access screens match `design/screens/`.
`docs/ROADMAP.md` says no screen is built before a test task renders a composable to a PNG on the
JVM, without an emulator. `design/README.md` says the PR of a screen carries that picture, light and
dark, in French, and the reviewer compares it with the target by eye. The look is not a gate
(`docs/factory/FACTORY.md`).

Two decisions are missing: how the picture is made, and how the values of `design/TOKENS.md` reach
the screens without a colour, size or radius written in a screen (`KOTLIN_STRICT.md`).

Facts checked on 2026-12-29, on `main` at 0d5caca:

- A throwaway test (not committed) on the app test classpath, Robolectric 4.18.1, `@Config(sdk =
  [34])`, `@GraphicsMode(GraphicsMode.Mode.NATIVE)`, `createAndroidComposeRule<PrivacyActivity>()`
  (v2 API), then `rule.onRoot().captureToImage().asAndroidBitmap().compress(PNG)`:
  - with qualifiers `fr-w412dp-h915dp-night-xxhdpi` and `FouleeTheme { Surface { Text(...) } }` it
    wrote a 340 x 72 PNG showing the text, light on a dark surface;
  - with `fr-w412dp-h915dp-notnight-mdpi` and a `fillMaxSize` surface it wrote a 412 x 915 PNG, the
    size of `design/screens/Objectif.png` (1 px = 1 dp at mdpi);
  - `./gradlew :app:testDebugUnitTest --tests 'probe.ProbeShotTest'` ran in about 8 s, no download.
  - the qualifier string must give the locale before the size: `w412dp-h915dp-fr-...` is refused.
  - `createComposeRule()` fails with "Unable to resolve activity ... ComponentActivity": the app has
    no `ui-test-manifest`. Hosting in an activity of the app, as `HomeScreenTest` does, works. The
    v1 `createComposeRule` is deprecated and fails the build under `allWarningsAsErrors`.
- Target sizes (PNG header): `Main` 412 x 1130, `AccueilDefile` 412 x 915, `AccueilSombre`
  412 x 1263, `AccueilPremierJour` 412 x 1104, `Objectif` and `Acces` 412 x 915. Home targets show
  the whole scrolled content.
- Libraries considered (Maven Central metadata and GitHub API, 2026-12-29):
  - `io.github.takahirom.roborazzi` 1.84.0 (2026-12-25) and 1.83.0 (2026-12-23) are under 7 days
    old; 1.82.0 (2026-12-13) is the latest one allowed. Apache-2.0, maintained (pushed 2026-12-29).
    Its POM pulls `roborazzi-core`, `differ` 0.3.0, `espresso-core` 3.5.1 and `roborazzi-painter`.
    It runs on Robolectric native graphics too.
  - `app.cash.paparazzi`: the 2.x line is only alpha (2.0.0-alpha06, 2026-12-18); the latest
    stable is 1.3.5. Apache-2.0. It renders with layoutlib, not Robolectric. Whether 1.3.5 works
    with AGP 9.5.3: not verified.
- Robolectric is MIT (`LICENSE` of `robolectric/robolectric`); 4.19-beta-1 exists, 4.18.1
  (2026-11-18) is the latest stable.
- DM Sans: `DMSans-Regular.ttf`, `DMSans-Bold.ttf` and `OFL.txt` (SIL Open Font License 1.1) are in
  `Foulee/Resources/Fonts` of `getfoulee/foulee` at 76babaf. That repository is MIT. Whether
  Robolectric native graphics draws a font from `res/font`: not verified (the theme story shows it
  in its picture).

## Decision

### Pictures

- **No new library.** Robolectric native graphics and the Compose test API already on the test
  classpath make the picture. What a library adds is a pixel diff, and the look is judged by eye,
  not by a diff.
- A test helper in `app/src/test/kotlin/com/eno33/foulee/ui/pictures/` renders a composable in
  `PrivacyActivity` (or any activity of the app, the composable replaces its content), inside
  `FouleeTheme`, and, when the `pictures.dir` system property is set (only by `testPictures`), writes `<Name>-<light|dark>.png` there. Qualifiers: `fr`, `mdpi`,
  `w412dp`, and a height equal to the target picture, so a scrolling screen is captured whole and
  1 px = 1 dp as in `design/screens/`.
- The picture tests are ordinary unit tests: `./gradlew test` runs them, so a screen that crashes
  when drawn fails the gate. They assert nothing about pixels.
- `./gradlew :app:recordPictures` runs those tests (into `app/build/pictures/`) and mirrors that directory with a `Sync` into
  `app/pictures/`, which is committed. A PR that changes a screen commits its new pictures there;
  the reviewer opens `app/pictures/<Name>-light.png` next to `design/screens/<Target>.png`.
- One picture per target state, named after the target where there is one (`Main`, `AccueilSombre`,
  `AccueilPremierJour`, `Objectif`, `Acces`), with sample data chosen to match the target.

### The look

- `com.eno33.foulee.ui.theme` holds every value of `design/TOKENS.md` and nothing else does:
  `FouleeColors` (one field per role, a light and a dark instance), `FouleeType` (one `TextStyle`
  per style, DM Sans), `FouleeShapes` (radii) and `FouleeSpace` (gutter, gaps, heights, touch
  target). `FouleeTheme` provides them through `CompositionLocal`s and also fills the Material 3
  `colorScheme` and `typography` from them, so a Material component left in place does not fall
  back to the default purple.
- No dynamic colour (TOKENS). Light or dark follows the system.
- The fonts go to `app/src/main/res/font/`, `OFL.txt` to `app/src/main/assets/licences/DMSans-OFL.txt`
  so it ships in the APK. Never downloaded at run time: no `ui-text-google-fonts`.
- Shared components (`design/TOKENS.md`, "Shared components") go to `com.eno33.foulee.ui.components`,
  one file each, stateless, built only when a screen of the current milestone needs them.
- Review checks that no file outside `ui/theme` writes a colour literal, a `sp` size or a radius.

## Rejected

- **Roborazzi 1.82.0**: works on the same Robolectric graphics, but its value is a stored-picture
  diff the factory does not use, and it brings four artifacts and a Gradle plugin for what is about
  thirty lines of test code. Revisit if the board wants a visual gate.
- **Paparazzi**: the current line is alpha, the stable one is old, and it does not run on the
  Robolectric setup the app tests already use.
- **Pictures from an emulator**: nobody on the board has a phone, the agents have no emulator
  (#61), and a picture per PR must be cheap.
- **Only mapping TOKENS into the Material `ColorScheme`**: TOKENS has roles Material has none for
  (minutes text, hero tracks, highlight, water, panorama shade). A field per role is clearer than
  reusing `tertiaryContainer` for "minutes text".

## Consequences

- `app/pictures/` grows with each screen (PNG, a few kB to some hundred kB each).
- Font rasterisation differs from iOS; the reviewer ignores it (`design/README.md`).
- What a phone shows (real density, real font rendering, TalkBack) is still unchecked until an
  emulator or a phone looks at it.
