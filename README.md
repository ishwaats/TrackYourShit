# TrackYourShit

A calorie, macro and gym tracker for Android, built for people who eat **home-cooked food**.
Type your day the way you'd say it ("big bowl of poha, 2 chapati, dal chawal") and it tells you
whether you're actually in a calorie deficit. Everything stays on your phone.

<p>
  <img src="docs/screenshots/diary.webp" width="200" alt="Diary: today's page with the weekly sticker row and calorie summary">
  <img src="docs/screenshots/meals.webp" width="200" alt="Meals coloured in once logged">
  <img src="docs/screenshots/foods.webp" width="200" alt="Foods list with dish and recipe stickers">
  <img src="docs/screenshots/gym-dark.webp" width="200" alt="Gym log in dark mode">
</p>

---

## Download and install

1. Open the [**latest release**](../../releases/latest) and download `TrackYourShit-vX.Y.Z.apk`
   (open this page on your phone, or download it on a computer and send the file to your phone).
2. Open the APK on the phone. Android will ask you to allow installs from that app (Chrome, Files, Drive…):
   allow it, go back, tap **Install**.
3. If Play Protect says "unknown app", choose **More details → Install anyway**. This is normal for apps
   that aren't from the Play Store. The full source is right here, and every release is built from it by
   GitHub Actions (see [Releasing](#releasing)).

**Needs:** Android 8.0 or newer. Barcode scanning needs Google Play services (standard on almost all phones).
The internet is only used to look up packaged foods; everything else works offline.

**Updating:** download the newer APK and install it over the old one. Your data stays.

**Backups:** Settings → Backup → Export writes one JSON file with everything (foods, recipes, diary, weights,
gym log, plan). Keep a copy somewhere safe (Drive, email). Import restores it, for example on a new phone.

### First five minutes

1. **Settings → My plan**: weight now, goal weight, age, height, how active a normal day is, and how fast to
   lose (0.25–1 kg a week). You get a daily calorie target, protein/carbs/fat, and how much you burn.
2. **Diary → Tell me what you ate**: type what you ate in plain words. Check the guesses, tap Add.
3. Log a weigh-in on **Progress** every morning or so. The plan uses your latest weight.
4. Lifting? **Gym → + Exercise**, then log sets as weight × reps.

---

## The problem

Most calorie apps are built around barcodes and restaurant menus. That breaks down when nearly
everything you eat is cooked at home:

- **There's no barcode on dal.** Searching "dal" in a big food database gives dozens of random
  user entries with wildly different numbers, many of them restaurant food.
- **Recipes vary.** Your dal is not the database's dal. The oil and ghee in it make a big difference, and a
  "cup" or "bowl" of it is a guess.
- **Logging takes too long.** Picking five items one by one, three times a day, is what makes people stop
  tracking after a week.
- **The one question that matters is buried.** "Am I in a deficit today?" needs your actual burn, not a
  generic 2000 kcal.

## The solution

| Need | What the app does |
|---|---|
| Log fast | **Describe your day** in plain words. An offline parser splits it into meals, reads amounts ("2", "half", "big bowl", "katori", "150 g"), tolerates typos ("chappati", "baigan"), and matches each item. |
| Indian home food | A built-in **dish book of 142 home-style Indian dishes** (dals, sabzis, rotis, rice dishes, breakfasts, snacks, chutneys) with usual portions. |
| *Your* recipes, precisely | **Recipes by weight**: weigh the raw ingredients as they go in (59 built-in raw ingredients with USDA values), then weigh the finished pot. The app works out per-100 g of *your* dish, and you log the grams on your plate. The describer prefers your recipe over the generic dish. |
| Snap your plate | **Food photos** (optional): Gemini names each item and guesses the grams. Anything that matches your own recipes or the dish book uses *your* numbers; the rest uses Gemini's estimate. Needs your own free Gemini API key. |
| Packaged food | **Barcode scan**, looked up on [Open Food Facts](https://world.openfoodfacts.org). Not found → type it from the label. |
| "Am I in a deficit?" | A **plan** from your weight, goal, age, height and activity (Mifflin–St Jeor). The Diary says **In deficit / Not in deficit** against your real burn; Progress shows the 7-day average deficit and the fat loss it implies. |
| How much do I *really* burn? | **Smart burn**, MacroFactor-style: it learns your actual burn from your weigh-in trend and your diary (what you ate − what you stored = what you burned), blended with the formula by how reliable your data is. A **weekly check-in** on the Diary offers the new target (moving at most 250 kcal a week). Works for losing, maintaining and gaining. |
| Stay motivated | The Diary is a colouring page: meals get **coloured in** when logged, the week is a **sticker row** (green = under target, yellow = under your burn, red = over), and there's a streak. |
| Gym | Log sets as weight × reps for 43 built-in exercises (or your own). The next set pre-fills from last time, and new personal bests get a trophy. History and strength trend per exercise. **Cardio** (18 activities, calories from MET values and your weight, or from your watch). **Progress bars**: training days and cardio minutes vs weekly goals, sets per muscle, and per exercise "volume vs last time" and "best set vs your record". |
| Privacy | No account, no cloud, no analytics. Data lives in a database on the phone. Food photos are the one exception, and only if you turn them on: the photo goes straight to Google with your key. |

---

## Architecture

A single-module Android app: Kotlin, Jetpack Compose for the UI, Room (SQLite) for storage.
No server, and no ViewModel or dependency-injection framework (see [Decisions](#decisions)).

```mermaid
flowchart TB
    subgraph Phone["Your phone"]
        direction TB
        Main["MainActivity<br/>applies theme, hosts Compose"]
        Root["AppRoot<br/>navigation and bottom bar"]

        subgraph UI["ui/ : one file per screen"]
            Diary["Diary"]
            Describe["Describe your day"]
            Add["Add food / Scan"]
            Foods["Foods and Recipes"]
            Gym["Gym and Exercise history"]
            Progress["Progress"]
            Settings["Settings and Plan"]
        end

        Theme["Theme.kt and Doodles.kt<br/>DoodleMove design system:<br/>cards, stickers, buttons, drawn icons"]

        subgraph Logic["data/ : plain Kotlin logic"]
            Parser["MealParser<br/>text to food items"]
            Plan["Plan<br/>burn, target, macros, cardio"]
            Backup["Backup<br/>JSON export and import"]
        end

        subgraph Store["data/ : storage"]
            Graph["Graph<br/>one shared DB and Prefs"]
            Room[("Room database<br/>foods, recipes, log,<br/>weights, gym")]
            Prefs[("SharedPreferences<br/>goals, profile, theme")]
            Seed["Seed data on first run<br/>DishBook, BuiltInFoods,<br/>DefaultExercises"]
        end
    end

    OFF["Open Food Facts API<br/>packaged foods only"]
    Scanner["Google code scanner<br/>Play services"]

    Main --> Root --> UI
    UI --> Theme
    Describe --> Parser
    Settings --> Plan
    Diary --> Plan
    Settings --> Backup
    UI -- "read as Flows, write with suspend calls" --> Graph
    Parser --> Graph
    Backup --> Graph
    Graph --> Room
    Graph --> Prefs
    Seed --> Room
    Add -- "barcode" --> Scanner
    Add -- "lookup or search" --> OFF
```

### How data moves

- **Reading:** screens collect Room queries as Kotlin `Flow`s (`db.log().forDay(day).collectAsState()`).
  When anything writes to the database, every screen showing that data redraws by itself.
- **Writing:** screens call the DAOs' `suspend` functions from a coroutine (`scope.launch { db.log().insertAll(...) }`).
- **Diary entries are snapshots.** A `LogEntry` stores the nutrients of what you ate *at the time*. Editing a
  food or recipe later never changes past days.
- **Units:** every food stores nutrients **per 100 g**; a log entry stores the eaten amount.
  Days are stored as `LocalDate.toEpochDay()` numbers, so there are no time-zone surprises.

### "Describe your day", step by step

```mermaid
sequenceDiagram
    actor You
    participant D as DescribeScreen
    participant P as MealParser
    participant DB as Room
    You->>D: "breakfast big bowl of poha, lunch 2 chapati and dal"
    D->>DB: load all foods (your recipes, your foods, dishes, basics)
    D->>P: parse(text)
    P->>P: split into meals by meal words (breakfast, lunch, raat...)
    P->>P: split items on commas, "and", "aur", "then", "plus"
    P->>P: read amount and unit ("big bowl" = 350 g, "2" = 2 pieces)
    P->>P: match name: exact name or alias first, then fuzzy (typo-tolerant)
    P-->>D: items with food, grams and kcal, unknown ones flagged
    D-->>You: review screen (fix grams, pick unknowns, teach aliases)
    You->>D: Add
    D->>DB: insert LogEntry snapshots
```

When two foods share a name, the parser trusts them in this order: **your recipes > your own foods >
packaged foods > dish book > basic ingredients**. So once you've built your own dal as a recipe,
"dal" means *your* dal.

### Where things live

```
app/src/main/java/com/trackyourshit/app/
├── App.kt              starts the app, seeds the database on first run
├── MainActivity.kt     the single Android screen; applies the theme, shows AppRoot
├── data/               no UI code in here
│   ├── Model.kt        Food, LogEntry, WeightEntry, Nutrients (the core data types)
│   ├── Db.kt           Room database, queries (DAOs), migrations
│   ├── Gym.kt          exercises, sets, gym queries, built-in exercise list
│   ├── Prefs.kt        goals, profile, theme settings
│   ├── Graph.kt        holds the one database and settings instance
│   ├── MealParser.kt   plain words → food items
│   ├── DishBook.kt     142 Indian dishes
│   ├── BuiltInFoods.kt 59 raw ingredients (USDA)
│   ├── Plan.kt         burn, target and cardio maths
│   ├── OpenFoodFacts.kt barcode lookup and search
│   └── Backup.kt       JSON export and import
└── ui/                 one file per screen, plus shared pieces
    ├── AppRoot.kt      navigation routes and the bottom bar
    ├── Theme.kt        colours, fonts, PlayCard, Sticker, PlayButton, PlayChip...
    ├── Doodles.kt      the hand-drawn icons, drawn with code
    ├── Common.kt       page headers, food rows, macro bars
    ├── Dialogs.kt      portion picker and other dialogs
    └── *Screen.kt      the screens
```

A longer, beginner-friendly tour of the code (how a tap turns into a saved row, how to add a dish,
change a colour or add a screen) is in [docs/CODEBASE.md](docs/CODEBASE.md).

---

## Decisions

| Decision | Why | Trade-off |
|---|---|---|
| **Native Android app (Kotlin + Compose)**, not a web app | Barcode scanning, offline use, a real home-screen app, fast. | Android only. |
| **All data on the phone, no account or server** | Food and body-weight data is personal. Nothing to host, nothing to leak. | No sync between devices: use Export/Import. |
| **Offline dish book + rule-based parser** for "describe your day", not an AI service or online search | Works with no internet, instant, free, and gives the same answer every time. Online databases mostly returned restaurant food. | It only knows foods it has (142 dishes + yours). Unknown words are flagged, and you can teach it aliases. |
| **Recipes by weight, including the pot** | Weighing is the only way to get precise numbers for home cooking. The pot weight is remembered, so next time it's one step. | Needs a kitchen scale for best results; dish book values are the fallback. |
| **Nutrients stored per 100 g; diary entries snapshot them** | One unit everywhere keeps the maths simple. Snapshots mean editing a recipe never rewrites history. | Fixing a food doesn't fix old diary entries. |
| **Smart burn from energy balance**: a least-squares weight trend over 28 days, average intake of fully logged days, blended with the formula by precision (formula ±250 kcal vs the data's own noise) | Same idea as MacroFactor's algorithm, fully offline and deterministic. Tested on simulated people: median error ~45 kcal/day after 4 weeks. | Needs honest logging. Half-logged days look like eating less (days under half your burn are skipped for that reason). |
| **Food photos via Gemini with the user's own key** | Free tier, no server to run. Matching names to your own foods keeps home-cooked numbers precise. | Needs internet and a key; photos go to Google; portion sizes are guesses. |
| **Mifflin–St Jeor + activity factor, with floors (1500 kcal men / 1200 kcal women)** | The most widely validated simple formula. The floors stop the plan from suggesting unsafe targets. | It's an estimate. Watch the weight trend on Progress and adjust activity if needed. |
| **Cardio suggestions use MET values minus resting burn** | "30 min brisk walk" then counts only the *extra* calories, not ones you'd burn anyway. | Also an estimate. |
| **Screens read Room Flows directly; a tiny `Graph` instead of ViewModels/Hilt** | About 5,600 lines and one developer: less ceremony, easier to follow. | UI logic is harder to unit-test. The pure logic (parser, plan) lives in `data/` and is tested. |
| **Icons drawn in code (`Doodles.kt`), no emoji or icon font** | Matches the hand-drawn colouring-book design, works in light and dark mode, and each icon can be plain line art or "coloured in". | New icons have to be drawn as code. |
| **DoodleMove design system** (made in Google Stitch, see `docs/design/`) | A playful look makes daily logging feel less like a chore. | Custom components instead of stock Material ones. |
| **Distributed as an APK on GitHub Releases**, not the Play Store | Free and immediate, no store review. | Android shows an "unknown app" warning on install. |
| **Releases built and signed by GitHub Actions** with a key kept in repository secrets | Anyone can see exactly which code produced the APK. Same key every release, so updates install over the top. | If the key is lost, users must uninstall and reinstall (export a backup first). |

### Precision notes

- Raw ingredients: USDA FoodData Central (SR Legacy), per 100 g raw/dry.
- Dish book: estimates for typical home cooking (IFCT/NIN-style recipes with a normal amount of oil or
  ghee). Deliberately middle-of-the-road; build your own recipes for the dishes you eat most.
- Packaged foods: Open Food Facts, community data. Check it against the label the first time.
- Cooking oil is the biggest source of error in home food: weigh it.

---

## Building from source

You need JDK 17 and the Android SDK (Android Studio installs both).

```sh
git clone <this repo>
cd TrackYourShit
./gradlew :app:testReleaseUnitTest   # unit tests (meal parser)
./gradlew :app:assembleRelease       # → app/build/outputs/apk/release/app-release.apk
```

Without signing secrets, the release build is signed with your local debug key. That's fine for
installing on your own phone over USB (`adb install -r app/build/outputs/apk/release/app-release.apk`),
but it can't update a copy installed from GitHub Releases (different key) without uninstalling first.

Opening the folder in Android Studio works too; it picks up the Gradle project as it is.

## Releasing

Releases are automatic: push a tag and GitHub builds, tests, signs and publishes the APK.

```mermaid
flowchart LR
    Tag["git tag v1.1.0<br/>git push origin v1.1.0"] --> Action["GitHub Actions<br/>release.yml:<br/>tests, build, sign"]
    Secrets[("Repo secrets<br/>signing key")] --> Action
    Action --> Release["GitHub Release<br/>TrackYourShit-v1.1.0.apk"]
    Release --> Phone["Download and install<br/>on any Android phone"]
```

- The app's version comes from the tag: `v1.2.3` → version 1.2.3 (version code 10203).
  Each new tag must be higher than the last, or Android refuses the update.
- `ci.yml` runs the tests and a build on every push to `main` and on pull requests.

**One-time setup: the signing key.** Android only installs an update if it's signed with the same key as
the installed app, so every release must use one key. The release workflow refuses to run without these
four repository secrets (GitHub → Settings → Secrets and variables → Actions):

| Secret | Value |
|---|---|
| `TYS_KEYSTORE_BASE64` | the keystore file, base64-encoded |
| `TYS_KEYSTORE_PASSWORD` | keystore password |
| `TYS_KEY_ALIAS` | key alias |
| `TYS_KEY_PASSWORD` | key password |

With the GitHub CLI, from inside the repo, it's four commands. This example reuses the Android debug key
that the app has been signed with so far, so a copy already installed that way updates in place. To start
fresh instead, create a new key with `keytool -genkeypair` and use its values.

```sh
base64 -i ~/.android/debug.keystore | gh secret set TYS_KEYSTORE_BASE64
gh secret set TYS_KEYSTORE_PASSWORD --body android
gh secret set TYS_KEY_ALIAS --body androiddebugkey
gh secret set TYS_KEY_PASSWORD --body android
```

Never commit a keystore; `.gitignore` already blocks `*.keystore` and `*.jks`.

---

## Credits and licences

- Fonts: [Boogaloo](https://fonts.google.com/specimen/Boogaloo), [Capriola](https://fonts.google.com/specimen/Capriola)
  and [Sono](https://fonts.google.com/specimen/Sono), all under the SIL Open Font License 1.1 (texts in [`licenses/`](licenses)).
- Packaged-food data: [Open Food Facts](https://world.openfoodfacts.org), under the
  [Open Database License](https://opendatacommons.org/licenses/odbl/1-0/).
- Raw ingredient values: USDA FoodData Central.
- Barcode scanning: Google code scanner (ML Kit, via Google Play services).
- Design: the DoodleMove design system and mockup in [`docs/design/`](docs/design), made with Google Stitch.

This app gives estimates for personal tracking. It isn't medical advice: talk to a doctor or dietitian
before big changes to how you eat, especially if you have a medical condition.
