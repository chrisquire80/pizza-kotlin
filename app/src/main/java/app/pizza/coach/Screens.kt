package app.pizza.coach

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import app.pizza.engine.PizzaMath

@Composable
fun ImpastoScreen(vm: PizzaViewModel) {
    val ui = vm.ui
    val d = ui.dough
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StyleChip("🍕 Tonda", ui.style == "napoletana") { vm.setStyle("napoletana") }
            StyleChip("🟩 Teglia", ui.style == "teglia") { vm.setStyle("teglia") }
            StyleChip("🥖 Pala", ui.style == "pala") { vm.setStyle("pala") }
        }
        if (ui.style == "napoletana") {
            FlowChips {
                PizzaMath.PRESETS.forEach { p ->
                    FilterChip(ui.presetId == p.id, { vm.applyPreset(p.id) }, { Text(p.name) })
                }
            }
            Text(PizzaMath.PRESETS.find { it.id == ui.presetId }?.sub ?: "", style = MaterialTheme.typography.bodySmall)
        }
        if (ui.presetsCustom.isNotEmpty()) {
            FlowChips {
                ui.presetsCustom.forEach { (id, name, on) ->
                    FilterChip(on, { vm.loadPreset(id) }, { Text("⭐ $name") })
                    TextButton({ vm.deletePreset(id) }) { Text("×") }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DOSI IMPASTO · ${d.totalWeight} G", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("lbf" to "LBF", "lsa" to "LSA", "lsi" to "LSI").forEach { (id, label) ->
                        FilterChip(ui.yeastMode == id, { vm.setYeast(id) }, { Text(label) })
                    }
                }
                DoseGrid(ui, vm)
                Text("${ui.yeastCode} (${ui.yeastName}) · ${ui.yeastAlt}" + if (d.oil > 0) " · Olio ${fmt(d.oil)}g" else "", style = MaterialTheme.typography.bodySmall)
                ui.dough.preferment?.let { pf ->
                    Text("Prefermento ${if (pf.type == PizzaMath.PrefType.BIGA) "Biga 45%" else "Poolish 100%"} · ${fmt(pf.pct)}%", fontWeight = FontWeight.Bold)
                    Text("${pf.flour}g farina · ${pf.water}g acqua · ${fmt(pf.freshYeastG)}g lievito fresco")
                    Text("Chiusura: +${pf.closeFlour}g farina · +${pf.closeWater}g acqua · ${fmt(d.salt)}g sale" + if (pf.closeFreshYeastG > 0) " · +${fmt(pf.closeFreshYeastG)}g lievito" else "")
                }
                OutlinedButton({ vm.shareRecipe() }) { Text("Link ricetta") }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Parametri " + when (ui.style) { "teglia" -> "Teglia"; "pala" -> "Pala Romana"; else -> "Napoletana" }, fontWeight = FontWeight.Bold)
                if (ui.style == "teglia") {
                    Stepper("Larghezza teglia", "${ui.tegliaW} cm", { vm.step("_tegliaW", -2.0) }, { vm.step("_tegliaW", 2.0) })
                    Stepper("Profondità teglia", "${ui.tegliaD} cm", { vm.step("_tegliaD", -2.0) }, { vm.step("_tegliaD", 2.0) })
                    Stepper("Spessore", fmt(ui.tegliaDensity), { vm.step("_tegliaDens", -0.05) }, { vm.step("_tegliaDens", 0.05) })
                    Text("Peso calcolato: ${d.ballWeight} g / teglia")
                } else if (ui.style == "pala") {
                    Stepper("Lunghezza pala", "${ui.palaL} cm", { vm.step("_palaL", -2.0) }, { vm.step("_palaL", 2.0) })
                    Stepper("Larghezza pala", "${ui.palaW} cm", { vm.step("_palaW", -2.0) }, { vm.step("_palaW", 2.0) })
                    Stepper("Spessore", fmt(ui.palaDensity), { vm.step("_palaDens", -0.05) }, { vm.step("_palaDens", 0.05) })
                    Text("Peso calcolato: ${d.ballWeight} g / pala")
                }
                val unit = if (ui.style == "teglia") "Numero teglie" else if (ui.style == "pala") "Numero pale" else "Panetti"
                Stepper(unit, "${d.balls}", { vm.step("balls", -1.0) }, { vm.step("balls", 1.0) })
                if (ui.style == "napoletana") Stepper("Peso panetto", "${d.ballWeight} g", { vm.step("ballWeight", -5.0) }, { vm.step("ballWeight", 5.0) })
                Stepper("Idratazione", "${fmt(d.hydration)} %", { vm.step("hydration", -1.0) }, { vm.step("hydration", 1.0) })
                Stepper("Sale", "${fmt(d.saltPct)} %", { vm.step("saltPct", -0.1) }, { vm.step("saltPct", 0.1) })
                Stepper("Liev. TA", "${fmt(d.taHours)} h", { vm.step("taHours", -1.0) }, { vm.step("taHours", 1.0) })
                Stepper("TA °C", "${fmt(d.ambientC)} °", { vm.step("ambientC", -0.5) }, { vm.step("ambientC", 0.5) })
                Stepper("Frigo (4 °C)", "${fmt(d.tcHours)} h", { vm.step("tcHours", -2.0) }, { vm.step("tcHours", 2.0) })
                Stepper("Olio EVO", "${fmt(d.oilPct)} %", { vm.step("oilPct", -0.5) }, { vm.step("oilPct", 0.5) })
                ui.warnings.forEach { Text("ⓘ $it", color = MaterialTheme.colorScheme.error) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ vm.selectTab(Tab.TIMELINE) }) { Text("Pianifica Timeline") }
                    OutlinedButton({ vm.askPreset = true }) { Text("Salva preset") }
                    OutlinedButton({ vm.selectTab(Tab.DIARIO) }) { Text("Diario") }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(ui.mixer, { vm.setMixer(true) }, { Text("Planetaria") })
                    FilterChip(!ui.mixer, { vm.setMixer(false) }, { Text("A mano") })
                }
                Text("Acqua consigliata ${fmt(ui.water.waterC)} °C", fontWeight = FontWeight.Bold)
                Text("Ghiaccio ${ui.water.iceG} g")
                Stepper("Temp. farina", "${fmt(ui.flourC)} °C", { vm.step("_flourC", -0.5) }, { vm.step("_flourC", 0.5) })
                Stepper("Chiusura target", "${fmt(ui.targetC)} °C", { vm.step("_targetC", -0.5) }, { vm.step("_targetC", 0.5) })
                Text(ui.water.advice, style = MaterialTheme.typography.bodySmall)
                Text("Passaggi " + if (ui.mixer) "in planetaria" else "a mano", fontWeight = FontWeight.Bold)
                ui.mixerSteps.forEach { ms ->
                    Text(ms.phase + " · " + ms.speed, fontWeight = FontWeight.SemiBold)
                    Text(ms.detail, style = MaterialTheme.typography.bodySmall)
                    TextButton({ vm.startTimer(ms.timerSec, ms.phase) }) { Text("Avvia ${ms.timerSec / 60} min") }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Farina e blend", fontWeight = FontWeight.Bold)
                Text("Consigliata ${d.recommendedW}", style = MaterialTheme.typography.bodySmall)
                var open by remember { mutableStateOf(false) }
                TextButton({ open = !open }) { Text(PizzaMath.FLOUR_CATALOG.find { it.id == ui.flour1Id }?.name ?: "Personalizzata (W manuale)") }
                if (open) {
                    TextButton({ vm.setFlour("custom"); open = false }) { Text("Personalizzata (W manuale)") }
                    PizzaMath.FLOUR_CATALOG.forEach { fl ->
                        TextButton({ vm.setFlour(fl.id); open = false }) { Text(fl.name) }
                    }
                }
                Stepper("Quota farina 1", "${d.blend.f1Pct} %", { vm.step("flour1Pct", -5.0) }, { vm.step("flour1Pct", 5.0) })
                Stepper("Forza W farina 1", "${d.blend.f1W} W", { vm.step("flour1W", -10.0) }, { vm.step("flour1W", 10.0) })
                if (ui.gfNote != null) {
                    Text(ui.gfNote, style = MaterialTheme.typography.bodySmall)
                    if (ui.gfHydro != null && ui.gfOil != null) {
                        OutlinedButton({ vm.applyGf() }) { Text("Applica idro ${fmt(ui.gfHydro)}% + olio ${fmt(ui.gfOil)}%") }
                    }
                }
                ui.flourWarn?.let { Text("ⓘ $it", color = MaterialTheme.colorScheme.error) }
                if (d.blend.f2Pct > 0) Text("${d.blend.f1G} g ${d.blend.f1Name} + ${d.blend.f2G} g ${d.blend.f2Name} → W medio ${d.blend.avgW}")
                else Text("100% ${d.blend.f1Name} (${d.flour} g · W ${d.blend.f1W})")
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Valori per pizza", fontWeight = FontWeight.Bold)
                    TextButton({ vm.copyMacros() }) { Text("Copia") }
                }
                FlowChips {
                    PizzaMath.toppingIds().forEach { id ->
                        FilterChip(ui.nutrTopping == id, { vm.setTopping(id) }, { Text(PizzaMath.toppingLabel(id)) })
                    }
                }
                val n = ui.nutrition.perPizza
                Text("${n.kcal} kcal · carbo ${n.carbs} g · prot ${n.protein} g · grassi ${n.fat} g", fontWeight = FontWeight.SemiBold)
                Text("Solo impasto: ${ui.nutrition.doughOnly.kcal} kcal", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Confronto impasti (attuale vs B)", fontWeight = FontWeight.Bold)
                Text("Preset riscalato allo stesso peso totale (${d.totalWeight} g).", style = MaterialTheme.typography.bodySmall)
                FlowChips {
                    PizzaMath.PRESETS.forEach { p ->
                        FilterChip(ui.compareId == p.id, { vm.setCompare(p.id) }, { Text(p.name) })
                    }
                }
                val b = ui.compareDough
                val c = ui.compareDiff
                Text("Idratazione ${fmt(d.hydration)}% vs ${fmt(b.hydration)}%  ${delta(c.hydration, "%")}")
                Text("Farina ${d.flour}g vs ${b.flour}g  ${delta(c.flour.toDouble(), "g")}")
                Text("Acqua ${d.water}g vs ${b.water}g  ${delta(c.water.toDouble(), "g")}")
                Text("Lievito LBF ${fmt(d.freshYeastG)}g vs ${fmt(b.freshYeastG)}g  ${delta(c.freshYeastG, "g")}")
                Text("Ore ${fmt(d.totalHours)}h vs ${fmt(b.totalHours)}h  ${delta(c.totalHours, "h")}")
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Correggi impasto al volo", fontWeight = FontWeight.Bold)
                Text("Ti è scappato un ingrediente sulla bilancia? Ribilancia senza perdere le percentuali.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(ui.rescueType == "water", { vm.setRescueType("water") }, { Text("Troppa acqua") })
                    FilterChip(ui.rescueType == "flour", { vm.setRescueType("flour") }, { Text("Troppa farina") })
                    FilterChip(ui.rescueType == "salt", { vm.setRescueType("salt") }, { Text("Troppo sale") })
                }
                val stepG = if (ui.rescueType == "salt") 1.0 else 5.0
                Stepper("Grammi in eccesso", "${fmt(ui.rescueG)} g", { vm.step("_rescueG", -stepG) }, { vm.step("_rescueG", stepG) })
                Text("Nuovo totale ${ui.rescueTotal} g", fontWeight = FontWeight.Bold)
                Text(ui.rescueSummary)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun TimelineScreen(vm: PizzaViewModel) {
    val ui = vm.ui
    var bake by remember(ui.bakeAt) { mutableStateOf(ui.bakeAt) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quando vuoi infornare?", fontWeight = FontWeight.Bold)
                OutlinedTextField(bake, { bake = it }, label = { Text("Prima infornata") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ vm.setBakeAt(bake) }) { Text("Imposta") }
                    Button({ vm.scheduleAlarms() }) { Text("Attiva notifiche") }
                    TextButton({ vm.resetSteps() }) { Text("Azzera spunte") }
                }
                if (vm.notice.isNotBlank() && vm.noticeScope.isEmpty()) Text(vm.notice)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tabella di marcia (${fmt(ui.dough.totalHours)}h totali)", fontWeight = FontWeight.Bold)
                ui.timeline.forEach { st ->
                    val done = st.id in ui.done
                    TextButton({ vm.toggleStep(st.id) }) { Text(if (done) "✓ ${st.title}" else st.title) }
                    Text(WidgetPlan.formatWhen(st.atMs), style = MaterialTheme.typography.labelMedium)
                    Text(st.detail, style = MaterialTheme.typography.bodySmall)
                    st.timerSec?.let { sec ->
                        TextButton({ vm.startTimer(sec, st.title) }) {
                            Text(if (sec >= 60) "Avvia timer (${sec / 60} min)" else "Avvia timer (${sec}s)")
                        }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Registro temperature", fontWeight = FontWeight.Bold)
                TempField("Ambiente impasto (°C)", ui.temp["mixAmb"].orEmpty()) { vm.setTemp("mixAmb", it) }
                TempField("Chiusura impasto (°C)", ui.temp["mixClose"].orEmpty()) { vm.setTemp("mixClose", it) }
                TempField("Ambiente staglio (°C)", ui.temp["ballAmb"].orEmpty()) { vm.setTemp("ballAmb", it) }
                TempField("Platea forno (°C)", ui.temp["ovenC"].orEmpty()) { vm.setTemp("ovenC", it) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Timer multipli in parallelo", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton({ vm.addMulti(900, "Impasto") }) { Text("Impasto 15m") }
                    OutlinedButton({ vm.addMulti(1200, "Pieghe") }) { Text("Pieghe 20m") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton({ vm.addMulti(600, "Staglio") }) { Text("Staglio 10m") }
                    OutlinedButton({ vm.addMulti(3600, "Appretto") }) { Text("Appretto 1h") }
                }
                if (ui.extra.isEmpty()) Text("Nessun timer parallelo attivo.", style = MaterialTheme.typography.bodySmall)
                ui.extra.forEach { t ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t.label}" + if (t.remainSec == 0) " · Finito!" else "")
                        Text("%02d:%02d".format(t.remainSec / 60, t.remainSec % 60))
                        TextButton({ vm.deleteMulti(t.id) }) { Text("×") }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("Timer rapidi forno e pieghe", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton({ vm.startTimer(60, "Cottura 480°C") }) { Text("60s") }
                    OutlinedButton({ vm.startTimer(80, "Cottura 450°C") }) { Text("80s") }
                    OutlinedButton({ vm.startTimer(90, "Cottura 430°C") }) { Text("90s") }
                    OutlinedButton({ vm.startTimer(1200, "Pieghe") }) { Text("Pieghe 20m") }
                }
            }
        }
    }
}

@Composable
fun SpesaScreen(vm: PizzaViewModel) {
    val ui = vm.ui
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gusti per la pizzata", fontWeight = FontWeight.Bold)
                Text("${ui.shop.totalPizzas} / ${ui.dough.balls} panetti", style = MaterialTheme.typography.bodySmall)
                PizzaMath.TOPPING_PRESETS.forEach { t ->
                    val n = ui.shopCounts[t.id] ?: 0
                    Stepper("${t.emoji} ${t.name}", "$n", { vm.shopQty(t.id, -1) }, { vm.shopQty(t.id, 1) })
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Lista spesa condimenti", fontWeight = FontWeight.Bold)
                    TextButton({ vm.shopClear() }) { Text("Reset spunte") }
                }
                if (ui.shop.items.isEmpty()) Text("Seleziona almeno un gusto.")
                ui.shop.items.forEach { it ->
                    val done = it.name in ui.shopChecked
                    TextButton({ vm.shopCheck(it.name) }) {
                        Text((if (done) "☑ " else "☐ ") + "${it.name}  ${it.qty} ${it.unit}")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ vm.copyShop() }) { Text("Copia lista") }
                    OutlinedButton({ vm.shopTelegram() }) { Text("Invia su Telegram") }
                }
                if (vm.notice.isNotBlank()) Text(vm.notice)
            }
        }
    }
}

