package app.pizza.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Motore di calcolo Pizza, porting 1:1 da assets/pizza-math.js della PWA
 * (repo chrisquire80/pizza v1.7.3). Nessuna formula nuova: stessi clamp,
 * stessi arrotondamenti (Math.round JS = floor(x+0.5), vedi jsRound).
 */
object PizzaMath {

    // Math.round di JS arrotonda .5 verso +infinito; roundToInt di Kotlin verso pari.
    private fun jsRound(v: Double): Int = kotlin.math.floor(v + 0.5).toInt()
    private fun round1(v: Double) = jsRound(v * 10) / 10.0
    private fun round2(v: Double) = jsRound(v * 100) / 100.0
    private fun clamp(v: Double, lo: Double, hi: Double): Double =
        if (!v.isFinite()) lo else max(lo, min(hi, v))

    enum class PrefType { DIRECT, BIGA, POOLISH }

    data class DoughInput(
        val balls: Int = 4, val ballWeight: Int = 265, val hydration: Double = 65.0,
        val saltPct: Double = 2.8, val oilPct: Double = 0.0,
        val taHours: Double = 6.0, val tcHours: Double = 18.0, val ambientC: Double = 21.0,
        val prefType: PrefType = PrefType.DIRECT, val prefPct: Double = 40.0,
        val flour1Name: String = "Tipo 00", val flour1W: Int = 280, val flour1Pct: Int = 100,
        val flour2Name: String = "Tipo 1", val flour2W: Int = 260
    )

    data class Blend(val f1Name: String, val f1Pct: Int, val f1G: Int, val f1W: Int,
                     val f2Name: String, val f2Pct: Int, val f2G: Int, val f2W: Int, val avgW: Int)

    data class Preferment(val type: PrefType, val pct: Double, val flour: Int, val water: Int,
                          val freshYeastG: Double, val dryYeastG: Double,
                          val closeFlour: Int, val closeWater: Int,
                          val closeFreshYeastG: Double, val closeDryYeastG: Double)

    data class Dough(
        val balls: Int, val ballWeight: Int, val totalWeight: Int,
        val hydration: Double, val saltPct: Double, val oilPct: Double,
        val taHours: Double, val tcHours: Double, val totalHours: Double, val ambientC: Double,
        val flour: Int, val water: Int, val salt: Double, val oil: Double,
        val freshYeastG: Double, val lsaYeastG: Double, val lsiYeastG: Double, val dryYeastG: Double,
        val freshYeastPct: Double, val blend: Blend, val preferment: Preferment?,
        val recommendedW: String
    )

