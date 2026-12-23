# A tour of the code

For someone who has never touched Android. Read it top to bottom once and you'll know where
everything is. Paths are relative to `app/src/main/java/com/trackyourshit/app/`.

## 1. The 60-second mental model

- **An Android app is mostly one screen object.** `MainActivity.kt` is that object. Everything you see is
  drawn inside it; "screens" are just different things it draws.
- **Jetpack Compose draws the UI with functions.** A function marked `@Composable` describes what part
  of the screen should look like *for the current data*. When the data changes, Compose calls the
  function again and redraws. You never "update a label"; you change the data and the UI follows.
- **Room is the database.** It's SQLite (a database in a single file on the phone) with Kotlin on top.
  You declare tables as Kotlin classes (`@Entity`) and queries as functions (`@Dao`), and Room writes
  the SQL plumbing.
- **Flow = data that keeps coming.** A Room query that returns a `Flow` sends a fresh result every time
  the table changes. Screens turn that into Compose state with `collectAsState()`, which is why the
  Diary updates instantly when you add food anywhere.
- **Coroutines (`suspend`, `scope.launch { }`)** run slow work (database, network) without freezing the
  screen.

## 2. What happens when you open the app

```
App.onCreate()                         App.kt
 ├─ Graph.init()                       data/Graph.kt   open the database + settings, once
 └─ first run only: seed the database  DishBook, BuiltInFoods, DefaultExercises
MainActivity.onCreate()                MainActivity.kt
 └─ AppTheme(mode, palette)            ui/Theme.kt     fonts, colours, paper background
     └─ AppRoot()                      ui/AppRoot.kt   bottom bar + list of routes
         └─ "diary" → DiaryScreen()    ui/DiaryScreen.kt
```

`AppRoot.kt` is the map of the app. Each `composable("route") { ... }` line is one screen, and
`nav.navigate("route")` goes there. Some routes carry values: `add/{day}/{meal}` opens Add food for a
given day and meal.

## 3. Follow one action: "Tell me what you ate"

1. Diary's button calls `onDescribe(meal)`; `AppRoot` navigates to `describe/{day}/{meal}`.
2. `ui/DescribeScreen.kt`: you type text and tap **Work it out**. It loads every food
   (`db.foods().allActive()`) and runs `MealParser(foods).parse(text, defaultMeal)`.
3. `data/MealParser.kt` (plain Kotlin, no Android, which is why it has unit tests):
   - splits the text into meals using meal words (`breakfast`, `noon`, `raat`…),
   - splits each meal into items on commas, `and`, `aur`, `then`, `plus`,
   - reads amounts and units (`2`, `half`, `big bowl`, `katori`, `150 g`),
   - finds the food: exact name or alias first, then fuzzy matching for typos,
   - returns `ParsedItem`s: food, grams, and whether the portion was guessed.
4. You fix anything flagged, tap **Add**. The screen calls `db.log().insertAll(...)` with one `LogEntry`
   per item. Each entry copies the nutrients for the grams eaten (a snapshot).
5. The Diary's query `db.log().forDay(day)` is a Flow, so it re-emits and the Diary redraws: meal
   cards colour in, totals update, the deficit box changes. No code had to tell it to.

Every feature works this way: **screen → (maybe some logic in `data/`) → DAO write → Flow → screens redraw**.

## 4. The data

| Table (class) | File | What's in it |
|---|---|---|
| `foods` (`Food`) | `data/Model.kt` | Everything you can eat: dishes, basics, packaged, your foods, recipes. Nutrients are **per 100 g**. `source` says which kind it is. |
| `recipe_items` (`RecipeItem`) | `data/Model.kt` | Ingredient lines of a recipe: which food, how many grams. |
| `log` (`LogEntry`) | `data/Model.kt` | Diary lines: day, meal (0–3), name, grams, and nutrients **for that amount**. |
| `weights` (`WeightEntry`) | `data/Model.kt` | One body weight per day. |
| `exercises`, `workout_sets` | `data/Gym.kt` | Gym exercises and logged sets (weight × reps). |
| `cardio` (`CardioSession`) | `data/Gym.kt` | Cardio sessions: activity, minutes, distance, calories above resting. Activities + MET values are in `CardioActivities`. |

Logic that isn't a table:

- `data/Expenditure.kt`: the smart-burn maths (weight trend, learned burn, weekly step). Pure Kotlin, tested in `ExpenditureTest`.
- `data/SmartBurn.kt`: loads the data for it and applies a weekly check-in. UI in `ui/SmartBurnUi.kt`.
- `data/FoodVision.kt`: food photos → Gemini → diary items, preferring your own foods. Tested in `FoodVisionTest`.

Settings that aren't tables (calorie goals, your profile for the plan, theme choice) live in
`data/Prefs.kt`, stored with Android's SharedPreferences.

