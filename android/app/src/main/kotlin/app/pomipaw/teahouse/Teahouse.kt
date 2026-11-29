package app.pomipaw.teahouse

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val Paper = Color(0xFFFAF6EC)
private val Ink = Color(0xFF453B30)
private val Sage = Color(0xFF4C6345)
private val Mist = Color(0xFFE8EEDC)
private val Cream = Color(0xFFFFFDF6)

private fun leaves(count: Int) = if (count == 1) "1 tea leaf" else "$count tea leaves"
private fun cups(count: Int) = if (count == 1) "1 cup" else "$count cups"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Teahouse(
    studio: StudioStore,
    shop: PlusStore,
    active: Boolean,
    alerts: (Boolean) -> Unit,
    buy: () -> Unit,
    play: (Sound) -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var panel by rememberSaveable { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val data = studio.data
    val colorScheme = lightColorScheme(primary = Sage, onPrimary = Color.White,
        onSurface = Ink, surface = Cream, background = Paper, secondaryContainer = Mist,
        onSecondaryContainer = Sage, surfaceContainer = Paper)
    LaunchedEffect(active, data.run?.began) {
        if (active && data.run?.began != null) {
            while (true) {
                now = System.currentTimeMillis()
                studio.settle(now)
                delay(250)
            }
        }
    }
    LaunchedEffect(active, shop.unlocked, data.sound) {
        play(if (active && (shop.unlocked || data.sound in listOf(Sound.Quiet, Sound.Rain))) data.sound else Sound.Quiet)
    }
    LaunchedEffect(panel) { if (panel == "Plus") shop.load() }

    MaterialTheme(colorScheme = colorScheme) {
        val tabs = listOf("Tea room", "Tea shelf", "Journal")
        Scaffold(
            containerColor = Paper,
            topBar = {
                TopAppBar(
                    title = { Text("Pomipaw", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Paper),
                    actions = { TextButton(onClick = { panel = "Plus" }) { Text("✦ Plus") } }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Cream) {
                    tabs.forEachIndexed { index, title ->
                        NavigationBarItem(
                            selected = index == tab, onClick = { tab = index },
                            icon = { Text(listOf("⌂", "♨", "▤")[index], fontSize = 22.sp) },
                            label = { Text(title) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = Mist)
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                when (tab) {
                    0 -> TeaRoom(studio, now, shop.unlocked) { panel = "Settings" }
                    1 -> TeaShelf(studio)
                    else -> Journal(data.brews)
                }
            }
        }
        when (panel) {
            "Plus" -> Paywall(shop, buy) { panel = "" }
            "Settings" -> Settings(studio, shop.unlocked, alerts, { panel = "Plus" }, { panel = "" })
        }
        val reward = data.reward
        if (reward != null && panel.isEmpty()) {
            AlertDialog(
                onDismissRequest = { studio.collect(false) },
                title = { Text("Your tea is ready!", fontFamily = FontFamily.Serif) },
                text = {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(painterResource(reward.tea.art), null, Modifier.height(112.dp))
                        Text(reward.tea.label, fontWeight = FontWeight.SemiBold)
                        Text("${leaves(reward.minutes)} earned")
                    }
                },
                confirmButton = { Button(onClick = { studio.collect(true) }) { Text("Start a break") } },
                dismissButton = { TextButton(onClick = { studio.collect(false) }) { Text("Collect cup") } }
            )
        }
        studio.notice?.let { notice ->
            AlertDialog(onDismissRequest = { studio.notice = null }, title = { Text("Pomipaw") },
                text = { Text(notice) }, confirmButton = { TextButton(onClick = { studio.notice = null }) { Text("OK") } })
        }
    }
}

@Composable
private fun TeaRoom(studio: StudioStore, now: Long, plus: Boolean, settings: () -> Unit) {
    val data = studio.data
    var greeting by remember { mutableIntStateOf(0) }
    var confirmEnd by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(data.run?.id) { if (data.run == null) confirmEnd = false }
    LaunchedEffect(greeting) { if (greeting != 0) { delay(2000); greeting = 0 } }
    Column(
        Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pomi’s tea room", fontFamily = FontFamily.Serif, fontSize = 27.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(leaves(data.leaves), color = Sage,
                modifier = Modifier.clip(RoundedCornerShape(24.dp)).background(Mist).padding(9.dp))
        }
        RoomArt(data, plus, greeting != 0) { greeting++ }
        Text(when {
            greeting != 0 -> "A flower for you!"
            data.mode == SessionMode.Rest -> "Let’s rest our paws."
            data.run == null -> "I put the kettle on. Ready when you are!"
            data.run.began == null -> "Take your time. Your tea can wait."
            else -> "I’ll mind the teapot while you focus."
        }, style = MaterialTheme.typography.bodyMedium)
        Card(colors = CardDefaults.cardColors(containerColor = Cream), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SessionMode.entries.forEach { mode ->
                        FilterChip(selected = data.mode == mode,
                            onClick = { studio.change { it.copy(mode = mode) } },
                            label = { Text(mode.label) }, enabled = data.run == null)
                    }
                }
                val time = data.timer(now)
                Text(String.format(Locale.ROOT, "%02d:%02d", time / 60, time % 60),
                    fontFamily = FontFamily.Serif, fontSize = 59.sp, lineHeight = 63.sp,
                    textAlign = TextAlign.Center)
                if (data.run == null && !data.openEnded) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        val presets = if (data.mode == SessionMode.Focus) listOf(15, 25, 50) else listOf(5, 10, 15)
                        presets.forEach { min ->
                            FilterChip(selected = data.minutes == min,
                                onClick = { studio.change {
                                    if (it.mode == SessionMode.Focus) it.copy(focusMinutes = min) else it.copy(breakMinutes = min)
                                } }, label = { Text("$min min") })
                        }
                    }
                }
                if (data.mode == SessionMode.Focus) TeaPicker(studio)
                val action = when {
                    data.run?.began != null -> "Pause"
                    data.run != null -> "Resume"
                    data.mode == SessionMode.Focus -> "Start focus"
                    else -> "Start break"
                }
                Button(onClick = studio::toggle, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(action) }
                data.run?.let { run ->
                    TextButton(onClick = {
                        val stamp = System.currentTimeMillis()
                        if (run.mode == SessionMode.Rest || (run.target == null && run.duration(stamp) >= 60_000)) {
                            studio.change { it.finish(stamp, manual = true) }
                        } else confirmEnd = true
                    }) { Text(if (run.target == null) "Finish focus" else "End session") }
                }
            }
        }
        OutlinedButton(onClick = settings, modifier = Modifier.fillMaxWidth()) { Text("Room & timer settings") }
    }
    if (confirmEnd && data.run != null) {
        AlertDialog(onDismissRequest = { confirmEnd = false }, title = { Text("End this session?") },
            text = { Text("An unfinished focus session won’t brew a cup.") },
            confirmButton = { TextButton(onClick = {
                confirmEnd = false
                studio.change { it.finish(System.currentTimeMillis(), manual = true) }
            }) { Text("End session") } },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("Keep focusing") } })
    }
}