    fun calculateDough(p: DoughInput = DoughInput()): Dough {
        val balls = jsRound(clamp(p.balls.toDouble(), 1.0, 30.0))
        val ballWeight = jsRound(clamp(p.ballWeight.toDouble(), 160.0, 1500.0))
        val hydration = clamp(p.hydration, 50.0, 95.0)
        val saltPct = clamp(p.saltPct, 1.5, 4.0)
        val oilPct = clamp(p.oilPct, 0.0, 8.0)
        val taHours = clamp(p.taHours, 1.0, 48.0)
        val tcHours = clamp(p.tcHours, 0.0, 96.0)
        val ambientC = round1(clamp(p.ambientC, 14.0, 34.0))
        val prefPct = if (p.prefType == PrefType.DIRECT) 0.0 else clamp(p.prefPct, 20.0, 100.0)

        val totalWeight = balls * ballWeight
        val factor = 1 + hydration / 100 + saltPct / 100 + oilPct / 100
        val flour = jsRound(totalWeight / factor)
        val water = jsRound(flour * hydration / 100)
        val salt = round1(flour * saltPct / 100)
        val oil = round1(flour * oilPct / 100)

        // Modello lievito calibrato su PizzApp: LSA = 40% LBF, LSI = 33.3% LBF
        val effHours = taHours + tcHours * 0.14
        val tempFactor = 1.14.pow(20 - ambientC)
        val freshYeastPct = clamp(0.39 * (10 / max(2.0, effHours)) * tempFactor, 0.05, 2.5)
        val freshYeastG = round2(flour * freshYeastPct / 100)
        val lsaYeastG = round2(freshYeastG * 0.40)
        val lsiYeastG = round2(freshYeastG / 3)

        val f1Pct = jsRound(clamp(p.flour1Pct.toDouble(), 10.0, 100.0))
        val f2Pct = 100 - f1Pct
        val f1G = jsRound(flour * f1Pct / 100.0)
        val f1W = jsRound(clamp(p.flour1W.toDouble(), 160.0, 420.0))
        val f2W = jsRound(clamp(p.flour2W.toDouble(), 160.0, 420.0))
        val blend = Blend(p.flour1Name, f1Pct, f1G, f1W, p.flour2Name, f2Pct, flour - f1G, f2W,
            jsRound((f1W * f1Pct + f2W * f2Pct) / 100.0))

        var preferment: Preferment? = null
        if (p.prefType != PrefType.DIRECT) {
            val pfFlour = jsRound(flour * prefPct / 100)
            val pfHydro = if (p.prefType == PrefType.BIGA) 0.45 else 1.0
            val pfWater = min(water, jsRound(pfFlour * pfHydro))
            val pfFresh = if (p.prefType == PrefType.BIGA) round2(pfFlour * 0.01)
                          else round2(max(0.5, freshYeastG))
            val closeYeast = if (p.prefType == PrefType.BIGA)
                round2(max(0.0, freshYeastG - pfFresh * 0.25)) else 0.0
            preferment = Preferment(p.prefType, prefPct, pfFlour, pfWater, pfFresh,
                round2(pfFresh / 3), flour - pfFlour, water - pfWater, closeYeast, round2(closeYeast / 3))
        }

        val totalHours = taHours + tcHours
        val recommendedW = when {
            totalHours >= 48 -> "300–340 W"; totalHours >= 24 -> "270–310 W"; else -> "230–270 W"
        }
        return Dough(balls, ballWeight, totalWeight, hydration, saltPct, oilPct, taHours, tcHours,
            totalHours, ambientC, flour, water, salt, oil, freshYeastG, lsaYeastG, lsiYeastG,
            lsiYeastG, round2(freshYeastPct), blend, preferment, recommendedW)
    }

    data class WaterTemp(val targetC: Double, val ambientC: Double, val flourC: Double,
                         val frictionC: Double, val waterC: Double, val iceG: Int, val advice: String)

    /** T_acqua = 3*T_chiusura - T_ambiente - T_farina - attrito (9 planetaria, 3 a mano). */
    fun calculateWaterTemp(targetC: Double = 24.0, ambientC: Double = 21.0, flourC: Double? = null,
                           mixer: Boolean = true, frictionC: Double? = null, waterG: Double = 450.0): WaterTemp {
        val target = clamp(targetC, 20.0, 27.0)
        val ambient = clamp(ambientC, 12.0, 35.0)
        val flour = clamp(flourC ?: ambient, 12.0, 35.0)
        val friction = frictionC?.let { clamp(it, 0.0, 18.0) } ?: if (mixer) 9.0 else 3.0
        val water = clamp(waterG, 50.0, 10000.0)
        val waterC = round1(target * 3 - ambient - flour - friction)
        var iceG = 0
        val advice = when {
            waterC <= 4 -> { iceG = jsRound(water * clamp((15 - waterC) / 95, 0.1, 0.45))
                "Acqua molto fredda: usa $iceG g di ghiaccio tritato + ${jsRound(water) - iceG} g di acqua fredda di frigo." }
            waterC <= 10 -> "Usa acqua fredda direttamente dal frigorifero (4–8 °C)."
            waterC <= 18 -> "Acqua fresca di rubinetto (eventualmente 15 min in frigo)."
            waterC <= 26 -> "Acqua a temperatura ambiente."
            else -> "Acqua tiepida (non superare mai i 35 °C per non danneggiare il lievito)."
        }
        return WaterTemp(target, ambient, flour, friction, waterC, iceG, advice)
    }

    fun calculateTegliaWeight(widthCm: Double = 40.0, depthCm: Double = 30.0, density: Double = 0.65): Int =
        jsRound(clamp(widthCm, 15.0, 70.0) * clamp(depthCm, 15.0, 70.0) * clamp(density, 0.45, 0.9) / 5) * 5

    fun calculatePalaWeight(lengthCm: Double = 35.0, widthCm: Double = 22.0, density: Double = 0.55): Int =
        jsRound(clamp(lengthCm, 20.0, 65.0) * clamp(widthCm, 14.0, 40.0) * clamp(density, 0.4, 0.8) / 5) * 5