@Composable
fun DiarioScreen(vm: PizzaViewModel) {
    val ui = vm.ui
    val draft = vm.draft
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ctx = vm.getApplication<android.app.Application>()
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@rememberLauncherForActivityResult
        vm.setPhoto(jpegDataUrl(bytes))
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Registra pizzata", fontWeight = FontWeight.Bold)
                Text("${ui.dough.balls}×${ui.dough.ballWeight}g · ${fmt(ui.dough.hydration)}% idro · ${fmt(ui.dough.totalHours)}h, solo sul telefono.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(draft.title, { vm.updateDraft(draft.copy(title = it)) }, label = { Text("Titolo") }, modifier = Modifier.fillMaxWidth())
                Text("Valutazione")
                Stars(draft.rating) { vm.updateDraft(draft.copy(rating = it)) }
                Text("Cornicione"); Stars(draft.crust) { vm.updateDraft(draft.copy(crust = it)) }
                Text("Cottura"); Stars(draft.bake) { vm.updateDraft(draft.copy(bake = it)) }
                Text("Digeribilità"); Stars(draft.digest) { vm.updateDraft(draft.copy(digest = it)) }
                OutlinedTextField(draft.note, { vm.updateDraft(draft.copy(note = it)) }, label = { Text("Note") }, modifier = Modifier.fillMaxWidth())
                OutlinedButton({ picker.launch("image/*") }) { Text("Foto pizza") }
                Photo(draft.photo)
                Button({ vm.saveDiary() }) { Text("Salva pizzata") }
                if (vm.notice.isNotBlank() && vm.tab == Tab.DIARIO) Text(vm.notice)
            }
        }
        if (ui.diary.isNotEmpty()) {
            OutlinedTextField(ui.diaryQuery, { vm.setQuery(it) }, label = { Text("Cerca titolo, farina, idratazione o note") }, modifier = Modifier.fillMaxWidth())
            FlowChips {
                listOf("all" to "Tutte (${ui.diary.size})", "5" to "5 stelle", "4+" to "4+ stelle", "napoletana" to "Napoletana", "teglia" to "Teglia").forEach { (id, label) ->
                    FilterChip(ui.diaryFilter == id, { vm.setDiaryFilter(id) }, { Text(label) })
                }
            }
        }
        val visible = ui.diary.filter { it.index in ui.diaryVisible }
        if (ui.diary.isNotEmpty() && visible.isEmpty()) {
            Card(Modifier.fillMaxWidth()) { Text("Nessuna pizzata trovata con questo filtro.", Modifier.padding(14.dp)) }
        }
        visible.forEach { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(row.title, fontWeight = FontWeight.Bold)
                    Text("${row.dateLabel} · ${fmt(row.hydration)}% idro · ${fmt(row.totalHours)}h", style = MaterialTheme.typography.bodySmall)
                    Text("★".repeat(row.rating.coerceIn(0, 5)) + "☆".repeat((5 - row.rating).coerceAtLeast(0)))
                    Photo(row.photo)
                    Text("${row.balls} × ${row.ballWeight}g · Farina ${row.flour}g (${row.flourLabel}) · Acqua ${row.water}g · LBF ${fmt(row.freshYeastG)}g", style = MaterialTheme.typography.bodySmall)
                    if (row.crust > 0 || row.bake > 0 || row.digest > 0) {
                        Text("Cornicione ${row.crust}/5 · Cottura ${row.bake}/5 · Digeribilità ${row.digest}/5", style = MaterialTheme.typography.bodySmall)
                    }
                    if (row.note.isNotBlank()) Text(row.note)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton({ vm.shareCard(row.index) }) { Text("Card PNG") }
                        TextButton({ vm.diaryTelegram(row.index) }) { Text("Telegram") }
                        TextButton({ vm.repeatDiary(row.index) }) { Text("Ripeti") }
                        TextButton({ vm.deleteDiary(row.index) }) { Text("Elimina") }
                    }
                }
            }
        }
    }
}