@Composable
private fun RoomArt(data: Studio, plus: Boolean, greeting: Boolean, pet: () -> Unit) {
    val motion = rememberInfiniteTransition(label = "Pomi breathing")
    val breathe by motion.animateFloat(initialValue = 1f, targetValue = 0.97f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "Breath")
    val frame by motion.animateFloat(initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "Tea pour")
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1.55f).clip(RoundedCornerShape(22.dp))) {
        Image(painterResource(R.drawable.studio), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (plus && data.light != Light.Sun) {
            val tint = if (data.light == Light.Night) Color(0x66343776) else Color(0x38ED924A)
            Box(Modifier.fillMaxSize().background(tint))
        }
        data.display?.let { tea ->
            Image(painterResource(tea.art), null, Modifier.width(maxWidth * 0.15f)
                .offset(x = maxWidth * 0.17f, y = maxHeight * 0.74f))
        }
        val sprite = when {
            greeting -> R.drawable.wave
            data.mode == SessionMode.Rest -> R.drawable.nap
            data.run?.began != null && frame > 0.42f -> R.drawable.pour
            data.run != null -> R.drawable.ready
            else -> R.drawable.pomi
        }
        Image(painterResource(sprite), "Say hello to Pomi", Modifier.width(maxWidth * 0.34f)
            .offset(x = maxWidth * 0.41f, y = maxHeight * 0.47f)
            .scale(scaleX = 1f, scaleY = breathe)
            .clip(RoundedCornerShape(24.dp)).clickable(onClick = pet))
    }
}