    data class Flour(val id: String, val name: String, val type: String, val w: Int, val protein: Double,
                     val glutenFree: Boolean = false, val minHydro: Double? = null,
                     val recHydro: Double? = null, val maxHydro: Double, val maxHours: Double,
                     val oilRec: Double? = null, val notes: String? = null)

    val FLOUR_CATALOG = listOf(
        Flour("caputo_fioreglut", "Caputo Fioreglut (Senza Glutine)", "GF", 240, 1.0, true, 76.0, 80.0, 88.0, 24.0, 3.0,
            "Senza glutine: idratazione consigliata 78–85% + 3% olio EVO. Nessuna incordatura o pieghe classiche: mescola bene e lascia riposare."),
        Flour("royalfibra_gf", "Royalfibra (Senza Glutine)", "GF", 240, 3.5, true, 74.0, 78.0, 86.0, 24.0, 2.5,
            "Senza glutine ad alto contenuto di fibre: idratazione consigliata 75–82% + 2,5% olio EVO. Ottima tenuta sia tonda che in teglia."),
        Flour("caputo_pizzeria", "Caputo Pizzeria (Blu)", "00", 270, 12.5, maxHydro = 68.0, maxHours = 36.0),
        Flour("caputo_cuoco", "Caputo Cuoco (Rossa)", "00", 310, 13.0, maxHydro = 72.0, maxHours = 72.0),
        Flour("caputo_nuvola", "Caputo Nuvola", "0", 275, 12.5, maxHydro = 72.0, maxHours = 36.0),
        Flour("caputo_nuvola_super", "Caputo Nuvola Super", "0", 330, 13.5, maxHydro = 78.0, maxHours = 72.0),
        Flour("petra_5037", "Petra 5037 Napoletana", "00", 280, 12.8, maxHydro = 68.0, maxHours = 36.0),
        Flour("petra_3", "Petra 3", "1", 310, 13.5, maxHydro = 75.0, maxHours = 72.0),
        Flour("petra_0102", "Petra 0102 HP", "1", 320, 14.0, maxHydro = 78.0, maxHours = 72.0),
        Flour("dg_napoletana", "Dallagiovanna LaNapoletana", "00", 300, 13.0, maxHydro = 70.0, maxHours = 48.0),
        Flour("dg_uniqua_blu", "Dallagiovanna Uniqua Blu", "1", 300, 13.2, maxHydro = 75.0, maxHours = 48.0),
        Flour("casillo_w320", "Molino Casillo W320", "00", 320, 13.2, maxHydro = 74.0, maxHours = 72.0)
    )

    fun checkFlourFit(flourId: String, dough: Dough): String? {
        val f = FLOUR_CATALOG.find { it.id == flourId } ?: return null
        val issues = mutableListOf<String>()
        fun num(v: Double) = if (v == v.toInt().toDouble()) v.toInt().toString() else v.toString()
        if (f.minHydro != null && dough.hydration < f.minHydro)
            issues += "Idratazione ${num(dough.hydration)}% troppo bassa per ${f.name} (consigliata ${num(f.minHydro)}–${num(f.maxHydro)}%)."
        if (dough.hydration > f.maxHydro)
            issues += "Idratazione ${num(dough.hydration)}% oltre il limite consigliato per ${f.name} (max ~${num(f.maxHydro)}%)."
        if (dough.totalHours > f.maxHours)
            issues += "Maturazione ${num(dough.totalHours)}h lunga per ${f.name} (ideale fino a ${num(f.maxHours)}h)."
        return if (issues.isEmpty()) null else issues.joinToString(" ")
    }

    data class Preset(val id: String, val name: String, val sub: String, val input: DoughInput,
                      val flour1Id: String? = null, val preheatMin: Int, val bakeTempC: Int, val bakeSec: Int)