@Composable
fun AltroScreen(vm: PizzaViewModel) {
    val ui = vm.ui
    val ctx = LocalContext.current
    val act = ctx as Activity
    val fri = vm.fridayStatus()
    val isl = vm.islandStatus()
    val tg = vm.telegramStatus()
    var token by remember { mutableStateOf("") }
    var chat by remember(tg.chatId) { mutableStateOf(tg.chatId) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = act.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return@rememberLauncherForActivityResult
        vm.importBackup(text)
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("App", style = MaterialTheme.typography.titleMedium)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Aggiornamento app", fontWeight = FontWeight.Bold)
                Text("Android: ${BuildConfig.VERSION_NAME} · Interfaccia: $APP_VER", style = MaterialTheme.typography.bodySmall)
                vm.update?.let { Text("Nuova versione ${it.latest} pronta.") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ vm.checkUpdate() }) { Text("Controlla aggiornamenti") }
                    OutlinedButton({ vm.openChangelog() }) { Text("Novità $APP_VER") }
                    vm.update?.let { Button({ vm.installUpdate() }) { Text("Aggiorna") } }
                }
                if (vm.noticeScope == "update" && vm.notice.isNotBlank()) Text(vm.notice)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tema e schermo", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(ui.theme == "auto", { vm.setTheme("auto") }, { Text("Auto") })
                    FilterChip(ui.theme == "dark", { vm.setTheme("dark") }, { Text("Scuro") })
                    FilterChip(ui.theme == "light", { vm.setTheme("light") }, { Text("Chiaro") })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Schermo sempre acceso")
                    OutlinedButton({ vm.toggleKeepScreen() }) { Text(if (ui.keepScreenOn) "Attivo" else "Spento") }
                }
                Text("Accessibilità testo")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(ui.textScale == "normal", { vm.setScale("normal") }, { Text("Norm") })
                    FilterChip(ui.textScale == "lg", { vm.setScale("lg") }, { Text("Grande") })
                    FilterChip(ui.textScale == "xl", { vm.setScale("xl") }, { Text("XL") })
                    FilterChip(ui.highContrast, { vm.toggleContrast() }, { Text(if (ui.highContrast) "Contrasto ON" else "Contrasto") })
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Notifiche, Solo Watch e isola", fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Solo Watch / silenzioso", fontWeight = FontWeight.SemiBold)
                        Text("Muta il telefono a fine timer e notifica solo lo smartwatch.", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton({ vm.toggleWatch() }) { Text(if (ui.watchOnly) "Attivo" else "Spento") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Isola dinamica flottante", fontWeight = FontWeight.SemiBold)
                        Text("Pillola del timer sopra le altre app.", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton({ vm.toggleIsland() }) { Text(if (isl.enabled && isl.permitted) "Attiva" else "Spenta") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Promemoria del venerdì", fontWeight = FontWeight.SemiBold)
                        Text("Ogni venerdì alle %02d:00 per impastare.".format(fri.hour), style = MaterialTheme.typography.bodySmall)
                    }
                    Column {
                        Row {
                            TextButton({ vm.shiftFriday(-1) }) { Text("−1h") }
                            TextButton({ vm.shiftFriday(1) }) { Text("+1h") }
                        }
                        OutlinedButton({ vm.toggleFriday() }) { Text(if (fri.enabled) "Attivo" else "Spento") }
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Telegram diretto", fontWeight = FontWeight.Bold)
                Text(if (tg.configured) "Attivo · Chat ID ${tg.chatId}" else "Il token del bot resta solo sul telefono.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(token, { token = it }, label = { Text("Bot token") }, placeholder = { Text(if (tg.hasToken) "Token salvato" else "123456789:AAH...") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                OutlinedTextField(chat, { chat = it }, label = { Text("Chat ID") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button({ vm.saveTelegram(token, chat) }) { Text("Salva") }
                    OutlinedButton({ vm.detectTelegram(token) }) { Text("Rileva Chat ID") }
                    if (tg.configured) OutlinedButton({ vm.testTelegram() }) { Text("Prova invio") }
                    if (tg.hasToken) TextButton({ vm.clearTelegram() }) { Text("Rimuovi") }
                }
                if (vm.noticeScope == "telegram" && vm.notice.isNotBlank()) Text(vm.notice)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Backup locale", fontWeight = FontWeight.Bold)
                Text("Esporta o ripristina diario e impostazioni in un file JSON, lo stesso della versione precedente.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ vm.exportBackup() }) { Text("Esporta backup JSON") }
                    OutlinedButton({ importer.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("Importa JSON") }
                }
                if (vm.noticeScope == "backup" && vm.notice.isNotBlank()) Text(vm.notice)
            }
        }
    }
}

@Composable
private fun StyleChip(label: String, on: Boolean, click: () -> Unit) {
    FilterChip(on, click, { Text(label) })
}

@Composable
private fun FlowChips(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { content() }
}

@Composable
private fun DoseGrid(ui: AppUi, vm: PizzaViewModel) {
    val d = ui.dough
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Dose("Farina", "${d.flour} g", "flour" in vm.weighed) { vm.toggleWeigh("flour") }
        Dose("Acqua", "${d.water} g", "water" in vm.weighed) { vm.toggleWeigh("water") }
        Dose("Sale", "${fmt(d.salt)} g", "salt" in vm.weighed) { vm.toggleWeigh("salt") }
        Dose(ui.yeastCode, "${fmt(ui.yeastG)} g", "yeast" in vm.weighed) { vm.toggleWeigh("yeast") }
    }
}

