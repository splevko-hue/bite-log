package com.example.bitelog

import com.example.bitelog.data.db.entities.Product

/**
 * Average nutrition values per 100g for common restaurant & takeaway foods.
 * Numbers are intentionally approximate — portion sizes and recipes vary widely.
 */
object RestaurantPresets {

    private fun p(
        name: String,
        cal: Double,
        prot: Double,
        fat: Double,
        satFat: Double,
        carbs: Double,
        sugar: Double,
        fiber: Double
    ) = Product(
        id = 0,
        name = name,
        category = "restaurant",
        caloriesPer100g = cal,
        proteinPer100g = prot,
        fatPer100g = fat,
        saturatedFatPer100g = satFat,
        carbsPer100g = carbs,
        sugarPer100g = sugar,
        fiberPer100g = fiber
    )

    val all = listOf(
        // ── Burgers ──────────────────────────────────────────────────────────
        p("Big Mac (generic)",        257.0, 12.0, 13.0,  5.0, 24.0,  5.0, 1.5),
        p("Cheeseburger",             263.0, 14.0, 12.0,  4.5, 26.0,  5.5, 1.2),
        p("Double Cheeseburger",      294.0, 17.0, 16.0,  7.0, 24.0,  5.0, 1.3),
        p("Chicken Burger",           244.0, 14.0, 11.0,  2.5, 23.0,  4.5, 1.4),
        p("Veggie Burger",            198.0,  9.0,  7.0,  1.5, 25.0,  4.0, 3.2),
        p("Fish Burger",              238.0, 12.0, 11.0,  2.0, 24.0,  4.5, 1.5),

        // ── Pizza (per 100g of whole pizza) ──────────────────────────────────
        p("Margherita Pizza",         266.0, 11.0, 10.0,  4.5, 33.0,  3.5, 2.2),
        p("Pepperoni Pizza",          289.0, 13.0, 13.0,  5.5, 31.0,  3.0, 2.1),
        p("4 Cheese Pizza",           305.0, 14.0, 14.0,  7.0, 30.0,  2.5, 2.0),
        p("Veggie Pizza",             258.0, 10.0,  9.0,  3.5, 34.0,  4.5, 3.0),
        p("BBQ Chicken Pizza",        278.0, 14.0, 11.0,  4.0, 32.0,  6.0, 2.0),
        p("Hawaiian Pizza",           270.0, 12.0, 10.0,  4.0, 32.0,  5.0, 2.0),

        // ── Pasta ─────────────────────────────────────────────────────────────
        p("Spaghetti Carbonara",      282.0, 14.0, 13.0,  5.5, 29.0,  1.5, 1.8),
        p("Spaghetti Bolognese",      148.0, 11.0,  5.0,  2.0, 15.0,  3.0, 2.0),
        p("Penne Arrabiata",          128.0,  4.0,  3.0,  0.5, 22.0,  3.5, 2.2),
        p("Pasta Alfredo",            219.0,  8.0, 12.0,  7.0, 21.0,  1.0, 1.0),
        p("Lasagna",                  153.0, 10.0,  6.0,  3.0, 15.0,  3.5, 1.5),
        p("Pasta Primavera",          135.0,  5.0,  4.0,  1.0, 20.0,  3.0, 2.5),

        // ── Sushi ─────────────────────────────────────────────────────────────
        p("California Roll",          146.0,  6.0,  3.0,  0.5, 24.0,  2.0, 1.0),
        p("Salmon Nigiri",            157.0,  9.0,  5.0,  1.0, 20.0,  1.0, 0.0),
        p("Tuna Roll",                138.0,  8.0,  2.0,  0.5, 22.0,  1.5, 1.0),
        p("Cucumber Roll",             78.0,  2.0,  0.0,  0.0, 17.0,  1.5, 1.0),
        p("Salmon Sashimi",           127.0, 20.0,  5.0,  1.0,  0.0,  0.0, 0.0),
        p("Prawn Tempura Roll",       175.0,  7.0,  6.0,  1.0, 24.0,  2.0, 1.0),

        // ── Sandwiches & Wraps ────────────────────────────────────────────────
        p("Club Sandwich",            241.0, 14.0, 11.0,  3.0, 24.0,  4.0, 2.0),
        p("BLT Sandwich",             258.0, 12.0, 14.0,  3.5, 23.0,  3.5, 2.0),
        p("Chicken Caesar Wrap",      218.0, 14.0,  9.0,  2.5, 22.0,  3.0, 2.2),
        p("Tuna Sandwich",            195.0, 13.0,  7.0,  1.5, 20.0,  3.0, 2.0),
        p("Veggie Wrap",              178.0,  6.0,  5.0,  1.0, 26.0,  4.5, 3.5),
        p("Ham & Cheese Sandwich",    245.0, 13.0, 11.0,  4.0, 24.0,  3.5, 1.5),

        // ── Fast Food Sides ───────────────────────────────────────────────────
        p("French Fries",             312.0,  3.4, 15.0,  2.0, 41.0,  0.5, 3.0),
        p("Onion Rings",              317.0,  4.0, 16.0,  2.5, 38.0,  3.5, 2.5),
        p("Chicken Nuggets",          296.0, 17.0, 17.0,  3.0, 17.0,  1.0, 1.0),
        p("Hot Dog with Bun",         271.0, 11.0, 15.0,  6.0, 24.0,  4.0, 1.0),
        p("Chicken Wings (fried)",    285.0, 27.0, 19.0,  5.0,  0.0,  0.0, 0.0),
        p("Mozzarella Sticks",        310.0, 15.0, 18.0,  8.0, 23.0,  2.0, 1.0),

        // ── Mexican ───────────────────────────────────────────────────────────
        p("Chicken Burrito",          163.0, 10.0,  5.0,  1.5, 20.0,  2.5, 2.5),
        p("Beef Taco",                198.0, 11.0, 10.0,  3.5, 18.0,  2.0, 2.0),
        p("Chicken Quesadilla",       341.0, 16.0, 18.0,  7.0, 29.0,  2.0, 2.0),
        p("Nachos with Cheese",       388.0,  9.0, 20.0,  7.0, 44.0,  3.0, 3.0),
        p("Guacamole",                157.0,  2.0, 15.0,  2.0,  8.0,  0.5, 5.0),

        // ── Asian ─────────────────────────────────────────────────────────────
        p("Fried Rice",               163.0,  4.0,  5.0,  1.0, 26.0,  1.5, 1.0),
        p("Pad Thai",                 183.0,  9.0,  7.0,  1.5, 22.0,  5.0, 2.0),
        p("Spring Roll (fried)",      229.0,  5.0, 11.0,  2.0, 28.0,  2.5, 1.5),
        p("Sweet & Sour Chicken",     185.0, 12.0,  7.0,  1.5, 19.0, 10.0, 1.0),
        p("Ramen (broth + noodles)",   75.0,  4.0,  2.0,  0.5, 10.0,  1.0, 1.0),
        p("Fried Dumplings",          218.0,  9.0, 10.0,  2.5, 24.0,  2.0, 1.0),
        p("Dim Sum Har Gow",           74.0,  5.0,  2.0,  0.5, 10.0,  0.5, 0.0),

        // ── Indian ────────────────────────────────────────────────────────────
        p("Chicken Tikka Masala",     131.0, 12.0,  7.0,  3.0,  5.0,  3.5, 1.0),
        p("Butter Chicken",           124.0, 11.0,  7.0,  3.5,  5.0,  3.0, 0.5),
        p("Chicken Biryani",          169.0, 10.0,  6.0,  2.0, 20.0,  2.0, 1.0),
        p("Naan Bread",               290.0,  9.0,  5.0,  1.0, 52.0,  3.0, 2.0),
        p("Palak Paneer",             100.0,  6.0,  6.0,  3.5,  6.0,  2.0, 2.0),
        p("Dal Tadka",                 92.0,  5.0,  3.0,  0.5, 12.0,  2.0, 3.0),

        // ── Kebab / Shawarma ──────────────────────────────────────────────────
        p("Chicken Shawarma",         222.0, 17.0, 12.0,  3.0, 12.0,  3.0, 1.0),
        p("Doner Kebab",              249.0, 16.0, 13.0,  5.5, 17.0,  4.0, 2.0),
        p("Falafel",                  333.0, 13.0, 17.0,  2.0, 31.0,  1.5, 5.0),
        p("Shish Kebab (chicken)",    165.0, 22.0,  7.0,  2.0,  2.0,  1.0, 0.5),

        // ── Salads ────────────────────────────────────────────────────────────
        p("Caesar Salad",             150.0,  7.0, 11.0,  2.5,  7.0,  2.5, 2.0),
        p("Greek Salad",               83.0,  3.0,  6.0,  2.5,  6.0,  4.0, 2.0),
        p("Nicoise Salad",            100.0,  8.0,  5.0,  1.0,  6.0,  3.0, 2.0),
        p("Coleslaw",                 150.0,  1.0, 11.0,  1.0, 12.0,  8.0, 1.5)
    )
}