    val PRESETS = listOf(
        Preset("stg24", "Napoletana STG 24h", "63% idro · 260g · 6h TA + 18h frigo",
            DoughInput(4, 260, 63.0, 2.8, 0.0, 6.0, 18.0, 21.0, flour1Name = "Tipo 00 W280", flour1W = 280, flour2Name = "Tipo 1", flour2W = 260), preheatMin = 45, bakeTempC = 450, bakeSec = 80),
        Preset("contemp48", "Contemporanea 48h", "70% idro · 270g · 8h TA + 40h frigo",
            DoughInput(4, 270, 70.0, 2.7, 0.0, 8.0, 40.0, 21.0, flour1Name = "Tipo 00 W320", flour1W = 320, flour1Pct = 85, flour2Name = "Tipo 1 W280", flour2W = 280), preheatMin = 45, bakeTempC = 450, bakeSec = 90),
        Preset("veloce8", "In giornata 8h", "62% idro · 260g · 8h tutta a TA",
            DoughInput(4, 260, 62.0, 2.8, 0.0, 8.0, 0.0, 22.0, flour1Name = "Tipo 00 W240", flour1W = 240, flour2Name = "Tipo 1", flour2W = 260), preheatMin = 40, bakeTempC = 450, bakeSec = 75),
        Preset("biga48", "Contemporanea Biga 48h", "72% idro · Biga 40% · cornicione alto",
            DoughInput(4, 275, 72.0, 2.6, 0.0, 6.0, 42.0, 21.0, PrefType.BIGA, 40.0, "Tipo 00 W340", 340, 90, "Tipo 1 W280", 280), preheatMin = 45, bakeTempC = 450, bakeSec = 90),
        Preset("poolish24", "Contemporanea Poolish 24h", "70% idro · Poolish 40% · scioglievole",
            DoughInput(4, 270, 70.0, 2.7, 0.0, 6.0, 18.0, 21.0, PrefType.POOLISH, 40.0, "Tipo 00 W300", 300, 100, "Tipo 1", 260), preheatMin = 45, bakeTempC = 450, bakeSec = 85),
        Preset("gf24", "Senza Glutine (Fioreglut)", "80% idro · 3% olio · 4h TA + 16h frigo",
            DoughInput(4, 260, 80.0, 2.5, 3.0, 4.0, 16.0, 21.0, flour1Name = "Caputo Fioreglut (Senza Glutine)", flour1W = 240, flour2Name = "Royalfibra (Senza Glutine)", flour2W = 240),
            flour1Id = "caputo_fioreglut", preheatMin = 45, bakeTempC = 430, bakeSec = 95)
    )

    data class TimelineStep(val id: String, val atMs: Long, val title: String, val detail: String, val timerSec: Int? = null)

