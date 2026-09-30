package com.example.bitelog.utils

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

data class ScannedNutrition(
    val calories: Double?,
    val protein: Double?,
    val fat: Double?,
    val saturatedFat: Double?,
    val carbs: Double?,
    val sugar: Double?,
    val fiber: Double?
) {
    val hasAnyValue get() =
        calories != null || protein != null || fat != null || saturatedFat != null ||
        carbs != null || sugar != null || fiber != null
}

object NutritionLabelScanner {

    fun scan(
        bitmap: Bitmap,
        onResult: (ScannedNutrition) -> Unit,
        onError: () -> Unit
    ) {
        val image = InputImage.fromBitmap(bitmap, 0)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                android.util.Log.d("NutritionScanner", "=== OCR RAW TEXT ===\n${visionText.text}\n===================")
                onResult(parseNutritionText(visionText.text))
            }
            .addOnFailureListener { onError() }
    }

    // ── Parsing ───────────────────────────────────────────────────────────────

    private fun parseNutritionText(rawText: String): ScannedNutrition {
        // Normalize European comma-decimal → dot  ("21,1 g" → "21.1 g")
        val text = rawText.replace(Regex("""(\d),(\d)"""), "$1.$2")

        return ScannedNutrition(
            calories     = extractCalories(text),
            fat          = extractFat(text),
            saturatedFat = extractSaturatedFat(text),
            carbs        = extractCarbs(text),
            sugar        = extractSugar(text),
            fiber        = extractFiber(text),
            protein      = extractProtein(text)
        )
    }

    // ── Calories ──────────────────────────────────────────────────────────────

    private fun extractCalories(text: String): Double? {
        // European: "345 kJ/82 kcal", "1663 kJ / 401 kcal", "1188kJ/286kcal"
        Regex("""(?iu)\d+\s*kJ\s*/\s*(\d+)\s*kcal""").find(text)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.let { return it }
        // English: "Calories: 250" or "Calories 250"
        Regex("""(?iu)calor(?:ias?|ies?)\s*:?\s*(\d+)""").find(text)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.let { return it }
        // Fallback: any kcal value
        Regex("""(?iu)(\d+)\s*kcal""").find(text)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.let { return it }
        return null
    }

    // ── Fat ───────────────────────────────────────────────────────────────────
    // ES/PT: Grasas, Lípidos, Lipidos
    // FR:    Matières grasses, Lipides
    // EN:    Fat, Total Fat
    // DE:    Fett
    // IT:    Grassi, Lipidi

    private fun extractFat(text: String): Double? = findFirstValue(text, listOf(
        """(?iu)L[íi]pidos?""",           // ES/PT — matches after "Grasas / Lípidos"
        """(?iu)Grasas?\b""",             // ES — standalone
        """(?iu)Matières\s+grasses?""",   // FR
        """(?iu)Lipides?\b""",            // FR alternate
        """(?iu)(?:Total\s+)?Fats?\b""",  // EN
        """(?iu)Fett\b""",                // DE
        """(?iu)Grassi\b""",              // IT
        """(?iu)Lipidi\b"""               // IT
    ))

    // ── Saturated Fat ─────────────────────────────────────────────────────────
    // ES/PT: Ácidos grasos saturados / de las cuales: ácidos grasos saturados
    // FR:    Acides gras saturés / dont acides gras saturés
    // EN:    Saturated Fat / of which saturates
    // DE:    Gesättigte Fettsäuren / davon gesättigte Fettsäuren
    // IT:    Acidi grassi saturi / di cui acidi grassi saturi

    private fun extractSaturatedFat(text: String): Double? = findFirstValue(text, listOf(
        // Long forms first (most specific → least ambiguous)
        """(?iu)[aá]cidos?\s+grasos?\s+saturados?""",        // ES/PT
        """(?iu)acides?\s+gras\s+satur[eé]s?""",             // FR
        """(?iu)saturated\s+fat""",                           // EN
        """(?iu)ges[äa]ttigte\s+fetts[äa]uren?""",           // DE
        """(?iu)acidi\s+grassi\s+saturi""",                   // IT
        // "of which" sub-entry context (very common on EU labels)
        """(?iu)de\s+l[ao]s?\s+cuales?[^a-z]*satur""",       // ES: "de las cuales: satur..."
        """(?iu)dont\s+acides?\s+gras""",                     // FR: "dont acides gras"
        """(?iu)of\s+which\s+saturat""",                      // EN: "of which saturates"
        """(?iu)davon\s+ges[äa]ttigte""",                     // DE: "davon gesättigte"
        """(?iu)di\s+cui\s+acidi""",                          // IT: "di cui acidi"
        // Short fallbacks
        """(?iu)saturados?""",                                // ES/PT short
        """(?iu)satur[eé]s?"""                                // FR/EN short
    ))

    // ── Carbohydrates ─────────────────────────────────────────────────────────
    // ES/PT: Hidratos de carbono, Carbohidratos, Glúcidos
    // FR:    Glucides
    // EN:    Carbohydrates
    // DE:    Kohlenhydrate
    // IT:    Carboidrati

    private fun extractCarbs(text: String): Double? = findFirstValue(text, listOf(
        """(?iu)hidratos?\s+de\s+carbono?""",    // ES/PT long form
        """(?iu)carbohidratos?""",               // ES/MX common alternative
        """(?iu)carboidratos?""",                // PT alternative
        """(?iu)gl[úu]cidos?""",                 // ES/PT alt
        """(?iu)glucides?""",                    // FR
        """(?iu)(?:total\s+)?carbohydrates?""",  // EN
        """(?iu)kohlenhydrate""",                // DE
        """(?iu)carboidrati"""                   // IT
    ))

    // ── Sugar ─────────────────────────────────────────────────────────────────
    // ES/PT: Azúcares, Açúcares
    // FR:    Sucres / dont sucres
    // EN:    of which sugars / Sugars
    // DE:    Zucker / davon Zucker
    // IT:    di cui zuccheri / Zuccheri

    private fun extractSugar(text: String): Double? = findFirstValue(text, listOf(
        """(?iu)az[úu]cares?""",               // ES/PT
        """(?iu)a[çc][úu]cares?""",            // PT alternate
        """(?iu)de\s+l[ao]s?\s+cuales?[^a-z]*az[úu]c""",  // ES sub-entry
        """(?iu)dont\s+sucres?""",             // FR sub-entry
        """(?iu)sucres?""",                    // FR
        """(?iu)of\s+which\s+sugars?""",       // EN sub-entry
        """(?iu)sugars?""",                    // EN
        """(?iu)davon\s+zucker""",             // DE sub-entry
        """(?iu)zucker""",                     // DE
        """(?iu)di\s+cui\s+zuccheri""",        // IT sub-entry
        """(?iu)zuccheri"""                    // IT
    ))

    // ── Fiber ─────────────────────────────────────────────────────────────────
    // ES/PT: Fibra alimentaria, Fibra
    // FR:    Fibres alimentaires, Fibres
    // EN:    Dietary Fiber/Fibre
    // DE:    Ballaststoffe
    // IT:    Fibre alimentari

    private fun extractFiber(text: String): Double? = findFirstValue(text, listOf(
        """(?iu)fibra\s+alimentaria?""",          // ES/PT long form
        """(?iu)fibres?\s+alimentaires?""",       // FR long form
        """(?iu)fibre\s+alimentari""",            // IT long form
        """(?iu)dietary\s+fib(?:er|re)""",        // EN
        """(?iu)ballaststoffe""",                 // DE
        """(?iu)fibra""",                         // ES/PT short
        """(?iu)fibres?"""                        // FR/EN short
    ))

    // ── Protein ───────────────────────────────────────────────────────────────
    // ES/PT: Proteínas, Proteinas
    // FR:    Protéines, Protéine
    // EN:    Protein
    // DE:    Eiweiß, Protein
    // IT:    Proteine

    private fun extractProtein(text: String): Double? = findFirstValue(text, listOf(
        """(?iu)prote[íi]nas?""",   // ES/PT
        """(?iu)prot[ée]ines?""",   // FR/IT
        """(?iu)proteins?""",       // EN/DE
        """(?iu)eiwei[ßs]"""        // DE
    ))

    // ── Core extraction helper ────────────────────────────────────────────────

    /**
     * Tries each [keywordPatterns] in order and returns the numeric value
     * (grams) that appears after the first keyword that matches.
     *
     * Uses (?iu) flags throughout for full Unicode case-insensitive matching
     * (plain (?i) only folds ASCII — accented chars like á, é, í require (?iu)).
     *
     * Handles layouts:
     *   SAME LINE:  "Grasas / Lípidos  29.0 g"
     *   NEXT LINE:  "Lípidos\n51g"
     *   2 LINES:    "de las cuales:\n  ácidos grasos saturados\n13 g"
     *
     * Also handles:
     *   • "<0.1 g" (less-than prefix)
     *   • "0 g"   (zero values)
     *   • "10g"   (no space before g)
     *   • "12,5 g" (European decimal — already normalised upstream)
     */
    private fun findFirstValue(text: String, keywordPatterns: List<String>): Double? {
        val lines = text.lines()
        for (pattern in keywordPatterns) {
            val keywordRegex = Regex(pattern)
            val valueRegex = Regex("""<?(\d+[.,]?\d*)\s*[gG]\b""")

            // 1. Value on the SAME LINE as the keyword
            Regex("""$pattern[^\n\d<]*<?([\d.,]+)\s*[gG]\b""")
                .find(text)?.groupValues?.get(1)
                ?.replace(',', '.')?.toDoubleOrNull()?.let { return it }

            // 2. Value on NEXT 1-2 LINES (column-layout or sub-entry labels)
            for (i in lines.indices) {
                if (keywordRegex.containsMatchIn(lines[i])) {
                    for (j in (i + 1)..(i + 2).coerceAtMost(lines.lastIndex)) {
                        valueRegex.find(lines[j].trimStart())
                            ?.groupValues?.get(1)
                            ?.replace(',', '.')?.toDoubleOrNull()?.let { return it }
                    }
                    break
                }
            }
        }
        return null
    }
}
