package com.trackyourshit.app.data

/**
 * Common raw ingredients for home cooking, per 100 g, from USDA FoodData Central (SR Legacy).
 * Values are for the RAW / DRY ingredient: weigh before cooking and build a recipe.
 * Every entry is editable in the app.
 */
object BuiltInFoods {
    private fun b(
        name: String, kcal: Double, p: Double, c: Double, f: Double,
        fib: Double = 0.0, sug: Double = 0.0, na: Double = 0.0,
    ) = Food(name = name, source = FoodSource.BUILTIN, per100 = Nutrients(kcal, p, c, f, fib, sug, na))

    val all = listOf(
        // Grains & flours
        b("Rice, white, raw", 365.0, 7.1, 80.0, 0.7, 1.3, 0.1, 5.0),
        b("Rice, white, cooked", 130.0, 2.7, 28.2, 0.3, 0.4, 0.1, 1.0),
        b("Rice, brown, raw", 370.0, 7.9, 77.2, 2.9, 3.5, 0.85, 7.0),
        b("Wheat flour, whole (atta)", 340.0, 13.2, 72.0, 2.5, 10.7, 0.4, 2.0),
        b("Wheat flour, refined (maida)", 364.0, 10.3, 76.3, 1.0, 2.7, 0.27, 2.0),
        b("Semolina (suji/rava)", 360.0, 12.7, 72.8, 1.05, 3.9, 0.0, 1.0),
        b("Chickpea flour (besan)", 387.0, 22.4, 57.8, 6.7, 10.8, 10.9, 64.0),
        b("Oats, rolled", 379.0, 13.2, 67.7, 6.5, 10.1, 1.0, 6.0),
        // Pulses (dry)
        b("Toor dal / pigeon peas, dry", 343.0, 21.7, 62.8, 1.5, 15.0, 0.0, 17.0),
        b("Moong / mung beans, dry", 347.0, 23.9, 62.6, 1.15, 16.3, 6.6, 15.0),
        b("Masoor / red lentils, dry", 352.0, 24.6, 63.4, 1.06, 10.7, 2.0, 6.0),
        b("Urad / black gram, dry", 341.0, 25.2, 59.0, 1.64, 18.3, 0.0, 38.0),
        b("Chana / chickpeas, dry", 378.0, 20.5, 62.9, 6.0, 12.2, 10.7, 24.0),
        b("Rajma / kidney beans, dry", 337.0, 22.5, 61.3, 1.06, 15.2, 2.1, 12.0),
        // Fats
        b("Ghee (clarified butter)", 876.0, 0.28, 0.0, 99.5, 0.0, 0.0, 2.0),
        b("Cooking oil (any vegetable)", 884.0, 0.0, 0.0, 100.0),
        b("Butter, salted", 717.0, 0.85, 0.06, 81.1, 0.0, 0.06, 643.0),
        // Dairy & eggs & meat
        b("Milk, whole (3.25%)", 61.0, 3.15, 4.8, 3.25, 0.0, 5.05, 43.0),
        b("Milk, 2% fat", 50.0, 3.3, 4.8, 1.98, 0.0, 5.06, 47.0),
        b("Milk, skimmed", 34.0, 3.37, 4.96, 0.08, 0.0, 5.09, 42.0),
        b("Curd / yogurt, whole milk", 61.0, 3.47, 4.66, 3.25, 0.0, 4.66, 46.0),
        b("Cheddar cheese", 403.0, 24.9, 1.28, 33.1, 0.0, 0.52, 621.0),
        b("Egg, whole, raw", 143.0, 12.6, 0.72, 9.51, 0.0, 0.37, 142.0),
        b("Egg white, raw", 52.0, 10.9, 0.73, 0.17, 0.0, 0.71, 166.0),
        b("Chicken breast, skinless, raw", 120.0, 22.5, 0.0, 2.62, 0.0, 0.0, 45.0),
        // Vegetables
        b("Potato, raw", 77.0, 2.05, 17.5, 0.09, 2.1, 0.82, 6.0),
        b("Sweet potato, raw", 86.0, 1.57, 20.1, 0.05, 3.0, 4.18, 55.0),
        b("Onion, raw", 40.0, 1.1, 9.34, 0.1, 1.7, 4.24, 4.0),
        b("Tomato, raw", 18.0, 0.88, 3.89, 0.2, 1.2, 2.63, 5.0),
        b("Spinach (palak), raw", 23.0, 2.86, 3.63, 0.39, 2.2, 0.42, 79.0),
        b("Cauliflower, raw", 25.0, 1.92, 4.97, 0.28, 2.0, 1.91, 30.0),
        b("Cabbage, raw", 25.0, 1.28, 5.8, 0.1, 2.5, 3.2, 18.0),
        b("Carrot, raw", 41.0, 0.93, 9.58, 0.24, 2.8, 4.74, 69.0),
        b("Green peas, raw", 81.0, 5.42, 14.5, 0.4, 5.7, 5.67, 5.0),
        b("Okra (bhindi), raw", 33.0, 1.93, 7.45, 0.19, 3.2, 1.48, 7.0),
        b("Eggplant (baingan), raw", 25.0, 0.98, 5.88, 0.18, 3.0, 3.53, 2.0),
        b("Cucumber, raw", 15.0, 0.65, 3.63, 0.11, 0.5, 1.67, 2.0),
        b("Bell pepper, green, raw", 20.0, 0.86, 4.64, 0.17, 1.7, 2.4, 3.0),
        b("Broccoli, raw", 34.0, 2.82, 6.64, 0.37, 2.6, 1.7, 33.0),
        b("Mushrooms, white, raw", 22.0, 3.09, 3.26, 0.34, 1.0, 1.98, 5.0),
        b("Sweet corn, raw", 86.0, 3.27, 18.7, 1.35, 2.0, 6.26, 15.0),
        b("Garlic, raw", 149.0, 6.36, 33.1, 0.5, 2.1, 1.0, 17.0),
        b("Ginger, raw", 80.0, 1.82, 17.8, 0.75, 2.0, 1.7, 13.0),
        b("Coriander leaves, raw", 23.0, 2.13, 3.67, 0.52, 2.8, 0.87, 46.0),
        b("Coconut, fresh", 354.0, 3.33, 15.2, 33.5, 9.0, 6.23, 20.0),
        b("Lemon juice", 22.0, 0.35, 6.9, 0.24, 0.3, 2.52, 1.0),
        // Fruit
        b("Banana", 89.0, 1.09, 22.8, 0.33, 2.6, 12.2, 1.0),
        b("Apple", 52.0, 0.26, 13.8, 0.17, 2.4, 10.4, 1.0),
        b("Mango", 60.0, 0.82, 15.0, 0.38, 1.6, 13.7, 1.0),
        b("Orange", 47.0, 0.94, 11.8, 0.12, 2.4, 9.35, 0.0),
        b("Papaya", 43.0, 0.47, 10.8, 0.26, 1.7, 7.82, 8.0),
        b("Grapes", 69.0, 0.72, 18.1, 0.16, 0.9, 15.5, 2.0),
        // Nuts
        b("Peanuts, raw", 567.0, 25.8, 16.1, 49.2, 8.5, 4.72, 18.0),
        b("Almonds", 579.0, 21.2, 21.6, 49.9, 12.5, 4.35, 1.0),
        b("Cashews, raw", 553.0, 18.2, 30.2, 43.8, 3.3, 5.91, 12.0),
        b("Walnuts", 654.0, 15.2, 13.7, 65.2, 6.7, 2.61, 2.0),
        // Sweeteners & misc
        b("Sugar, white", 387.0, 0.0, 100.0, 0.0, 0.0, 99.8, 1.0),
        b("Honey", 304.0, 0.3, 82.4, 0.0, 0.2, 82.1, 4.0),
        b("Salt", 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 38758.0),
    )
}