    /** Timeline a ritroso dall'infornata; passi specifici senza glutine come nella PWA. */
    fun buildTimeline(dough: Dough, bakeAtMs: Long, preheatMin: Int = 45, flourId: String? = null,
                      bakeTempC: Int? = null, bakeSec: Int? = null): List<TimelineStep> {
        val flour = FLOUR_CATALOG.find { it.id == flourId }
        val isGf = flour?.glutenFree == true
        val temp = jsRound(clamp((bakeTempC ?: if (isGf) 430 else 450).toDouble(), 200.0, 550.0))
        val sec = jsRound(clamp((bakeSec ?: if (isGf) 95 else 80).toDouble(), 30.0, 900.0))
        val preMin = jsRound(clamp(preheatMin.toDouble(), 15.0, 90.0))
        val startMs = bakeAtMs - ((dough.taHours + dough.tcHours) * 3600 * 1000).toLong()
        val steps = mutableListOf<TimelineStep>()
        fun num(v: Double) = if (v == v.toInt().toDouble()) v.toInt().toString() else v.toString()

        dough.preferment?.let { pf ->
            val leadH = if (pf.type == PrefType.BIGA) 16 else 12
            steps += TimelineStep("preferment", startMs - leadH * 3600_000L,
                "Prepara " + if (pf.type == PrefType.BIGA) "Biga" else "Poolish",
                "${pf.flour}g farina + ${pf.water}g acqua + ${num(pf.freshYeastG)}g lievito fresco.")
        }
        steps += TimelineStep("mix", startMs,
            if (isGf) "Mescola impasto senza glutine" else "Impasto in planetaria",
            "${dough.flour}g farina${flour?.let { " " + it.name } ?: ""}, ${dough.water}g acqua (${num(dough.hydration)}%), " +
            "${num(dough.salt)}g sale, ${num(dough.freshYeastG)}g LDB fresco (${num(dough.dryYeastG)}g secco)" +
            (if (dough.oil > 0) ", ${num(dough.oil)}g olio EVO" else "") + "." +
            if (isGf) " Mescola con spatola o planetaria a bassa velocita' finche' omogeneo: niente incordatura, l'impasto resta morbido e appiccicoso." else "")
        steps += TimelineStep("folds", startMs + 20 * 60_000L,
            if (isGf) "Riposo di idratazione" else "Pieghe di rinforzo",
            if (isGf) "Copri e lascia riposare 20 min: le farine senza glutine assorbono l'acqua lentamente. Niente pieghe, al massimo una spatolata per compattare."
            else "2–3 giri di pieghe ogni 20 min fino a panetto liscio e asciutto.", 1200)
        if (dough.tcHours > 0) {
            val toFridgeMin = min(90.0, max(45.0, dough.taHours * 15))
            steps += TimelineStep("fridge", startMs + (toFridgeMin * 60_000).toLong(), "Riposo in frigo (4 °C)",
                "Metti la massa in contenitore chiuso ermeticamente per ${num(dough.tcHours)} ore." +
                if (isGf) " Ungi leggermente il contenitore: l'impasto senza glutine tende ad attaccarsi." else "")
            val apprettoH = max(3.0, min(6.0, dough.taHours - 1))
            steps += TimelineStep("balling", bakeAtMs - (apprettoH * 3600_000).toLong(),
                if (isGf) "Estrai dal frigo & forma i panetti" else "Estrai dal frigo & Staglio",
                if (isGf) "Con mani unte o infarinate con farina senza glutine forma ${dough.balls} panetti da ${dough.ballWeight}g senza schiacciare troppo, poi appretto coperto a ${num(dough.ambientC)} °C."
                else "Forma ${dough.balls} panetti da ${dough.ballWeight}g e lascia in appretto a ${num(dough.ambientC)} °C.")
        } else {
            val splitH = max(2, jsRound(dough.taHours * 0.5))
            steps += TimelineStep("balling", bakeAtMs - splitH * 3600_000L,
                if (isGf) "Forma i panetti" else "Staglio panetti",
                if (isGf) "Con mani unte o infarinate con farina senza glutine forma ${dough.balls} panetti da ${dough.ballWeight}g e lasciali coperti in appretto."
                else "Forma ${dough.balls} panetti da ${dough.ballWeight}g in cassetta di lievitazione.")
        }
        steps += TimelineStep("preheat", bakeAtMs - preMin * 60_000L, "Accendi forno alta temp",
            "Porta il forno a ~$temp °C ($preMin min prima) e prepara i condimenti a temperatura ambiente.")
        steps += TimelineStep("bake", bakeAtMs, "Infornata!",
            if (isGf) "Stendi su carta forno o piano infarinato con farina senza glutine, condisci senza sovraccaricare e cuoci circa $sec secondi a ~$temp °C finche' i bordi sono dorati."
            else "Stendi a mano, condisci e cuoci 60–90 secondi a ~$temp °C.", sec)
        return steps
    }

    data class Macros(val kcal: Int, val carbs: Int, val protein: Int, val fat: Int)
    data class Nutrition(val toppingId: String, val toppingLabel: String, val toppingScale: Double,
                         val perPizza: Macros, val doughOnly: Macros)

    // Valori condimento per pizza da 260g, scalati col peso del panetto (clamp 0.6–3.2)
    private val TOPPING_NUTRITION = mapOf(
        "base" to ("Solo base (senza condimento)" to Macros(0, 0, 0, 0)),
        "margherita" to ("Margherita" to Macros(335, 8, 19, 25)),
        "diavola" to ("Diavola" to Macros(485, 8, 28, 38)),
        "bufalina" to ("Bufalina" to Macros(395, 8, 18, 32)),
        "marinara" to ("Marinara" to Macros(135, 9, 2, 11)),
        "mortadella" to ("Mortadella & Pistacchio" to Macros(640, 10, 32, 52)),
        "salsiccia" to ("Salsiccia & Friarielli" to Macros(560, 9, 31, 44))
    )