@Composable
private fun TeaPicker(studio: StudioStore) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }, enabled = studio.data.run == null) {
            Image(painterResource(studio.data.tea.art), null, Modifier.size(36.dp))
            Spacer(Modifier.width(9.dp))
            Text("${studio.data.tea.label}  ▾")
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            Tea.entries.forEach { tea ->
                DropdownMenuItem(text = { Text(tea.label) }, onClick = {
                    studio.change { it.copy(tea = tea) }
                    menu = false
                })
            }
        }
    }
}

@Composable
private fun TeaShelf(studio: StudioStore) {
    var selected by rememberSaveable { mutableStateOf<Tea?>(null) }
    val data = studio.data
    Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Your tea shelf", fontFamily = FontFamily.Serif, fontSize = 29.sp)
        Tea.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { tea ->
                    Card(onClick = { selected = tea }, modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Cream)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painterResource(tea.art), null, Modifier.height(84.dp))
                            Text(tea.label, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
                            Text("${data.brews.count { it.tea == tea }} brewed", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
    selected?.let { tea ->
        val owned = tea in data.owned
        val displayed = tea == data.display
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(tea.label) },
            text = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(painterResource(tea.art), null, Modifier.height(114.dp))
                    TextButton(onClick = {
                        studio.change { next ->
                            when {
                                displayed -> next.copy(display = null)
                                owned -> next.copy(display = tea)
                                next.leaves >= 5 -> next.copy(leaves = next.leaves - 5, owned = next.owned + tea, display = tea)
                                else -> next
                            }
                        }
                        selected = null
                    }, enabled = owned || data.leaves >= 5) {
                        Text(if (displayed) "Remove keepsake" else if (owned) "Display keepsake" else "Display keepsake · 5 leaves")
                    }
                }
            },
            confirmButton = { Button(onClick = {
                studio.change { it.copy(tea = tea) }
                selected = null
            }, enabled = data.run == null) { Text("Brew this tea") } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Done") } }
        )
    }
}

@Composable
private fun Journal(brews: List<Brew>) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val date = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withZone(zone)
    val byDay = brews.groupBy { Instant.ofEpochMilli(it.ended).atZone(zone).toLocalDate() }
    LazyColumn(Modifier.widthIn(max = 620.dp).fillMaxWidth(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        item {
            Text("Focus journal", fontSize = 29.sp, fontFamily = FontFamily.Serif)
            val entries = byDay[today].orEmpty()
            Text("Today · ${entries.sumOf { it.millis } / 60_000} min focused · ${cups(entries.size)}")
            Spacer(Modifier.height(18.dp))
            Text("Past seven days", fontWeight = FontWeight.SemiBold)
        }
        items((0L..6L).toList()) { offset ->
            val day = today.minusDays(offset)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(day.format(DateTimeFormatter.ofPattern("EEE, MMM d")))
                Text("${byDay[day].orEmpty().sumOf { it.millis } / 60_000} min")
            }
        }
        item {
            Spacer(Modifier.height(12.dp))
            Text("Brew history", fontWeight = FontWeight.SemiBold)
            if (brews.isEmpty()) Text("Your finished focus sessions will appear here.")
        }
        items(brews, key = Brew::id) { brew ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Cream).padding(9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(brew.tea.art), null, Modifier.size(42.dp))
                Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
                    Text(brew.tea.label, fontWeight = FontWeight.SemiBold)
                    Text(date.format(Instant.ofEpochMilli(brew.ended)), style = MaterialTheme.typography.labelSmall)
                }
                Text("${brew.minutes} min")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Settings(studio: StudioStore, plus: Boolean, alerts: (Boolean) -> Unit, upgrade: () -> Unit, close: () -> Unit) {
    val data = studio.data
    ModalBottomSheet(onDismissRequest = close, containerColor = Cream) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Room & timer settings", fontFamily = FontFamily.Serif, fontSize = 24.sp)
            MinuteOption("Focus", data.focusMinutes, data.run == null) { next -> studio.change { it.copy(focusMinutes = next) } }
            MinuteOption("Break", data.breakMinutes, data.run == null) { next -> studio.change { it.copy(breakMinutes = next) } }
            ToggleRow("Count-up focus", data.countUp, data.run == null) { enabled -> studio.change { it.copy(countUp = enabled) } }
            ToggleRow("Timer alerts", data.alerts, true, alerts)
            HorizontalDivider()
            Text("Room lighting", fontWeight = FontWeight.SemiBold)
            Light.entries.forEach { light ->
                val locked = light != Light.Sun && !plus
                TextButton(onClick = {
                    if (locked) upgrade() else studio.change { it.copy(light = light) }
                }) { Text(light.label + if (locked) " · Plus" else if (light == data.light) " ✓" else "") }
            }
            Text("Soundscape", fontWeight = FontWeight.SemiBold)
            Sound.entries.forEach { sound ->
                val locked = sound in listOf(Sound.Forest, Sound.Hearth) && !plus
                TextButton(onClick = {
                    if (locked) upgrade() else studio.change { it.copy(sound = sound) }
                }) { Text(sound.label + if (locked) " · Plus" else if (sound == data.sound) " ✓" else "") }
            }
            StoreLinks()
            TextButton(onClick = close) { Text("Done") }
        }
    }
}

