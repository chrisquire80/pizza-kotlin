package app.pizza.kotlin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.pizza.engine.PizzaMath
import kotlin.math.roundToInt

private val RossoPizza = Color(0xFFC62828)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark = isSystemInDarkTheme()
            MaterialTheme(
                colorScheme = if (dark) darkColorScheme(primary = RossoPizza)
                              else lightColorScheme(primary = RossoPizza)
            ) { PizzaApp() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PizzaApp() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    Scaffold(
        topBar = { TopAppBar(title = { Text("Pizza · pilota Kotlin") }) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(route == "calcolatore", { nav.navigate("calcolatore") },
                    { Icon(Icons.Filled.Calculate, null) }, label = { Text("Calcolatore") })
                NavigationBarItem(route == "diario", { nav.navigate("diario") },
                    { Icon(Icons.Filled.MenuBook, null) }, label = { Text("Diario") })
                NavigationBarItem(route == "timer", { nav.navigate("timer") },
                    { Icon(Icons.Filled.Timer, null) }, label = { Text("Timer") })
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "calcolatore", Modifier.padding(pad)) {
            composable("calcolatore") { CalcolatoreScreen() }
            composable("diario") { Segnaposto("Diario", "Arriva nella fase 2, con Room e import del backup PWA.") }
            composable("timer") { Segnaposto("Timer", "Arriva nella fase 2, con servizio in foreground e notifiche.") }
        }
    }
}

@Composable
fun Segnaposto(titolo: String, testo: String) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text(titolo, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(testo)
    }
}

@Composable
fun CalcolatoreScreen() {
    var presetId by remember { mutableStateOf("gf24") }
    val preset = PizzaMath.PRESETS.first { it.id == presetId }
    var balls by remember(presetId) { mutableIntStateOf(preset.input.balls) }
    var hydration by remember(presetId) { mutableDoubleStateOf(preset.input.hydration) }

    val dough = PizzaMath.calculateDough(
        preset.input.copy(balls = balls, hydration = hydration))
    val nutrition = PizzaMath.calculatePizzaNutrition(dough, preset.flour1Id, "margherita")
    val fit = preset.flour1Id?.let { PizzaMath.checkFlourFit(it, dough) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PizzaMath.PRESETS.take(3).forEach { p ->
                AssistChip(onClick = { presetId = p.id }, label = { Text(p.name) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PizzaMath.PRESETS.drop(3).forEach { p ->
                AssistChip(onClick = { presetId = p.id }, label = { Text(p.name) })
            }
        }
        Text(preset.sub, style = MaterialTheme.typography.bodyMedium)

        Text("Panetti: $balls")
        Slider(balls.toFloat(), { balls = it.roundToInt() }, valueRange = 1f..12f, steps = 10)
        Text("Idratazione: ${hydration.roundToInt()}%")
        Slider(hydration.toFloat(), { hydration = it.toDouble() }, valueRange = 50f..95f)

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ingredienti", fontWeight = FontWeight.Bold)
                Text("Farina ${dough.flour} g · Acqua ${dough.water} g")
                Text("Sale ${dough.salt} g" + if (dough.oil > 0) " · Olio ${dough.oil} g" else "")
                Text("Lievito fresco ${dough.freshYeastG} g · LSA ${dough.lsaYeastG} g · LSI ${dough.lsiYeastG} g")
                dough.preferment?.let {
                    Text("Prefermento: ${it.flour} g farina + ${it.water} g acqua + ${it.freshYeastG} g lievito")
                    Text("Chiusura: ${it.closeFlour} g farina + ${it.closeWater} g acqua")
                }
                Text("Forza consigliata: ${dough.recommendedW}")
                fit?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Valori per pizza (Margherita)", fontWeight = FontWeight.Bold)
                Text("${nutrition.perPizza.kcal} kcal · carboidrati ${nutrition.perPizza.carbs} g · " +
                     "proteine ${nutrition.perPizza.protein} g · grassi ${nutrition.perPizza.fat} g")
            }
        }
    }
}