    fun calculatePizzaNutrition(dough: Dough, flourId: String?, toppingId: String?): Nutrition {
        val fl = FLOUR_CATALOG.find { it.id == flourId }
        val balls = max(1, dough.balls)
        val flourPerBall = dough.flour.toDouble() / balls
        val oilPerBall = dough.oil / balls
        val isGf = fl?.glutenFree == true
        val fKcal = if (isGf) 348.0 else 352.0
        val fCarb = if (isGf) 81.5 else 72.5
        val fProt = fl?.protein ?: 12.5
        val fFat = if (isGf) 0.9 else 1.1
        val dKcal = flourPerBall * fKcal / 100 + oilPerBall * 9
        val dCarb = flourPerBall * fCarb / 100
        val dProt = flourPerBall * fProt / 100
        val dFat = flourPerBall * fFat / 100 + oilPerBall
        val top = TOPPING_NUTRITION[toppingId] ?: TOPPING_NUTRITION.getValue("margherita")
        val scale = clamp(dough.ballWeight / 260.0, 0.6, 3.2)
        return Nutrition(
            if (TOPPING_NUTRITION.containsKey(toppingId)) toppingId!! else "margherita",
            top.first, round2(scale),
            Macros(jsRound(dKcal + top.second.kcal * scale), jsRound(dCarb + top.second.carbs * scale),
                jsRound(dProt + top.second.protein * scale), jsRound(dFat + top.second.fat * scale)),
            Macros(jsRound(dKcal), jsRound(dCarb), jsRound(dProt), jsRound(dFat)))
    }

    /** Riscala un preset allo stesso totale dell'impasto attuale (confronto A vs B). */
    fun scalePresetToDough(preset: Preset, dough: Dough): Dough =
        calculateDough(preset.input.copy(balls = dough.balls, ballWeight = dough.ballWeight))

    data class DoughDiff(val hydration: Double, val flour: Int, val water: Int, val salt: Double,
                         val oil: Double, val freshYeastG: Double, val totalHours: Double,
                         val ballWeight: Int, val totalWeight: Int)

    fun compareDoughs(a: Dough, b: Dough): DoughDiff {
        fun diff(va: Double, vb: Double, dec: Int): Double {
            val m = 10.0.pow(dec); return jsRound((va - vb) * m) / m
        }
        return DoughDiff(diff(a.hydration, b.hydration, 1), a.flour - b.flour, a.water - b.water,
            diff(a.salt, b.salt, 1), diff(a.oil, b.oil, 1), diff(a.freshYeastG, b.freshYeastG, 2),
            diff(a.totalHours, b.totalHours, 1), a.ballWeight - b.ballWeight, a.totalWeight - b.totalWeight)
    }

    data class Rescue(val addFlour: Int, val addWater: Int, val addSalt: Double,
                      val newTotal: Int, val summary: String)

    /** Salva-impasto: grammi da aggiungere se un ingrediente è scappato in eccesso. */
    fun calculateDoughRescue(dough: Dough, overType: String, overGrams: Double): Rescue {
        val g = clamp(overGrams, 0.0, 2000.0)
        if (g <= 0) return Rescue(0, 0, 0.0, dough.totalWeight, "Inserisci i grammi in eccesso.")
        val h = dough.hydration / 100; val s = dough.saltPct / 100
        var addFlour = 0; var addWater = 0; var addSalt = 0.0
        when (overType) {
            "water" -> { addFlour = jsRound(g / h); addSalt = round1(addFlour * s) }
            "flour" -> { addWater = jsRound(g * h); addSalt = round1(g * s) }
            "salt" -> { addFlour = jsRound(g / s); addWater = jsRound(addFlour * h) }
        }
        val newTotal = jsRound(dough.totalWeight + g + addFlour + addWater + addSalt)
        val parts = mutableListOf<String>()
        if (addFlour > 0) parts += "+$addFlour g farina"
        if (addWater > 0) parts += "+$addWater g acqua"
        if (addSalt > 0) parts += "+${if (addSalt == addSalt.toInt().toDouble()) addSalt.toInt() else addSalt} g sale"
        return Rescue(addFlour, addWater, addSalt, newTotal,
            "Aggiungi ${parts.joinToString(", ")} → nuovo peso totale $newTotal g.")
    }

    fun getDoughWarnings(hydration: Double, saltPct: Double, ambientC: Double, style: String): Map<String, String> {
        val isTeglia = style == "teglia"
        val w = mutableMapOf<String, String>()
        if (hydration >= if (isTeglia) 85 else 75) w["hydration"] =
            if (isTeglia) "Idratazione molto alta (≥85%): usa farina forte (W330+) e acqua molto fredda."
            else "Idratazione molto alta (≥75%): gestione delicata in stesura, serve farina forte (W320+)."
        if (saltPct >= 3.1) w["saltPct"] = "Sale sopra il 3,1%: impasto molto saporito e lievitazione leggermente rallentata."
        if (ambientC >= 27) w["ambientC"] = "Ambiente caldo (≥27 °C): riduci i tempi a TA o usa acqua di frigo/ghiaccio."
        return w
    }
}
