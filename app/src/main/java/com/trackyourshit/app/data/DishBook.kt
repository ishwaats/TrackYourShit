package com.trackyourshit.app.data

/**
 * Home-style Indian dishes, per 100 g as served (cooked), with a usual portion.
 *
 * Values are estimates for typical home cooking (IFCT/NIN-style recipes with a normal amount of oil
 * or ghee). They're deliberately middle-of-the-road; if your cooking differs, edit the dish in Foods
 * or build it as a recipe from weighed ingredients and the describer will use yours instead.
 */
object DishBook {
    private fun d(
        name: String, aliases: String, kcal: Double, p: Double, c: Double, f: Double,
        servingG: Double, servingLabel: String, pieceG: Double? = null,
    ) = Food(
        name = name, source = FoodSource.DISH, per100 = Nutrients(kcal, p, c, f),
        servingG = servingG, servingLabel = servingLabel, aliases = aliases, pieceG = pieceG,
    )

    /** Countable things: the usual portion is one piece. */
    private fun pc(name: String, aliases: String, kcal: Double, p: Double, c: Double, f: Double, pieceG: Double, label: String = "1 piece") =
        d(name, aliases, kcal, p, c, f, pieceG, label, pieceG)

    private const val KATORI = "1 katori"

    val all = listOf(
        // ---------- Breads ----------
        pc("Roti / chapati", "roti, chapati, chapatti, chappati, phulka, fulka, rotli, plain roti", 268.0, 10.4, 57.0, 2.0, 38.0, "1 roti"),
        pc("Roti with ghee", "ghee roti, roti with ghee, chapati with ghee, butter roti, roti with butter", 340.0, 9.2, 50.0, 13.4, 43.0, "1 roti"),
        pc("Tandoori roti", "tandoori roti, tandoori", 290.0, 9.0, 55.0, 3.0, 50.0, "1 roti"),
        pc("Plain paratha", "paratha, parantha, plain paratha, lachha paratha, laccha paratha, parotta", 325.0, 8.0, 45.0, 13.0, 80.0, "1 paratha"),
        pc("Aloo paratha", "aloo paratha, alu paratha, aloo parantha, potato paratha", 240.0, 5.5, 33.0, 9.5, 130.0, "1 paratha"),
        pc("Gobhi paratha", "gobhi paratha, gobi paratha, cauliflower paratha", 220.0, 5.5, 30.0, 8.5, 130.0, "1 paratha"),
        pc("Paneer paratha", "paneer paratha, paneer parantha", 260.0, 9.5, 30.0, 11.5, 130.0, "1 paratha"),
        pc("Methi thepla", "thepla, methi thepla, methi paratha", 300.0, 8.0, 40.0, 12.0, 45.0, "1 thepla"),
        pc("Puri", "puri, poori, puris", 340.0, 7.0, 42.0, 16.0, 25.0, "1 puri"),
        pc("Bhatura", "bhatura, bhature, bhatoora", 330.0, 8.0, 45.0, 13.0, 80.0, "1 bhatura"),
        pc("Naan", "naan, nan, plain naan", 290.0, 9.0, 50.0, 6.0, 90.0, "1 naan"),
        pc("Butter naan", "butter naan, garlic naan", 320.0, 8.5, 49.0, 10.0, 95.0, "1 naan"),
        pc("Makki ki roti", "makki roti, makki ki roti, makke ki roti, corn roti", 290.0, 6.0, 45.0, 9.0, 60.0, "1 roti"),
        pc("Bajra roti", "bajra roti, bajre ki roti, bhakri", 300.0, 8.0, 50.0, 7.0, 50.0, "1 roti"),
        pc("Jowar roti", "jowar roti, jowar bhakri", 270.0, 8.0, 52.0, 3.0, 45.0, "1 roti"),
        pc("Bread slice", "bread, bread slice, white bread, slice of bread", 265.0, 9.0, 49.0, 3.2, 25.0, "1 slice"),
        pc("Brown bread slice", "brown bread, whole wheat bread, atta bread", 250.0, 10.0, 43.0, 3.5, 27.0, "1 slice"),
        pc("Pav", "pav, pao, bun", 280.0, 8.5, 50.0, 5.0, 40.0, "1 pav"),

        // ---------- Rice ----------
        d("Rice (cooked)", "rice, chawal, chaawal, plain rice, steamed rice, bhaat, bhat, white rice, boiled rice, basmati rice", 130.0, 2.7, 28.2, 0.3, 180.0, "1 bowl"),
        d("Brown rice (cooked)", "brown rice", 123.0, 2.7, 25.6, 1.0, 180.0, "1 bowl"),
        d("Jeera rice", "jeera rice, zeera rice, cumin rice", 160.0, 3.0, 28.0, 4.0, 180.0, "1 bowl"),
        d("Veg pulao", "pulao, pulav, veg pulao, vegetable pulao, matar pulao", 150.0, 3.2, 25.0, 4.2, 200.0, "1 bowl"),
        d("Veg biryani", "veg biryani, biryani, vegetable biryani", 160.0, 3.5, 24.0, 5.5, 250.0, "1 plate"),
        d("Chicken biryani", "chicken biryani", 180.0, 9.0, 20.0, 7.0, 300.0, "1 plate"),
        d("Khichdi", "khichdi, khichri, khichadi, dal khichdi", 120.0, 4.5, 19.0, 3.0, 250.0, "1 bowl"),
        d("Curd rice", "curd rice, dahi chawal, dahi rice, thayir sadam", 125.0, 3.2, 19.0, 3.8, 200.0, "1 bowl"),
        d("Lemon rice", "lemon rice, nimbu rice", 165.0, 3.0, 27.0, 5.0, 200.0, "1 bowl"),
        d("Fried rice", "fried rice, veg fried rice", 165.0, 4.0, 26.0, 5.0, 250.0, "1 plate"),

        // ---------- Dals & curries ----------
        d("Dal (toor / arhar)", "dal, daal, dhal, dal tadka, daal tadka, arhar dal, toor dal, tuvar dal, yellow dal, plain dal, pili dal", 95.0, 5.0, 12.5, 2.7, 150.0, KATORI),
        d("Moong dal", "moong dal, mung dal, moong daal, green moong dal", 90.0, 5.5, 12.0, 2.3, 150.0, KATORI),
        d("Masoor dal", "masoor dal, masoor, red dal, lal dal, lentil soup", 95.0, 6.0, 13.0, 2.5, 150.0, KATORI),
        d("Chana dal", "chana dal, chane ki dal", 115.0, 6.0, 15.0, 3.5, 150.0, KATORI),
        d("Dal fry", "dal fry, daal fry", 110.0, 5.0, 12.5, 4.5, 150.0, KATORI),
        d("Dal makhani", "dal makhani, daal makhani, maa ki dal, kali dal, urad dal", 140.0, 5.0, 13.0, 7.5, 150.0, KATORI),
        d("Mixed dal", "mixed dal, panchmel dal, mix dal", 100.0, 5.5, 13.0, 3.0, 150.0, KATORI),
        d("Rajma", "rajma, rajmah, rajma masala, kidney beans", 120.0, 6.0, 16.0, 3.5, 150.0, KATORI),
        d("Chole", "chole, chhole, chana masala, chickpea curry, chana, chhole masala, safed chana", 140.0, 6.5, 18.0, 5.0, 150.0, KATORI),
        d("Kala chana", "kala chana, black chana, kale chane", 130.0, 7.0, 18.0, 3.5, 150.0, KATORI),
        d("Kadhi", "kadhi, kadi, kadhi pakora, punjabi kadhi", 90.0, 3.0, 8.0, 5.0, 150.0, KATORI),
        d("Sambar", "sambar, sambhar", 70.0, 3.0, 9.0, 2.5, 150.0, KATORI),
        d("Rasam", "rasam", 30.0, 1.0, 4.5, 1.0, 150.0, KATORI),
        d("Palak paneer", "palak paneer, saag paneer", 150.0, 7.0, 6.0, 11.0, 150.0, KATORI),
        d("Paneer butter masala", "paneer butter masala, butter paneer, paneer makhani, shahi paneer", 230.0, 8.0, 9.0, 18.0, 150.0, KATORI),
        d("Matar paneer", "matar paneer, mutter paneer, paneer matar", 160.0, 7.0, 9.0, 11.0, 150.0, KATORI),
        d("Kadai paneer", "kadai paneer, kadhai paneer, paneer masala", 190.0, 9.0, 7.0, 14.0, 150.0, KATORI),
        d("Paneer bhurji", "paneer bhurji", 220.0, 13.0, 5.0, 17.0, 150.0, KATORI),
        d("Chicken curry", "chicken curry, chicken, chicken gravy, chicken masala, murgh curry", 150.0, 14.0, 4.0, 9.0, 200.0, "1 bowl"),
        d("Butter chicken", "butter chicken, murgh makhani", 200.0, 13.0, 6.0, 14.0, 200.0, "1 bowl"),
        d("Chicken tikka", "chicken tikka, tandoori chicken", 150.0, 22.0, 3.0, 6.0, 150.0, "1 plate"),
        d("Egg curry", "egg curry, anda curry", 130.0, 7.0, 5.0, 9.0, 200.0, "1 bowl"),
        d("Fish curry", "fish curry, machli, fish", 120.0, 13.0, 4.0, 6.0, 200.0, "1 bowl"),
        d("Mutton curry", "mutton curry, mutton, goat curry, lamb curry", 190.0, 14.0, 4.0, 13.0, 200.0, "1 bowl"),
        d("Keema", "keema, kheema, mince curry", 200.0, 15.0, 5.0, 13.0, 150.0, KATORI),
        d("Soya chunks curry", "soya chunks, soya curry, soyabean curry, nutrela, soya", 120.0, 10.0, 8.0, 5.0, 150.0, KATORI),

        // ---------- Sabzi ----------
        d("Baingan sabzi", "baingan sabzi, baingan, baigan, brinjal sabzi, brinjal, eggplant sabzi, baingan aloo, aloo baingan", 85.0, 1.6, 7.5, 5.5, 150.0, KATORI),
        d("Baingan bharta", "baingan bharta, bharta, baigan bharta, baingan ka bharta", 90.0, 2.0, 8.0, 6.0, 150.0, KATORI),
        d("Gobhi sabzi", "gobhi sabzi, gobi sabzi, gobhi, gobi, cauliflower sabzi, cauliflower, phool gobhi, phool gobi", 80.0, 2.3, 7.0, 5.0, 150.0, KATORI),
        d("Aloo gobhi", "aloo gobhi, aloo gobi, alu gobi, gobhi aloo, gobi aloo", 105.0, 2.3, 12.0, 5.5, 150.0, KATORI),
        d("Aloo sabzi", "aloo sabzi, alu sabzi, aloo ki sabzi, potato sabzi, aloo, alu, aloo bhaji, jeera aloo, sukhi sabzi", 120.0, 2.0, 16.0, 5.5, 150.0, KATORI),
        d("Aloo matar", "aloo matar, matar aloo, aloo mutter", 115.0, 3.5, 15.0, 5.0, 150.0, KATORI),
        d("Bhindi sabzi", "bhindi, bhindi sabzi, bhindi masala, okra, ladyfinger, lady finger", 95.0, 2.0, 8.0, 6.5, 150.0, KATORI),
        d("Saag", "saag, sarson ka saag, palak sabzi, palak, spinach sabzi", 90.0, 3.0, 6.0, 6.0, 150.0, KATORI),
        d("Mix veg", "mix veg, mixed veg, mixed vegetable, mix vegetable, mix sabzi, sabzi, subzi, sabji", 90.0, 2.5, 9.0, 5.0, 150.0, KATORI),
        d("Lauki sabzi", "lauki, lauki sabzi, ghiya, ghia, bottle gourd, doodhi, dudhi", 55.0, 1.0, 6.0, 3.0, 150.0, KATORI),
        d("Tinda sabzi", "tinda, tinde, tinda sabzi", 55.0, 1.0, 6.0, 3.0, 150.0, KATORI),
        d("Tori sabzi", "tori, turai, torai, ridge gourd, tori sabzi", 55.0, 1.0, 6.0, 3.0, 150.0, KATORI),
        d("Cabbage sabzi", "patta gobhi, patta gobi, band gobhi, bandh gobi, cabbage sabzi, cabbage", 70.0, 1.6, 7.0, 4.5, 150.0, KATORI),
        d("Beans sabzi", "beans, beans sabzi, french beans", 75.0, 2.0, 7.0, 4.5, 150.0, KATORI),
        d("Shimla mirch sabzi", "shimla mirch, capsicum, capsicum sabzi", 80.0, 1.5, 7.0, 5.5, 150.0, KATORI),
        d("Karela sabzi", "karela, karele, bitter gourd", 90.0, 2.0, 8.0, 6.0, 150.0, KATORI),
        d("Methi aloo", "methi aloo, aloo methi, methi", 110.0, 2.5, 13.0, 5.5, 150.0, KATORI),
        d("Mushroom sabzi", "mushroom, mushroom sabzi, mushroom matar, mushroom masala", 90.0, 3.0, 6.0, 6.0, 150.0, KATORI),
        d("Arbi sabzi", "arbi, arvi, colocasia", 120.0, 2.0, 15.0, 6.0, 150.0, KATORI),
        d("Kaddu sabzi", "kaddu, kaddu sabzi, pumpkin, sitaphal, kashiphal", 70.0, 1.2, 9.0, 3.5, 150.0, KATORI),
        d("Gajar matar", "gajar matar, gajar, carrot sabzi", 80.0, 2.5, 9.0, 4.0, 150.0, KATORI),
        d("Pav bhaji (bhaji)", "pav bhaji, bhaji", 110.0, 2.5, 13.0, 5.5, 200.0, "1 bowl"),

        // ---------- Breakfast ----------
        d("Poha", "poha, kanda poha, aloo poha, pohe, chivda poha", 150.0, 3.0, 24.0, 4.8, 250.0, "1 plate"),
        d("Upma", "upma, rava upma, suji upma, uppittu", 140.0, 3.5, 20.0, 5.0, 200.0, "1 plate"),
        d("Daliya", "daliya, dalia, broken wheat, oats, oatmeal, porridge", 95.0, 3.5, 15.0, 2.2, 200.0, "1 bowl"),
        d("Sevaiyan", "sevaiyan, seviyan, vermicelli, semiya", 150.0, 3.5, 24.0, 4.5, 200.0, "1 bowl"),
        pc("Idli", "idli, idly, idlis", 135.0, 4.5, 28.0, 0.4, 40.0, "1 idli"),
        pc("Plain dosa", "dosa, plain dosa, sada dosa, dosai", 200.0, 4.5, 30.0, 6.5, 90.0, "1 dosa"),
        pc("Masala dosa", "masala dosa", 185.0, 4.0, 26.0, 7.5, 180.0, "1 dosa"),
        pc("Uttapam", "uttapam, uthappam, utappa", 170.0, 4.5, 26.0, 5.0, 120.0, "1 uttapam"),
        pc("Medu vada", "vada, medu vada, vadai", 300.0, 9.0, 30.0, 16.0, 40.0, "1 vada"),
        pc("Besan chilla", "chilla, cheela, besan chilla, besan cheela, pudla", 180.0, 8.0, 20.0, 7.5, 70.0, "1 chilla"),
        pc("Moong chilla", "moong chilla, moong dal chilla, pesarattu", 160.0, 9.0, 20.0, 5.0, 70.0, "1 chilla"),
        pc("Dhokla", "dhokla, khaman, khaman dhokla", 160.0, 6.0, 22.0, 5.0, 30.0, "1 piece"),
        pc("Veg sandwich", "sandwich, veg sandwich, vegetable sandwich, grilled sandwich", 220.0, 6.0, 30.0, 8.5, 120.0, "1 sandwich"),
        pc("Omelette (per egg)", "omelette, omelet, egg omelette, egg omelet, masala omelette", 180.0, 11.0, 1.5, 14.5, 55.0, "1 egg"),
        pc("Boiled egg", "boiled egg, egg, anda, ubla anda, hard boiled egg", 155.0, 12.6, 1.1, 10.6, 50.0, "1 egg"),
        pc("Egg bhurji (per egg)", "egg bhurji, anda bhurji, scrambled egg, scrambled eggs", 190.0, 11.0, 2.5, 15.0, 55.0, "1 egg"),
        pc("Maggi / instant noodles", "maggi, instant noodles, noodles, yippee", 440.0, 9.0, 62.0, 17.0, 70.0, "1 packet"),

        // ---------- Drinks & dairy ----------
        d("Chai (milk tea, sugar)", "chai, tea, milk tea, masala chai, adrak chai, cutting chai", 53.0, 2.0, 7.0, 2.0, 150.0, "1 cup"),
        d("Coffee (milk, sugar)", "coffee, milk coffee, filter coffee, cold coffee", 55.0, 2.3, 7.0, 2.0, 150.0, "1 cup"),
        d("Milk", "milk, doodh, glass of milk, full cream milk", 61.0, 3.2, 4.8, 3.3, 250.0, "1 glass"),
        d("Toned milk", "toned milk, double toned milk", 50.0, 3.1, 4.8, 1.5, 250.0, "1 glass"),
        d("Curd", "curd, dahi, yogurt, yoghurt, plain curd", 61.0, 3.5, 4.7, 3.3, 150.0, KATORI),
        d("Raita", "raita, boondi raita, cucumber raita", 60.0, 2.8, 5.0, 3.2, 150.0, KATORI),
        d("Sweet lassi", "lassi, sweet lassi, meethi lassi", 100.0, 3.0, 15.0, 3.0, 250.0, "1 glass"),
        d("Chaas", "chaas, chhach, chach, buttermilk, mattha, salted lassi", 25.0, 1.5, 2.0, 1.0, 250.0, "1 glass"),
        d("Paneer", "paneer, cottage cheese, raw paneer", 265.0, 18.3, 1.2, 20.8, 100.0, "100 g"),
        d("Nimbu pani", "nimbu pani, shikanji, lemonade, lemon water", 25.0, 0.1, 6.5, 0.0, 250.0, "1 glass"),
        d("Orange juice", "juice, orange juice, mosambi juice, fruit juice", 45.0, 0.7, 10.0, 0.2, 250.0, "1 glass"),

        // ---------- Snacks ----------
        pc("Samosa", "samosa, samosas, samose", 260.0, 4.5, 30.0, 14.0, 80.0, "1 samosa"),
        pc("Pakora", "pakora, pakoda, pakode, pakore, bhajiya, bhajji, onion pakora", 280.0, 6.0, 25.0, 17.0, 20.0, "1 pakora"),
        pc("Kachori", "kachori, kachauri", 380.0, 7.0, 40.0, 21.0, 60.0, "1 kachori"),
        d("Namkeen", "namkeen, bhujia, mixture, sev, aloo bhujia, chivda", 540.0, 14.0, 45.0, 34.0, 30.0, "1 handful"),
        pc("Biscuit", "biscuit, biscuits, marie, cookie, cookies", 440.0, 7.0, 75.0, 12.0, 7.0, "1 biscuit"),
        pc("Rusk", "rusk, toast rusk, cake rusk", 410.0, 12.0, 72.0, 7.0, 12.0, "1 rusk"),
        d("Roasted chana", "roasted chana, bhuna chana, chana jor", 370.0, 22.0, 58.0, 5.0, 30.0, "1 handful"),
        d("Roasted makhana", "makhana, roasted makhana, phool makhana, fox nuts", 400.0, 9.0, 70.0, 8.0, 20.0, "1 bowl"),
        d("Roasted peanuts", "roasted peanuts, moongphali, peanuts, groundnuts", 585.0, 24.0, 21.0, 50.0, 30.0, "1 handful"),
        d("Sprouts", "sprouts, sprouts salad, moong sprouts, ankurit moong", 100.0, 7.0, 15.0, 1.0, 150.0, KATORI),
        d("Coconut chutney", "chutney, coconut chutney, nariyal chutney, white chutney", 180.0, 3.0, 8.0, 15.0, 40.0, "2 spoons"),
        d("Green chutney", "green chutney, hari chutney, pudina chutney, dhaniya chutney, mint chutney", 60.0, 2.0, 8.0, 2.5, 15.0, "1 spoon"),
        d("Pickle (achar)", "pickle, achar, achaar, aachar, mango pickle", 180.0, 1.5, 6.0, 17.0, 10.0, "1 spoon"),
        d("Salad", "salad, green salad, kachumber, cucumber salad", 20.0, 1.0, 4.0, 0.2, 100.0, "1 plate"),
        pc("Papad", "papad, papadum, roasted papad", 370.0, 26.0, 60.0, 3.0, 12.0, "1 papad"),
        d("Chowmein", "chowmein, chow mein, hakka noodles", 170.0, 4.5, 25.0, 6.0, 200.0, "1 plate"),
        pc("Momo", "momo, momos, veg momos, dumplings", 180.0, 7.0, 27.0, 5.0, 30.0, "1 momo"),
        pc("Pizza slice", "pizza, pizza slice", 266.0, 11.0, 33.0, 10.0, 100.0, "1 slice"),
        pc("Burger", "burger, veg burger, aloo tikki burger", 250.0, 12.0, 30.0, 9.0, 150.0, "1 burger"),

        // ---------- Sweets ----------
        pc("Gulab jamun", "gulab jamun, gulabjamun", 325.0, 5.0, 50.0, 12.0, 40.0, "1 piece"),
        pc("Rasgulla", "rasgulla, rasgolla, rosogolla", 186.0, 4.0, 40.0, 1.7, 40.0, "1 piece"),
        pc("Jalebi", "jalebi, jilebi", 380.0, 2.0, 60.0, 15.0, 30.0, "1 piece"),
        pc("Besan ladoo", "ladoo, laddu, besan ladoo, besan laddu, motichoor ladoo", 450.0, 10.0, 50.0, 23.0, 35.0, "1 ladoo"),
        pc("Barfi", "barfi, burfi, kaju katli", 380.0, 8.0, 50.0, 16.0, 30.0, "1 piece"),
        d("Kheer", "kheer, payasam, rice kheer", 140.0, 4.0, 20.0, 5.0, 150.0, KATORI),
        d("Suji halwa", "halwa, suji halwa, sooji halwa, sheera", 330.0, 4.0, 45.0, 15.0, 100.0, KATORI),
        d("Gajar halwa", "gajar halwa, gajar ka halwa, carrot halwa", 250.0, 5.0, 30.0, 12.0, 100.0, KATORI),
        d("Ice cream", "ice cream, icecream, kulfi", 207.0, 3.5, 24.0, 11.0, 70.0, "1 scoop"),

        // ---------- Fruit ----------
        pc("Banana", "banana, kela, bananas", 89.0, 1.1, 22.8, 0.3, 118.0, "1 banana"),
        pc("Apple", "apple, seb, apples", 52.0, 0.3, 13.8, 0.2, 180.0, "1 apple"),
        pc("Mango", "mango, aam, mangoes", 60.0, 0.8, 15.0, 0.4, 200.0, "1 mango"),
        pc("Orange", "orange, santra, kinnow, oranges", 47.0, 0.9, 11.8, 0.1, 130.0, "1 orange"),
        pc("Guava", "guava, amrood, amrud", 68.0, 2.6, 14.3, 1.0, 100.0, "1 guava"),
        pc("Chikoo", "chikoo, chiku, sapota", 83.0, 0.4, 20.0, 1.1, 100.0, "1 chikoo"),
        d("Papaya", "papaya, papita", 43.0, 0.5, 10.8, 0.3, 150.0, "1 bowl"),
        d("Watermelon", "watermelon, tarbooz, tarbuj", 30.0, 0.6, 7.6, 0.2, 280.0, "1 bowl"),
        d("Grapes", "grapes, angoor", 69.0, 0.7, 18.1, 0.2, 100.0, "1 bowl"),
        d("Pomegranate", "pomegranate, anar", 83.0, 1.7, 18.7, 1.2, 150.0, "1 bowl"),
    )
}
