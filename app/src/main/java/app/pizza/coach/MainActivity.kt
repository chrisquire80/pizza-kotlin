package app.pizza.coach

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialQuery = intent?.data?.query
        setContent { Root(initialQuery) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingQuery = intent.data?.query
    }

    companion object {
        @Volatile var pendingQuery: String? = null
    }
}

@Composable
private fun Root(initialQuery: String?) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var ready by remember { mutableStateOf(PizzaStore.exists(ctx)) }
    if (!ready) {
        MigrationScreen { ready = true }
    } else {
        PizzaRoot(initialQuery)
    }
}

@Composable
private fun MigrationScreen(onDone: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val finished = remember { AtomicBoolean(false) }
    fun finish(raw: String?) {
        if (!finished.compareAndSet(false, true)) return
        if (raw != null) PizzaStore.importWebViewDump(ctx, raw)
        if (!PizzaStore.exists(ctx)) PizzaStore.writeDefaults(ctx)
        onDone()
    }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("Recupero diario e impasti…", style = MaterialTheme.typography.headlineSmall)
        Text("Se sul telefono c’era già Pizza, vengono letti i dati della versione precedente.")
    }
    AndroidView(factory = { c ->
        WebView(c).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    view.evaluateJavascript(
                        "(function(){try{return JSON.stringify({state:localStorage.getItem('pizza-state-v1'),diary:localStorage.getItem('pizza-diary-v1')});}catch(e){return 'null';}})()"
                    ) { raw -> finish(raw) }
                }
            }
            loadDataWithBaseURL(
                "https://chrisquire80.github.io/pizza/",
                "<html><body></body></html>",
                "text/html",
                "utf-8",
                null
            )
        }
    }, modifier = Modifier.size(0.dp))
    LaunchedEffect(Unit) {
        delay(4000)
        finish(null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PizzaRoot(initialQuery: String?) {
    val vm: PizzaViewModel = viewModel()
    val ui = vm.ui
    val snack = remember { SnackbarHostState() }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
        vm.applyIncomingUrl(initialQuery)
    }
    LaunchedEffect(Unit) {
        while (true) {
            val q = MainActivity.pendingQuery
            if (q != null) {
                MainActivity.pendingQuery = null
                vm.applyIncomingUrl(q)
            }
            vm.tick()
            delay(1000)
        }
    }
    LaunchedEffect(vm.toast) {
        val t = vm.toast ?: return@LaunchedEffect
        snack.showSnackbar(t)
        vm.consumeToast()
    }
    val view = LocalView.current
    DisposableEffect(ui.keepScreenOn) {
        val window = (view.context as MainActivity).window
        if (ui.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    val systemDark = isSystemInDarkTheme()
    val dark = when (ui.theme) { "dark" -> true; "light" -> false; else -> systemDark }
    val scheme = if (ui.highContrast) {
        if (dark) darkColorScheme(primary = Color.White, background = Color.Black, surface = Color.Black, onBackground = Color.White, onSurface = Color.White)
        else lightColorScheme(primary = Color.Black, background = Color.White, surface = Color.White)
    } else if (dark) {
        darkColorScheme(primary = Color(0xFFEF4444), secondary = Color(0xFFF59E0B), background = Color(0xFF0B0807), surface = Color(0xFF171210), onBackground = Color(0xFFFAF7F2), onSurface = Color(0xFFFAF7F2))
    } else {
        lightColorScheme(primary = Color(0xFFC62828), secondary = Color(0xFFB45309), background = Color(0xFFFAF6F0), surface = Color(0xFFFFFBF6))
    }
    val scale = when (ui.textScale) { "lg" -> 1.15f; "xl" -> 1.32f; else -> 1f }
    val density = LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * scale)) {
        MaterialTheme(colorScheme = scheme) {
            if (vm.showChangelog) ChangelogDialog { vm.dismissChangelog() }
            if (vm.askPreset) PresetDialog(
                suggested = (if (ui.style == "teglia") "Teglia " else if (ui.style == "pala") "Pala " else "Impasto ") + fmt(ui.dough.hydration) + "%",
                onDismiss = { vm.askPreset = false },
                onSave = { vm.savePreset(it) }
            )
            Scaffold(
                snackbarHost = { SnackbarHost(snack) },
                topBar = { TopAppBar(title = { Text("Pizza") }) },
                bottomBar = {
                    Column {
                        if (vm.timer.running) TimerBar(vm)
                        NavigationBar {
                            NavItem(Tab.IMPASTO, vm, Icons.Filled.SoupKitchen)
                            NavItem(Tab.TIMELINE, vm, Icons.Filled.Schedule)
                            NavItem(Tab.SPESA, vm, Icons.Filled.ShoppingCart)
                            NavItem(Tab.DIARIO, vm, Icons.AutoMirrored.Filled.MenuBook)
                            NavItem(Tab.ALTRO, vm, Icons.Filled.Settings)
                        }
                    }
                }
            ) { pad ->
                Column(Modifier.padding(pad).fillMaxSize()) {
                    vm.update?.let { upd ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nuova versione ${upd.latest}")
                            TextButton({ vm.installUpdate() }) { Text("Aggiorna") }
                        }
                    }
                    when (vm.tab) {
                        Tab.IMPASTO -> ImpastoScreen(vm)
                        Tab.TIMELINE -> TimelineScreen(vm)
                        Tab.SPESA -> SpesaScreen(vm)
                        Tab.DIARIO -> DiarioScreen(vm)
                        Tab.ALTRO -> AltroScreen(vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(tab: Tab, vm: PizzaViewModel, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    NavigationBarItem(
        selected = vm.tab == tab,
        onClick = { vm.selectTab(tab) },
        icon = { Icon(icon, contentDescription = tab.label) },
        label = { Text(tab.label) }
    )
}

@Composable
private fun TimerBar(vm: PizzaViewModel) {
    val t = vm.timer
    val mm = "%02d:%02d".format(t.leftSec / 60, t.leftSec % 60)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(t.label + if (t.watchOnly) " · Solo Watch" else "", style = MaterialTheme.typography.labelMedium)
            Text(mm, style = MaterialTheme.typography.titleMedium)
        }
        Row {
            TextButton({ vm.adjustTimer(-15) }) { Text("−15s") }
            TextButton({ vm.adjustTimer(15) }) { Text("+15s") }
            TextButton({ vm.toggleWatch() }) { Text(if (t.watchOnly) "Watch ON" else "Watch") }
            TextButton({ vm.stopTimer() }) { Text("Stop") }
        }
    }
}

@Composable
private fun ChangelogDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Novità di Pizza") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                PIZZA_CHANGELOG.forEach { rel ->
                    Text(rel.version, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    rel.items.forEach { Text("• $it") }
                    Text("")
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text("Ho capito") } }
    )
}

@Composable
private fun PresetDialog(suggested: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(suggested) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nome del preset personale") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true) },
        confirmButton = { TextButton({ onSave(name) }) { Text("Salva") } },
        dismissButton = { TextButton(onDismiss) { Text("Annulla") } }
    )
}