@Composable
private fun MinuteOption(name: String, value: Int, enabled: Boolean, set: (Int) -> Unit) {
    var edit by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    TextButton(enabled = enabled, onClick = { input = value.toString(); edit = true }) { Text("$name · $value min") }
    if (edit) {
        val minutes = input.toIntOrNull()
        AlertDialog(onDismissRequest = { edit = false }, title = { Text("$name minutes") },
            text = {
                OutlinedTextField(value = input, onValueChange = { input = it.filter(Char::isDigit).take(3) },
                    label = { Text("1 to 180") }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
            },
            confirmButton = {
                Button(onClick = { minutes?.let(set); edit = false }, enabled = minutes != null && minutes in 1..180) { Text("Save") }
            }, dismissButton = { TextButton(onClick = { edit = false }) { Text("Cancel") } })
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled,
            modifier = Modifier.semantics { contentDescription = title })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Paywall(shop: PlusStore, buy: () -> Unit, close: () -> Unit) {
    ModalBottomSheet(onDismissRequest = close, containerColor = Cream,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.wave), null, Modifier.height(123.dp))
            Text("Pomipaw Plus", fontSize = 31.sp, fontFamily = FontFamily.Serif)
            Text("Unlock two room lighting themes and two extra soundscapes.", textAlign = TextAlign.Center)
            if (shop.unlocked) Text("Plus is active", color = Sage)
            else {
                Text("One-time purchase. No subscription.")
                val price = shop.price
                if (price != null) Button(onClick = buy, enabled = !shop.busy) { Text("Unlock Plus · $price") }
                else if (!shop.busy) OutlinedButton(onClick = shop::load) { Text("Retry loading price") }
            }
            if (shop.busy) CircularProgressIndicator(Modifier.size(24.dp))
            shop.message?.let { Text(it, textAlign = TextAlign.Center) }
            TextButton(onClick = shop::restore, enabled = !shop.busy) { Text("Restore purchases") }
            StoreLinks()
            TextButton(onClick = close) { Text("Done") }
        }
    }
}

@Composable
private fun StoreLinks() {
    val uri = LocalUriHandler.current
    if (BuildConfig.PRIVACY_URL.startsWith("https://")) {
        TextButton(onClick = { runCatching { uri.openUri(BuildConfig.PRIVACY_URL) } }) { Text("Privacy policy") }
    }
    TextButton(onClick = { runCatching { uri.openUri("https://play.google.com/intl/en_us/about/play-terms/") } }) { Text("Google Play terms") }
}