Days are whole numbers (`LocalDate.toEpochDay()`, days since 1 Jan 1970). `today()` gives today's.

## 5. The look (DoodleMove)

All in `ui/Theme.kt` and `ui/Doodles.kt`. Use these instead of plain Material components so new
screens match:

| Piece | What it is |
|---|---|
| `PlayCard(tilt, tape, fill, seed, onClick)` | The paper card: ink border, hard shadow, uneven corners. `fill` colours it in with a crayon; `tape` adds the masking tape. |
| `PlayButton(text, onClick, doodle)` | Pill button that sinks in when pressed. Add `Modifier.fillMaxWidth()` to stretch it. |
| `StampIconButton` | Round icon button (the arrows, the back button). |
| `PlayChip(selected, onClick, label)` | Choice chip; yellow when picked. |
| `Sticker(text, color, solid, mono, tilt)` | Small label ("Dish", "COLORED!", "525 kcal"). |
| `FitText(text, style)` | One-line text that shrinks instead of being cut off. Use it for titles. |
| `DoodleIcon(Doodle.X, colored)` | A hand-drawn icon. `colored = false` gives plain line art. |
| `OnCrayon { }` | Wrap content sitting on a bright crayon fill so text turns dark and stays readable in dark mode. |
| `LocalFun.current` | The playful colours (`ink`, `red`, `green`, `meals`…). `MaterialTheme.colorScheme` has the rest. |
| `MonoSm`, `MonoMd` | The Sono text styles for numbers. |

The design spec this follows is `docs/design/doodlemove_design_system.md`, and `docs/design/code.html`
is the original mockup (open it in a browser).

## 6. Common changes

**Change colours.** `PALETTES` in `ui/Theme.kt`. Each palette has light and dark `Accents`. The crayon
colours (`CrayonYellow`, `CrayonGreen`) and `LightFun`/`DarkFun` are in the same file.

**Add or fix a dish.** Add a line to `data/DishBook.kt`: `d(name, aliases, kcal, protein, carbs, fat,
servingGrams, servingLabel)` per 100 g, or `pc(...)` for countable things like rotis.
*Catch:* the dish book is only copied into the database on the first run (`App.kt` checks
`dishCount() == 0`), so phones that already have the app won't see new dishes. Until that is changed to
insert missing dishes by name, add them in the app (Foods → + New) on existing phones.

**Teach the parser a word.** Simplest: in the app, give the food an alias (Food → aliases field), or
tick "Next time, X means this" on the review screen. For built-in words (units, meal words, numbers),
see the word lists near the bottom of `data/MealParser.kt`, then add a case to
`app/src/test/.../MealParserTest.kt` and run the tests.

**Add an exercise to the defaults.** The `groups` map in `data/Gym.kt` (same first-run catch as dishes).

**Change the plan maths.** `data/Plan.kt`: `bmr()` is Mifflin–St Jeor, `compute()` makes the target and
macros, `CARDIO` lists activities with MET values.

**Add a screen.**
1. Make `ui/NewThingScreen.kt` with `@Composable fun NewThingScreen(onBack: () -> Unit)`. Start from
   `PaperHeader("Title", Doodle.Star, onBack = onBack)` and a `LazyColumn` of `PlayCard`s.
2. Add `composable("newthing") { NewThingScreen(onBack = { nav.popBackStack() }) }` in `ui/AppRoot.kt`.
3. Navigate to it with `nav.navigate("newthing")`.

**Add a database column or table.** This one needs care, because real phones have data:
1. Change the `@Entity` class.
2. Bump `version` in `data/Db.kt`.
3. Write a `MIGRATION_X_Y` with the `ALTER TABLE` / `CREATE TABLE` SQL and add it to `.addMigrations(...)`.
   Copy the pattern of `MIGRATION_2_3`.
4. Add the field to `data/Backup.kt` export and import.

Skip the migration and the app crashes on launch for everyone who updates.

## 7. Running and testing

```sh
./gradlew :app:testReleaseUnitTest   # parser tests, about a second
./gradlew :app:assembleRelease       # build the APK
adb install -r app/build/outputs/apk/release/app-release.apk   # put it on a phone over USB
```

Android Studio is the easiest way to explore: open the project folder, then use the green Run button with
a phone or an emulator.

## 8. Things that will bite you

- **Signing key.** Updates only install over an APK signed with the same key. See README → Releasing.
- **Migrations.** Any change to a database class needs a version bump and a migration (section 6).
- **Per 100 g.** Food nutrients are always per 100 g; only `LogEntry` holds actual eaten amounts.
- **Snapshots.** Editing a food doesn't change old diary days. That's on purpose.
- **Big text.** Check new screens with the phone's font size turned up. Use `FitText` for titles and
  `FlowRow` for rows of chips so nothing gets cut off.