@Composable
private fun Dose(label: String, value: String, on: Boolean, click: () -> Unit) {
    TextButton(click, Modifier.fillMaxWidth()) { Text((if (on) "✓ " else "") + "$label   $value", fontWeight = FontWeight.Bold) }
}

@Composable
fun Stepper(label: String, value: String, minus: () -> Unit, plus: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, Modifier.weight(1f))
        TextButton(minus) { Text("−") }
        Text(value, fontWeight = FontWeight.Bold)
        TextButton(plus) { Text("+") }
    }
}

@Composable
private fun Stars(value: Int, on: (Int) -> Unit) {
    Row {
        for (i in 1..5) TextButton({ on(i) }) { Text(if (i <= value) "★" else "☆") }
    }
}

@Composable
private fun Photo(dataUrl: String) {
    val bmp = remember(dataUrl) { decodeDataUrl(dataUrl) }
    if (bmp != null) Image(bmp.asImageBitmap(), "Foto pizza", Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop)
}

@Composable
private fun TempField(label: String, value: String, onChange: (String) -> Unit) {
    var text by remember(value) { mutableStateOf(value) }
    OutlinedTextField(text, { text = it; onChange(it) }, label = { Text(label) }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
}

private fun delta(v: Double, unit: String): String {
    if (v == 0.0) return "0"
    val sign = if (v > 0) "+" else ""
    return "$sign${fmt(v)}$unit"
}
