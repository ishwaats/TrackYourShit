# Roadmap: a free alternative to MacroFactor

Researched December 2026 from MacroFactor's own pages (macrofactor.com, its help centre) and reviews.
MacroFactor costs about $72 a year with no free tier. Its core is an adaptive expenditure algorithm;
around it sit fast logging, coaching modes and analytics. This lists what we have, and what's worth adding.

## Done

- **Adaptive expenditure ("Smart burn")** with a weekly check-in, like MacroFactor's core feature.
  Intake vs weight trend, blended with the formula; skips half-logged days; caps weekly changes.
- **Goals for losing, maintaining and gaining**, with a goal date.
- **Trend weight** (smoothed, gaps filled) on Progress.
- **Food photo logging** (Gemini, own key), **describe your day**, barcode scan, recipes by weight.
- **Cardio logging** and **gym progress bars** (weekly goals, sets per muscle, volume and record bars).

## Next, high value and fits the app

| Idea | Why | Effort |
|---|---|---|
| **Quick add** (just kcal + macros, no food) | MacroFactor's fastest path; great for eating out. | Small |
| **"Day complete" / fasting-day toggle** | Smart burn's biggest error is a half-logged day. Let the user mark days complete, or mark a real fast. | Small |
| **Nutrition label scanner** (photo → per-100 g values) | Same Gemini pipeline as food photos; no typing from labels. | Small |
| **Copy a whole day / save meals** | Home food repeats a lot. | Small |
| **Weekly and monthly averages, top contributors** ("where did my fat come from?") | MacroFactor's analytics people love. | Medium |
| **Macro presets** (balanced, high-protein, low-carb) and **per-day targets** (more on training days) | MacroFactor's "coached / collaborative / manual" modes in simple form. | Medium |
| **Goal ETA chart**: trend line projected to the goal date | Motivating, and uses data we already have. | Small |
| **Home-screen widget**: kcal left, protein left | Quick glance without opening the app. | Medium |
| **Health Connect import** of steps and weight (smart scales) | Fewer manual weigh-ins. Steps stay informational, since smart burn already counts them. | Medium |

## Gym (MacroFactor Workouts ideas)

| Idea | Why | Effort |
|---|---|---|
| **Rest timer** after each set | Standard in every lifting app. | Small |
| **RIR / RPE per set**, warm-up flag | Smarter progression and PR logic. | Small |
| **Progression suggestions** ("hit 3×8 at 60 kg → try 62.5 kg") | MacroFactor Workouts' headline feature is rule-based auto-progression. | Medium |
| **Plate calculator** | Handy at the bar. | Small |
| **Routines / programs** (save a workout as a template) | Faster than "repeat a past workout". | Medium |
| **Volume per muscle over weeks** (chart) | Extends the new sets-per-muscle bars. | Small |

## Body

- **Body measurements** (waist, hips, arms) and **progress photos**, both on-device.
- **Micronutrients** (fibre, iron, calcium): the data model already has fibre/sugar/sodium.

## Not planned

- Accounts, sync, social features: the app is private by design (export/import covers moving phones).
- Using watch calorie numbers for the target: smart burn already measures the real burn and watch numbers
  are often inflated (MacroFactor deliberately ignores them too).
