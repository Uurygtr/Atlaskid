package com.atlaskid.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import org.json.JSONArray
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import org.json.JSONObject
import java.net.URI

private val WarmCream = Color(0xFFFFF9F2)
private val SkyBlue = Color(0xFFDCEEFF)
private val Lavender = Color(0xFF8D70D8)
private val SoftLavender = Color(0xFFEDE5FF)
private val Mint = Color(0xFFDDF4E7)
private val Butter = Color(0xFFFFF1B8)
private val Peach = Color(0xFFFFE4D5)
private val Coral = Color(0xFFF29A8D)
private val Navy = Color(0xFF242344)
private val Secondary = Color(0xFF777493)

private tailrec fun Context.hostActivity(): Activity? = when(this) {
    is Activity -> this
    is ContextWrapper -> if(baseContext === this) null else baseContext.hostActivity()
    else -> null
}

private const val FallbackChildFact = "Bugün merak ettiğin bir şeyi araştırmayı unutma!"
private val ComicSansLike = FontFamily.SansSerif

class ComposeMainActivity : ComponentActivity() {
    override fun onResume(){super.onResume(); SessionGate.ensureBoot(this); DeviceControl.reconcile(this)}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SessionGate.ensureBoot(this)
        setContent { AtlaskidTheme { ChildHomeScreen() } }
        routeApprovedHome(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        routeApprovedHome(intent)
    }

    private fun routeApprovedHome(intent: Intent?) {
        if (intent?.hasCategory(Intent.CATEGORY_HOME) != true || DeviceControl.managed(this) || SessionGate.state(this) != "CHILD_ACTIVE") return
        try {
            val home = DeviceControl.launcher(this) ?: return
            startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) { DeviceControl.error(this, e) }
    }
}

@Composable
private fun AtlaskidTheme(content: @Composable () -> Unit) {
    val comicTypography = Typography().run {
        copy(
            displayLarge = displayLarge.copy(fontFamily = ComicSansLike),
            displayMedium = displayMedium.copy(fontFamily = ComicSansLike),
            displaySmall = displaySmall.copy(fontFamily = ComicSansLike),
            headlineLarge = headlineLarge.copy(fontFamily = ComicSansLike),
            headlineMedium = headlineMedium.copy(fontFamily = ComicSansLike),
            headlineSmall = headlineSmall.copy(fontFamily = ComicSansLike),
            titleLarge = titleLarge.copy(fontFamily = ComicSansLike),
            titleMedium = titleMedium.copy(fontFamily = ComicSansLike),
            titleSmall = titleSmall.copy(fontFamily = ComicSansLike),
            bodyLarge = bodyLarge.copy(fontFamily = ComicSansLike),
            bodyMedium = bodyMedium.copy(fontFamily = ComicSansLike),
            bodySmall = bodySmall.copy(fontFamily = ComicSansLike),
            labelLarge = labelLarge.copy(fontFamily = ComicSansLike),
            labelMedium = labelMedium.copy(fontFamily = ComicSansLike),
            labelSmall = labelSmall.copy(fontFamily = ComicSansLike)
        )
    }
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) AtlasDesign.dark else AtlasDesign.light,
        typography = comicTypography
    ) {
        Surface(color=MaterialTheme.colorScheme.background,contentColor=MaterialTheme.colorScheme.onBackground,content=content)
    }
}

@Composable
fun ChildHomeScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("child_session", Context.MODE_PRIVATE) }
    val existingParentSetup = remember(context) { ParentAuth(context).configured() }
    var remainingMs by remember { mutableLongStateOf(SessionGate.displayRemaining(context)) }
    var approved by remember { mutableStateOf(prefs.getBoolean("parent_approved", false)) }
    var activeSessionPresented by remember { mutableStateOf(approved) }
    var requestSent by remember { mutableStateOf(prefs.getBoolean("unlock_requested", false)) }
    var settings by remember { mutableStateOf(false) }
    var setupDone by remember { mutableStateOf(prefs.getBoolean("setup_complete", existingParentSetup)) }
    var educationPreview by remember { mutableStateOf(false) }
    var academyOpen by rememberSaveable { mutableStateOf(false) }
    var incomingCall by remember { mutableStateOf(false) }
    var incomingLocation by remember { mutableStateOf(false) }
    val expired = remainingMs <= 0L
    androidx.activity.compose.BackHandler(enabled = DeviceControl.managed(context) && !DeviceControl.maintenance(context) && !approved) { }
    LaunchedEffect(context) {
        while (true) {
            withContext(Dispatchers.IO) {
                try { LanClient.sync(context) } catch (e: Exception) { SessionGate.disconnected(context,e) }
            }
            delay(3000)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            incomingCall = context.getSharedPreferences("family_call", 0).getString("incoming_id", "")?.isNotEmpty() == true
            incomingLocation = context.getSharedPreferences("family_location", 0).getString("incoming_id", "")?.isNotEmpty() == true
            educationPreview = prefs.getBoolean("education_preview", false)
            val latest = SessionGate.displayRemaining(context)
            val latestApproved = prefs.getBoolean("parent_approved", false)
            val latestRequest = prefs.getBoolean("unlock_requested", false)
            if (latest != remainingMs) remainingMs = latest
            if (latestApproved != approved) approved = latestApproved
            if (latestApproved) academyOpen = false
            if (latestRequest != requestSent) requestSent = latestRequest
            if (!settings) context.hostActivity()?.let { DeviceControl.present(it) }
            delay(1000)
        }
    }
    LaunchedEffect(setupDone) {
        if (setupDone && context.getSharedPreferences("pair", 0).contains("pin")) startTimerService(context)
    }
    LaunchedEffect(approved) {
        if (approved && remainingMs > 0L) startTimerService(context)
    }
    LaunchedEffect(approved, settings) {
        if (!approved) activeSessionPresented = false
        else if (!activeSessionPresented && !settings && !DeviceControl.managed(context)) {
            // Only the transition to a newly approved standard-mode session
            // leaves the app. Reopening AtlasKid remains possible to see time.
            activeSessionPresented = true
            try {
                val home = DeviceControl.launcher(context)
                if (home != null) context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(home).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                else (context as? Activity)?.moveTaskToBack(true)
            } catch (e: Exception) { DeviceControl.error(context, e) }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!setupDone) {
            FirstRunSetup(onComplete = { setupDone = true })
        } else {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            if (incomingLocation) {
                Button(onClick = { context.startActivity(Intent(context, FamilyLocationActivity::class.java)) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Text("Konum paylaşma isteğini gör") }
            }
            if (incomingCall) {
                Button(onClick = { context.startActivity(CallNotifier.callIntent(context)) }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("Gelen aile görüşmesi isteğini gör")
                }
            }
            if (approved || expired) MascotHeader() else WaitingHeader()
            when {
                expired || educationPreview || academyOpen -> EducationMode(educationPreview, fromWaiting=academyOpen) {
                    prefs.edit().putBoolean("education_preview", false).apply()
                    educationPreview = false
                    academyOpen = false
                }
                approved -> { ActiveTimerContent(remainingMs); AllowedApps() }
                else -> WaitingContent(remainingMs, requestSent, onAcademy = { academyOpen = true }) {
                    SessionGate.request(context)
                    requestSent = true
                }
            }
        }
        FloatingActionButton(
            onClick = { settings = true },
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp, top = 12.dp).size(64.dp),
            containerColor = SoftLavender,
            contentColor = Lavender,
            shape = CircleShape
        ) { ParentSettingsGlyph() }
        }
    }

    if (settings) ParentSettingsDialog(
        context = context,
        prefs = prefs,
        requestSent = requestSent,
        onApproved = {
            approved = true
            requestSent = false
            remainingMs = SessionGate.displayRemaining(context)
        },
        onCloseApp = { minutes -> context.hostActivity()?.let { DeviceControl.beginMaintenance(it, minutes) }; settings = false },
        onDismiss = { settings = false }
    )
}

@Composable
private fun FirstRunSetup(onComplete: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("setup", Context.MODE_PRIVATE) }
    val auth = remember(context) { ParentAuth(context) }
    var parentName by remember { mutableStateOf("") }
    var childName by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AtlasBrandIcon(Modifier.size(62.dp))
            Column(Modifier.padding(start = 12.dp)) {
                Text("AtlasKid", color = MaterialTheme.colorScheme.onBackground, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                Text("Aile kurulumu", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            }
        }
        Text("Hoş geldiniz!", color = MaterialTheme.colorScheme.onBackground, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Başlamadan önce ebeveyn bilgilerini ve güvenlik şifresini oluşturalım.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp)
        OutlinedTextField(parentName, { parentName = it; error = null }, label = { Text("Ebeveyn adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(childName, { childName = it; error = null }, label = { Text("Çocuğun adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(age, { age = it.filter(Char::isDigit); error = null }, label = { Text("Çocuğun yaşı") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it; error = null }, label = { Text("Ebeveyn şifresi (en az 8 karakter)") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(confirm, { confirm = it; error = null }, label = { Text("Şifre tekrar") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        error?.let { Text(it, color = Color(0xFFB3261E), fontSize = 13.sp) }
        Button(onClick = {
            try {
                val years = age.toIntOrNull() ?: throw IllegalArgumentException("Çocuğun yaşını girin.")
                if (parentName.trim().isEmpty() || childName.trim().isEmpty()) throw IllegalArgumentException("Ad alanlarını doldurun.")
                if (years !in 3..17) throw IllegalArgumentException("Yaş 3 ile 17 arasında olmalı.")
                if (password.length < 8) throw IllegalArgumentException("Şifre en az 8 karakter olmalı.")
                if (password != confirm) throw IllegalArgumentException("Şifreler eşleşmiyor.")
                auth.setup(password)
                prefs.edit().putString("parent_name", parentName.trim()).putString("child_name", childName.trim()).putInt("child_age", years).apply()
                context.getSharedPreferences("child_session", Context.MODE_PRIVATE).edit().putBoolean("setup_complete", true).apply()
                onComplete()
            } catch (e: Exception) { error = e.message ?: "Kurulum tamamlanamadı." }
        }, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(20.dp)) { Text("Kurulumu tamamla", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
    }
}

private const val DAILY_MS = 60L * 60L * 1000L

private fun startTimerService(context: Context) {
    if (Build.VERSION.SDK_INT >= 33 && context is Activity &&
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        context.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 4106)
    }
    val intent = Intent(context, ScreenTimeService::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
    else context.startService(intent)
}

@Composable
private fun WaitingHeader() {
    Row(Modifier.fillMaxWidth().padding(end = 76.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        AtlasBrandIcon(Modifier.size(58.dp))
        Text("AtlasKid", Modifier.padding(start = 12.dp), color = MaterialTheme.colorScheme.onBackground, fontSize = 29.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WaitingContent(remainingMs: Long, requestSent: Boolean, onAcademy: () -> Unit, onRequest: () -> Unit) {
    val palette=MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        DiscoveryCard()
        Text("Eğlenmek için izin isteyebilir ya da Akademi’de öğrenmeye devam edebilirsin.",color=palette.onBackground.copy(alpha=.75f),style=MaterialTheme.typography.bodyLarge)
        Surface(shape=RoundedCornerShape(32.dp),color=palette.primaryContainer,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("SENİN ZAMANIN",color=palette.onPrimaryContainer,style=MaterialTheme.typography.labelLarge,letterSpacing=1.5.sp)
                TimerRing((remainingMs / 1000L).toInt(), palette.onPrimaryContainer)
                Text("Sayaç ebeveyn onayıyla başlar.",color=palette.onPrimaryContainer,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
            }
        }
        Button(onClick=onRequest,enabled=!requestSent,modifier=Modifier.fillMaxWidth().height(64.dp),shape=RoundedCornerShape(22.dp)) {
            Icon(Icons.Outlined.Send,contentDescription=null);Spacer(Modifier.width(10.dp));Text(if(requestSent)"Yanıt bekleniyor" else "Kullanım izni iste",fontWeight=FontWeight.Bold)
        }
        OutlinedButton(onClick=onAcademy,modifier=Modifier.fillMaxWidth().height(60.dp),shape=RoundedCornerShape(22.dp)) {
            Icon(Icons.Outlined.School,contentDescription=null);Spacer(Modifier.width(10.dp));Text("Akademi’ye git",fontWeight=FontWeight.SemiBold)
        }
        Text(if(requestSent)"İsteğin kaydedildi. Ebeveynin yanıt verdiğinde haber alacaksın." else "İstersen beklerken matematik alıştırması yapabilirsin.",color=palette.onBackground.copy(alpha=.72f),style=MaterialTheme.typography.bodyMedium)
        if(!DeviceControl.managed(LocalContext.current)) Text("Cihaz koruması şu anda etkin değil.",color=palette.onBackground.copy(alpha=.72f),style=MaterialTheme.typography.bodySmall)
    }
}

private fun discoveryCards(context: Context): List<JSONObject> {
    fun read(raw: String): List<JSONObject> = try {
        val array = JSONArray(raw.trimStart('\uFEFF'))
        (0 until array.length()).mapNotNull { array.optJSONObject(it) }
            .filter { it.optString("title").isNotBlank() && it.optString("fact").isNotBlank() }
    } catch (_: Exception) { emptyList() }
    val builtIn = context.resources.openRawResource(R.raw.ak_discovery_cards).bufferedReader().use { it.readText() }
    val custom = context.getSharedPreferences("discovery_library", Context.MODE_PRIVATE).getString("cards", "[]") ?: "[]"
    val grade = context.getSharedPreferences("discovery_library", Context.MODE_PRIVATE).getInt("grade", 2)
    return read(builtIn).filter { card ->
        val grades = card.optJSONArray("grades") ?: return@filter true
        (0 until grades.length()).any { grades.optInt(it) == grade }
    } + read(custom)
}

@Composable
private fun DiscoveryCard() {
    val context = LocalContext.current
    val library = remember(context) { context.getSharedPreferences("discovery_library", Context.MODE_PRIVATE) }
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(library) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == "cards" || key == "grade") revision++ }
        library.registerOnSharedPreferenceChangeListener(listener)
        onDispose { library.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var cards by remember(revision) { mutableStateOf(discoveryCards(context).shuffled()) }
    var index by remember(revision) { mutableIntStateOf(0) }
    var showAnswer by remember(revision) { mutableStateOf(false) }
    if (cards.isEmpty()) return
    val card = cards[index % cards.size]
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(30.dp), color = colors.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val today = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE", Locale.forLanguageTag("tr-TR"))) }
            Text(today, style = MaterialTheme.typography.labelLarge, color = colors.onSecondaryContainer)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 420.dp
                @Composable fun Details(modifier: Modifier = Modifier) {
                    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(card.optString("topic", "Keşif"), color = colors.primary, style = MaterialTheme.typography.labelLarge)
                        Text(card.optString("title"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colors.onSecondaryContainer)
                        Text(card.optString("fact"), color = colors.onSecondaryContainer, style = MaterialTheme.typography.bodyLarge)
                        Text(card.optString("question"), color = colors.onSecondaryContainer, fontWeight = FontWeight.SemiBold)
                        if (showAnswer) Text(card.optString("answer"), color = colors.primary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showAnswer = !showAnswer }) { Text(if (showAnswer) "Yanıtı gizle" else "Yanıtı gör") }
                            TextButton(onClick = {
                                if (index + 1 < cards.size) index++
                                else {
                                    val next = cards.shuffled()
                                    cards = if (next.size > 1 && next.first() === card) next.drop(1) + next.first() else next
                                    index = 0
                                }
                                showAnswer = false
                            }) { Text("Başka bir bilgi →") }
                        }
                    }
                }
                if (wide) Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Details(Modifier.weight(1f))
                    DiscoveryArtwork(card, Modifier.widthIn(min = 150.dp, max = 300.dp).weight(.55f).height(215.dp))
                } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DiscoveryArtwork(card, Modifier.fillMaxWidth().height(180.dp))
                    Details()
                }
            }
        }
    }
}

@Composable
private fun DiscoveryArtwork(card: JSONObject, modifier: Modifier = Modifier) {
    val title = card.optString("title").lowercase(Locale.forLanguageTag("tr-TR"))
    val topic = card.optString("topic").lowercase(Locale.forLanguageTag("tr-TR"))
    val count = when { "düzine" in title -> 12; "deste" in title || "on nesneyi" in title -> 10; else -> 0 }
    val context = LocalContext.current
    val artwork = card.optString("illustration", "")
    val artworkId = remember(artwork) {
        if (Regex("ak_discovery_[0-9a-f]{14}").matches(artwork)) context.resources.getIdentifier(artwork, "drawable", context.packageName) else 0
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(12.dp)) {
            if (artworkId != 0) {
                Image(painterResource(artworkId), contentDescription = card.optString("illustrationAlt", card.optString("topic", "Keşif görseli")), contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else if (count > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(if (count == 12) "DÜZİNE" else "DESTE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                        val columns = if (count == 12) 4 else 5
                        val rows = (count + columns - 1) / columns
                        val gapX = size.width / (columns + 1)
                        val gapY = size.height / (rows + 1)
                        for (i in 0 until count) drawCircle(if (i % 2 == 0) Color(0xFF9875DC) else Color(0xFF56AEDD), radius = minOf(gapX, gapY) * .3f, center = Offset(gapX * (i % columns + 1), gapY * (i / columns + 1)))
                    }
                    Text("$count tane", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            } else {
                val visual = when {
                    "zaman" in topic || "takvim" in topic -> "📅"
                    "bitki" in title -> "🌱"
                    "el" in title -> "🧼"
                    "su" in title -> "💧"
                    "güvenli" in title -> "🚦"
                    "atık" in title -> "♻️"
                    else -> card.optString("icon", "📖")
                }
                Text(visual, fontSize = 66.sp, modifier = Modifier.semantics { contentDescription = card.optString("topic", "Keşif") })
            }
        }
    }
}

@Composable
private fun SettingsSection(label: String, expanded: Boolean, onExpandedChange: (Boolean) -> Unit, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(if (expanded) "Bölüm açık" else "Bölümü göster", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = expanded, onCheckedChange = onExpandedChange, modifier = Modifier.semantics { contentDescription = "$label bölümünü göster" })
            }
            if (expanded) content()
        }
    }
}

@Composable
private fun DiscoveryLibraryEditor(context: Context) {
    var expanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var fact by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var editing by remember { mutableIntStateOf(-1) }
    val library = remember(context) { context.getSharedPreferences("discovery_library", Context.MODE_PRIVATE) }
    val customCards = remember(revision) { try { JSONArray(library.getString("cards", "[]")) } catch (_: Exception) { JSONArray() } }
    var grade by remember { mutableIntStateOf(library.getInt("grade", 2)) }
    OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) { Text(if (expanded) "İçerik düzenleyicisini kapat" else "Keşif kartı ekle") }
    if (expanded) {
        Text("Keşif kartlarının sınıf düzeyi", fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..3).forEach { level ->
                FilterChip(selected = grade == level, onClick = { if (library.edit().putInt("grade", level).commit()) grade = level }, label = { Text("$level. sınıf") })
            }
        }
        Text("Çocuğun ana ekranına kısa bir bilgi ve soru ekleyin.", style = MaterialTheme.typography.bodySmall)
        for (i in 0 until customCards.length()) {
            val saved = customCards.optJSONObject(i) ?: continue
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(saved.optString("title"), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TextButton(onClick = { editing = i; title = saved.optString("title"); fact = saved.optString("fact"); question = saved.optString("question"); answer = saved.optString("answer") }) { Text("Düzenle") }
                TextButton(onClick = {
                    val remaining = JSONArray()
                    for (n in 0 until customCards.length()) if (n != i) remaining.put(customCards.get(n))
                    if (library.edit().putString("cards", remaining.toString()).commit()) { revision++; editing = -1; status = "Kart silindi." }
                    else status = "Kart silinemedi."
                }) { Text("Sil") }
            }
        }
        OutlinedTextField(title, { title = it }, label = { Text("Başlık") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(fact, { fact = it }, label = { Text("Bilgi") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(question, { question = it }, label = { Text("Soru") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(answer, { answer = it }, label = { Text("Yanıt") }, modifier = Modifier.fillMaxWidth())
        Button(enabled = listOf(title, fact, question, answer).all { it.isNotBlank() }, onClick = {
            try {
                val cards = JSONArray(library.getString("cards", "[]"))
                val card = JSONObject().put("topic", "Ailemden keşif").put("icon", "✨").put("title", title.trim()).put("fact", fact.trim()).put("question", question.trim()).put("answer", answer.trim())
                if (editing >= 0 && editing < cards.length()) cards.put(editing, card) else cards.put(card)
                if (library.edit().putString("cards", cards.toString()).commit()) {
                    title = ""; fact = ""; question = ""; answer = ""; editing = -1; revision++; status = "Kart kaydedildi. Ana ekrandaki kartlar arasına eklendi."
                } else status = "Kart kaydedilemedi."
            } catch (_: Exception) { status = "Kart kaydedilemedi." }
        }) { Text("Kartı kaydet") }
        if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ActiveTimerContent(remainingMs: Long) {
    val palette=MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("ZAMAN SENİN",style=MaterialTheme.typography.labelMedium,letterSpacing=1.5.sp,color=palette.primary,fontWeight=FontWeight.Bold)
        Text("Keyifli bir mola",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold,color=palette.onBackground)
        Text("Süre, AtlasKid arka plandayken de devam eder.",style=MaterialTheme.typography.bodyLarge,color=palette.onSurfaceVariant)
        Surface(shape=RoundedCornerShape(24.dp),color=palette.primaryContainer,contentColor=palette.onPrimaryContainer,modifier=Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text("KALAN SÜREN",style=MaterialTheme.typography.labelMedium,letterSpacing=1.sp)
                TimerRing((remainingMs / 1000L).toInt(),palette.onPrimaryContainer)
                Text("Süren dolduğunda sana haber vereceğiz.",style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
            }
        }
    }
}

@Composable
private fun ExpiredContent(onTaskCompleted: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionTitle("Süren tamamlandı", "Yeni süre için bir görev seç veya kendini geliştir.")
        Surface(shape = RoundedCornerShape(22.dp), color = Peach, modifier = Modifier.fillMaxWidth()) {
            Text("Görevlerini tamamla; beyanın ebeveyn kontrolüne gönderilsin ve onaylanırsa yeni süre kazan.", Modifier.padding(18.dp), color = Navy, fontSize = 15.sp)
        }
        Text("Bugünün görevleri", color = Navy, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        TaskCards()
    }
}

@Composable
private fun ParentSettingsDialog(
    context: Context,
    prefs: SharedPreferences,
    requestSent: Boolean,
    onApproved: () -> Unit,
    onCloseApp: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val auth = remember(context) { ParentAuth(context) }
    val configured = remember { auth.configured() }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf(false) }
    var quickOptions by remember { mutableStateOf(false) }
    var deviceOptions by remember { mutableStateOf(false) }
    var monitoringOptions by remember { mutableStateOf(false) }
    var pairingOptions by remember { mutableStateOf(false) }
    var maintenanceMinutes by remember { mutableIntStateOf(5) }
    val controlPrefs = remember(context) { context.getSharedPreferences("control", Context.MODE_PRIVATE) }
    var quickMaintenance by remember { mutableStateOf(controlPrefs.getBoolean("quick_maintenance", false)) }
    var maintenanceSlide by remember { mutableFloatStateOf(0f) }
    var quickStatus by remember { mutableStateOf("") }
    val recoveryScope = rememberCoroutineScope()
    var recoveryCode by remember { mutableStateOf("") }
    var recoveryBusy by remember { mutableStateOf(false) }
    LaunchedEffect(recoveryCode) { if (recoveryCode.isNotEmpty()) { delay(180000); recoveryCode = "" } }
    LaunchedEffect(verified){if(verified){delay(60000);verified=false;password=""}}
    var error by remember { mutableStateOf<String?>(null) }
    val approve = {
        try {
        SessionGate.approveLocal(context)
        startTimerService(context)
        onApproved()
        onDismiss()
        } catch (e: Exception) { error = e.message }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ebeveyn ayarları", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (requestSent && !verified) Text("Çocuğun açma talebi bekliyor.", color = Secondary)
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = { Text(if (configured) "Ebeveyn şifresi" else "Yeni ebeveyn şifresi") },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showPassword = !showPassword }) { Text(if (showPassword) "Gizle" else "Göster") } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!configured) OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; error = null },
                    label = { Text("Şifre tekrar") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true
                )
                error?.let { Text(it, color = Color(0xFFB3261E), fontSize = 13.sp) }
                if (!verified && quickMaintenance && configured) {
                    Text("Şifresiz hızlı bakım açık: tableti kullanan herkes bakım ve yönetilen mod arasında geçebilir.", style = MaterialTheme.typography.bodySmall)
                    SettingsSection("Hızlı bakım", quickOptions, { quickOptions = it }) {
                        Button(onClick = {
                            quickStatus = context.hostActivity()?.let { DeviceControl.enter(it).optString("message") } ?: "Ekran bulunamadı."
                        }) { Text("Yönetilen çocuk modunu etkinleştir") }
                        if (quickStatus.isNotEmpty()) Text(quickStatus, style = MaterialTheme.typography.bodySmall)
                        Row { listOf(5, 15, 30).forEach { duration -> TextButton(onClick = { maintenanceMinutes = duration }) { Text("$duration dk") } } }
                        Text("$maintenanceMinutes dakika bakım için sağa kaydırın", style = MaterialTheme.typography.labelLarge)
                        Slider(modifier = Modifier.semantics { contentDescription = "Bakım moduna geçmek için kaydırın" }, value = maintenanceSlide, onValueChange = { maintenanceSlide = it }, onValueChangeFinished = {
                            if (maintenanceSlide >= 0.95f) onCloseApp(maintenanceMinutes) else maintenanceSlide = 0f
                        }, valueRange = 0f..1f)
                    }
                }
                if (verified) {
                    Button(enabled = !recoveryBusy, onClick = {
                        recoveryScope.launch {
                            recoveryBusy = true; recoveryCode = ""; error = null
                            try { recoveryCode = withContext(Dispatchers.IO) { LanClient.requestParentRecovery(context).getString("code") } }
                            catch (e: Exception) { error = e.message ?: "PC bağlantısı kurulamadı." }
                            finally { recoveryBusy = false }
                        }
                    }) { Text("PC ebeveyn şifresini kurtar") }
                    if (recoveryCode.isNotEmpty()) Text("PC kurtarma kodu: $recoveryCode · 3 dakika geçerli", fontWeight = FontWeight.Bold)
                    Text(if (DeviceControl.maintenance(context)) "Ebeveyn bakım modu etkin." else "Bakım modu kapalı.")
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Şifresiz hızlı bakım ve yönetilen mod")
                            Text("Açıkken tableti kullanan herkes bakım ve yönetilen mod arasında geçebilir.", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = quickMaintenance, onCheckedChange = { enabled ->
                            if (controlPrefs.edit().putBoolean("quick_maintenance", enabled).commit()) quickMaintenance = enabled
                            else error = "Bakım ayarı kaydedilemedi."
                        })
                    }
                    Text("Bakım süresi: $maintenanceMinutes dakika")
                    Row { listOf(5, 15, 30).forEach { duration -> TextButton(onClick = { maintenanceMinutes = duration }) { Text("$duration dk") } } }
                    DiscoveryLibraryEditor(context)
                    SettingsSection("Cihaz ve çocuk modu", deviceOptions, { deviceOptions = it }) { ControlSetup() }
                    SettingsSection("Analiz ve internet izinleri", monitoringOptions, { monitoringOptions = it }) { MonitoringSetup() }
                    SettingsSection("Ebeveyn paneli bağlantısı", pairingOptions, { pairingOptions = it }) { LanPairingForm(context) }
                    Text("Ebeveyn doğrulandı.", color = Color(0xFF397552), fontWeight = FontWeight.SemiBold)
                    if (requestSent) Text("Açma talebini onaylayarak sayacı başlatabilirsin.", color = Secondary, fontSize = 13.sp)
                }
            }
        },
        dismissButton = {
            if (verified) TextButton(onClick = { onCloseApp(maintenanceMinutes) }) { Text("Bakım moduna geç", color = Color(0xFFB3261E)) }
            else TextButton(onClick = onDismiss) { Text("Vazgeç", color = Secondary) }
        },
        confirmButton = {
            if (verified) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (SessionGate.displayRemaining(context)>0) Button(onClick = approve) { Text("Onayı ver ve başlat") }
                    else TextButton(onClick = onDismiss) { Text("Bitti") }
                }
            } else Button(onClick = {
                try {
                    if (!configured) {
                        if (password.length < 8) throw IllegalArgumentException("En az 8 karakter gerekli.")
                        if (password != confirm) throw IllegalArgumentException("Şifreler eşleşmiyor.")
                        auth.setup(password)
                        verified = true
                    } else {
                        verified = auth.verify(password)
                        if (!verified) error = "Şifre doğru değil."
                    }
                } catch (e: Exception) {
                    error = e.message ?: "Doğrulama başarısız."
                }
            }) { Text(if (configured) "Doğrula" else "Şifreyi kaydet") }
        }
    )
}

@Composable
private fun MascotHeader() {
    val context = LocalContext.current
    val dailyFact = remember(context) {
        context.resources.openRawResource(R.raw.child_facts).bufferedReader().useLines { lines ->
            lines.map(String::trim).filter { it.isNotEmpty() }.toList().randomOrNull()
        } ?: FallbackChildFact
    }
    Row(Modifier.fillMaxWidth().padding(end = 76.dp, bottom = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        AtlasBrandIcon(Modifier.size(64.dp))
        Column(Modifier.padding(start = 13.dp).weight(1f)) {
            Text("AtlasKid", color = MaterialTheme.colorScheme.onBackground, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            Text(dailyFact, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Text("Merhaba! ✨", color = Lavender, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HomeContent(seconds: Int, onNavigate: (Int) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val isTablet = maxWidth >= 650.dp
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (isTablet) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(12.dp)) { HeroCard(seconds); Surface(shape = RoundedCornerShape(50), color = Mint, modifier = Modifier.align(Alignment.CenterHorizontally)) { Row(Modifier.padding(horizontal = 18.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color(0xFF40765B), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Harika gidiyorsun!", color = Color(0xFF40765B), fontSize = 14.sp) } } }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { QuickActionCard(Icons.Outlined.Notifications, "Bildirimler", "Mesajlarını gör", SkyBlue); QuickActionCard(Icons.Outlined.Security, "Gizlilik ve özellik durumu", "Verilerini öğren", Mint); QuickActionCard(Icons.Outlined.TaskAlt, "Görevler", "Bugünkü adımlar", Peach) { onNavigate(1) }; QuickActionCard(Icons.Outlined.EmojiEvents, "Ödüller", "Yıldızlarını gör", Butter) { onNavigate(2) } }
                }
                RewardCard()
                Text("Bugünün görevleri", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                TaskCards()
            } else {
                HeroCard(seconds)
                Surface(shape = RoundedCornerShape(50), color = Mint, modifier = Modifier.align(Alignment.CenterHorizontally)) { Row(Modifier.padding(horizontal = 18.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color(0xFF40765B), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Harika gidiyorsun!", color = Color(0xFF40765B), fontSize = 14.sp) } }
                RewardCard()
                Text("Bugünün görevleri", color = Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                TaskCards()
                SecondaryCards(onNavigate)
            }
        }
    }
}

@Composable
private fun QuickActionCard(icon: ImageVector, title: String, subtitle: String, color: Color, onClick: () -> Unit = {}) { Surface(shape = RoundedCornerShape(22.dp), color = color, modifier = Modifier.fillMaxWidth().clickable { onClick() }) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, contentDescription = null, modifier = Modifier.size(32.dp), tint = Navy); Column(Modifier.padding(start = 13.dp).weight(1f)) { Text(title, color = Navy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Secondary, fontSize = 12.sp) }; Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Navy, modifier = Modifier.size(25.dp)) } } }

@Composable
private fun HeroCard(seconds: Int) {
    Card(
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(26.dp)),
        colors = CardDefaults.cardColors(containerColor = SkyBlue)
    ) {
        Box(Modifier.background(Brush.linearGradient(listOf(SkyBlue, SoftLavender))).padding(18.dp)) {
            Icon(Icons.Outlined.Cloud, contentDescription = null, tint = Color(0xFF9B8ADE), modifier = Modifier.align(Alignment.TopEnd).size(26.dp))
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color(0xFF9B8ADE), modifier = Modifier.align(Alignment.TopEnd).padding(top = 28.dp, end = 44.dp).size(17.dp))
            Icon(Icons.Outlined.Star, contentDescription = null, tint = Color(0xFFE8B55B), modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 12.dp).size(18.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Bugünkü maceran", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                TimerRing(seconds)
                Text("kalan süre", color = Secondary, fontSize = 13.sp)
            }
            GlobeMascot(Modifier.size(57.dp).align(Alignment.BottomEnd).offset(x = 8.dp, y = 16.dp))
        }
    }
}

@Composable
private fun TimerRing(seconds: Int, contentColor: Color = Navy) {
    val progress by animateFloatAsState((seconds / 3600f).coerceIn(0f, 1f), label = "süre")
    Box(Modifier.size(206.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { val stroke = 16.dp.toPx(); val radius = size.minDimension / 2 - stroke; drawCircle(Color(0xFFCFC2F4), radius, style = Stroke(stroke)); drawArc(Lavender, -90f, progress * 360f, false, style = Stroke(stroke, cap = StrokeCap.Round)) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(String.format("%02d:%02d", seconds / 60, seconds % 60), color = contentColor, fontSize = 36.sp, fontWeight = FontWeight.Bold); Text("kalan süre", color = contentColor.copy(alpha=.7f), fontSize = 11.sp) }
    }
}

@Composable
private fun RewardCard() {
    Surface(shape = RoundedCornerShape(24.dp), color = Butter, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.CardGiftcard, contentDescription = "Ödül", modifier = Modifier.size(34.dp), tint = Color(0xFFB66A45))
            Column(Modifier.padding(start = 13.dp).weight(1f)) { Text("Yıldızların", color = Color(0xFF7E4C2E), fontSize = 17.sp, fontWeight = FontWeight.Bold); Text("0 / 5", color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold); Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(5) { Icon(Icons.Outlined.StarBorder, contentDescription = "Boş yıldız", tint = Coral, modifier = Modifier.size(24.dp)) } } }
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color(0xFFE6A940), modifier = Modifier.size(29.dp))
        }
    }
}

private data class DemoTask(val icon: ImageVector, val title: String, val color: Color)

@Composable
private fun TaskCards(onCompleted: (String) -> Unit = {}) {
    val tasks = listOf(DemoTask(Icons.Outlined.CleaningServices, "Dişlerini fırçala", Peach), DemoTask(Icons.Outlined.School, "Çantanı hazırla", Mint), DemoTask(Icons.Outlined.MenuBook, "10 dakika kitap oku", SkyBlue), DemoTask(Icons.Outlined.Language, "İngilizce kelime öğren", SoftLavender), DemoTask(Icons.Outlined.Calculate, "Matematik sorusu çöz", Butter), DemoTask(Icons.Outlined.SportsEsports, "Mini hafıza oyunu", Peach))
    BoxWithConstraints(Modifier.fillMaxWidth()) { if (maxWidth >= 620.dp) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { tasks.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { row.forEach { TaskCard(it, Modifier.weight(1f), onCompleted) } } } } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { tasks.forEach { TaskCard(it, Modifier.fillMaxWidth(), onCompleted) } } }
}

@Composable
private fun TaskCard(task: DemoTask, modifier: Modifier, onCompleted: (String) -> Unit = {}) {
    var done by rememberSaveable(task.title) { mutableStateOf(false) }
    val cardColor by animateColorAsState(if (done) Mint else task.color, label = "görev")
    Surface(shape = RoundedCornerShape(22.dp), color = cardColor, modifier = modifier.clickable { if (!done) { done = true; onCompleted(task.title) } else done = false }) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(task.icon, contentDescription = task.title, modifier = Modifier.size(31.dp), tint = Navy); Column(Modifier.padding(start = 11.dp).weight(1f)) { Text(task.title, color = Navy, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Text(if (done) "Tamamlandı" else "+ yıldız kazan", color = Secondary, fontSize = 12.sp) }; Icon(if (done) Icons.Outlined.CheckCircle else Icons.Outlined.StarBorder, contentDescription = if (done) "Tamamlandı" else "Tamamlanmadı", tint = if (done) Color(0xFF397552) else Coral, modifier = Modifier.size(28.dp)) }
    }
}

@Composable
private fun SecondaryCards(onNavigate: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CompactCard(Icons.Outlined.Notifications, "Bildirimler", "Görevlerini ve ebeveyn mesajlarını gör", SkyBlue)
        CompactCard(Icons.Outlined.Security, "Gizlilik ve özellik durumu", "Verilerinin nasıl kullanıldığını öğren", Mint)
        QuickActionCard(Icons.Outlined.TaskAlt, "Görevler", "Bugünkü adımlar", Peach) { onNavigate(1) }
        QuickActionCard(Icons.Outlined.EmojiEvents, "Ödüller", "Yıldızlarını gör", Butter) { onNavigate(2) }
    }
}

@Composable
private fun CompactCard(icon: ImageVector, title: String, subtitle: String, color: Color) { Surface(shape = RoundedCornerShape(20.dp), color = color, modifier = Modifier.fillMaxWidth().clickable { }) { Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, contentDescription = null, modifier = Modifier.size(27.dp), tint = Navy); Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(title, color = Navy, fontSize = 16.sp, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Secondary, fontSize = 12.sp) }; Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Navy, modifier = Modifier.size(24.dp)) } } }

@Composable
private fun TasksScreen(onHome: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { HomeBackButton(onHome); SectionTitle("Bugünün görevleri", "Her küçük adım seni hedeflerine yaklaştırır. ✨"); TaskCards(); Surface(shape = RoundedCornerShape(22.dp), color = SoftLavender, modifier = Modifier.fillMaxWidth()) { Text("Tamamladığın görevler ebeveyn onayından sonra ödüle dönüşür.", Modifier.padding(17.dp), color = Secondary, fontSize = 14.sp) } }
}

@Composable
private fun RewardsScreen(onHome: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { HomeBackButton(onHome);
        SectionTitle("Yıldızların", "Görevlerini tamamla, ödülünü kazan.")
        RewardCard()
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SoftLavender,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Navy, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Bekleyen talepler", color = Navy, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Onay bekleyen ödüllerin burada görünecek.",
                    color = Secondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Peach,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.History, contentDescription = null, tint = Navy, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ödül geçmişi", color = Navy, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "İlk yıldızını kazanmak için bir görev seçebilirsin. ✨",
                    color = Secondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileScreen(onHome: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { HomeBackButton(onHome); SectionTitle("Profil", "Güvenli ve dengeli ekran zamanı için birlikte ilerliyoruz."); Surface(shape = RoundedCornerShape(24.dp), color = SkyBlue, modifier = Modifier.fillMaxWidth()) { Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) { GlobeMascot(Modifier.size(70.dp)); Column(Modifier.padding(start = 14.dp)) { Text("AtlasKid macerası", color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text("Her gün yeni bir küçük adım.", color = Secondary, fontSize = 13.sp) } } }; CompactCard(Icons.Outlined.Favorite, "Güvenli kullanım", "Ebeveyn onayı ve gizlilik bilgileri", Mint); CompactCard(Icons.Outlined.AutoAwesome, "Bugünkü hedef", "Dengeli, neşeli ve meraklı kal", Butter) }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) { Text(title, color = Navy, fontSize = 28.sp, fontWeight = FontWeight.Bold); Text(subtitle, color = Secondary, fontSize = 14.sp) }

@Composable
private fun HomeBackButton(onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(74.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.filledTonalButtonColors(containerColor = SoftLavender, contentColor = Navy)
    ) {
        Icon(Icons.Outlined.Home, contentDescription = "Ana sayfa", modifier = Modifier.size(34.dp))
        Spacer(Modifier.width(12.dp))
        Text("Ana sayfa", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ParentSettingsGlyph() {
    Canvas(Modifier.size(38.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val outer = size.minDimension * 0.31f
        val spoke = size.minDimension * 0.12f
        drawCircle(Navy, outer, center, style = Stroke(size.minDimension * 0.09f))
        drawCircle(Navy, size.minDimension * 0.10f, center)
        repeat(8) { index ->
            rotate(index * 45f, center) {
                drawRoundRect(
                    color = Navy,
                    topLeft = Offset(center.x - spoke / 2f, center.y - outer - spoke * 0.9f),
                    size = Size(spoke, spoke * 1.35f),
                    cornerRadius = CornerRadius(spoke / 2f)
                )
            }
        }
    }
}

@Composable
private fun AtlasBrandIcon(modifier: Modifier = Modifier) { Image(painter = painterResource(R.drawable.atlas_brand_icon), contentDescription = null, modifier = modifier) }

@Composable
private fun GlobeMascot(modifier: Modifier = Modifier) { Canvas(modifier) { val r = size.minDimension * .42f; val c = Offset(size.width / 2, size.height / 2); drawCircle(color = Color(0xFFB8D9F3), radius = r, center = c); val land = Path().apply { moveTo(c.x-r*.7f,c.y-r*.1f); cubicTo(c.x-r*.4f,c.y-r*.6f,c.x,c.y-r*.5f,c.x+r*.1f,c.y-r*.2f); cubicTo(c.x+r*.5f,c.y-r*.1f,c.x+r*.3f,c.y+r*.3f,c.x-r*.1f,c.y+r*.2f); cubicTo(c.x-r*.3f,c.y+r*.6f,c.x-r*.6f,c.y+r*.4f,c.x-r*.7f,c.y-r*.1f) }; drawPath(land, Color(0xFF8FC0A8)); drawCircle(color = Color(0xFF33406A), radius = r*.07f, center = c.copy(x=c.x-r*.28f,y=c.y-r*.08f)); drawCircle(color = Color(0xFF33406A), radius = r*.07f, center = c.copy(x=c.x+r*.28f,y=c.y-r*.08f)); drawCircle(color = Color(0xFFF3A8B1), radius = r*.1f, center = c.copy(x=c.x-r*.48f,y=c.y+r*.12f)); drawCircle(color = Color(0xFFF3A8B1), radius = r*.1f, center = c.copy(x=c.x+r*.48f,y=c.y+r*.12f)); drawArc(color = Color(0xFF33406A), startAngle = 20f, sweepAngle = 140f, useCenter = false, topLeft = Offset(c.x-r*.3f,c.y-r*.05f), size = Size(r*.6f,r*.43f), style = Stroke(r*.06f, cap = StrokeCap.Round)) } }

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable fun ChildHomePhonePreview() { AtlaskidTheme { ChildHomeScreen() } }

@Preview(showBackground = true, widthDp = 800, heightDp = 1280)
@Composable fun ChildHomeTabletPreview() { AtlaskidTheme { ChildHomeScreen() } }














@Composable
private fun LanPairingForm(context: Context) {
    val prefs = remember { context.getSharedPreferences("pair", 0) }
    var address by remember { mutableStateOf(prefs.getString("server", "") ?: "") }
    var pin by remember { mutableStateOf(prefs.getString("pin", "") ?: "") }
    var code by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(if (prefs.contains("pin")) "PC eşleştirmesi kayıtlı" else "PC ile henüz eşleştirilmedi") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.heightIn(max = 330.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("PC ile eşleştir", fontWeight = FontWeight.Bold)
        Text("Eşleştirdiğinde çocuk profili ve yüklü uygulama listesi bu ebeveyn PC’siyle paylaşılır. Kullanım özeti ayrıca izinle açılır. Site kuralları etkinse engellenen alan adları bu PC’ye iletilir; içerikler okunmaz.", fontSize = 13.sp)
        Button(enabled = !busy, onClick = {
            val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).enableAutoZoom().build()
            GmsBarcodeScanning.getClient(context, options).startScan()
                .addOnSuccessListener { result ->
                    try {
                        val payload = JSONObject(result.rawValue ?: throw IllegalArgumentException("QR boş"))
                        val uri = URI(payload.getString("url"))
                        val host = uri.host ?: ""
                        val parts = host.split(".")
                        val octets = parts.map { it.toIntOrNull() ?: -1 }
                        val privateIp = octets.size == 4 && octets.all { it in 0..255 } &&
                            (octets[0] == 10 || (octets[0] == 172 && octets[1] in 16..31) || (octets[0] == 192 && octets[1] == 168))
                        val newPin = payload.getString("pin")
                        val newCode = payload.getString("code")
                        require(payload.getInt("v") == 1 && uri.scheme == "https" && uri.port == 8765 && uri.userInfo == null && uri.rawQuery == null && uri.rawFragment == null && uri.path.isNullOrEmpty() && privateIp && newPin.matches(Regex("[a-f0-9]{64}")) && newCode.matches(Regex("[A-F0-9]{8}"))) { "Geçersiz eşleştirme kodu" }
                        address = uri.toString(); pin = newPin; code = newCode; busy = true
                        scope.launch {
                            status = withContext(Dispatchers.IO) {
                                try { LanClient.pair(context, address, pin, code); "PC ile eşleştirildi." }
                                catch (e: Exception) { "Bağlanamadı: " + (e.message ?: "Ağ bağlantısını kontrol edin.") }
                            }
                            if (status == "PC ile eşleştirildi.") startTimerService(context)
                            busy = false
                        }
                    } catch (_: Exception) { status = "Geçersiz AtlasKid QR kodu." }
                }
                .addOnFailureListener { status = "QR tarayıcı açılamadı. Google Play hizmetlerini kontrol edin veya elle eşleştirin." }
        }) { Text("QR kodu okut") }
        OutlinedTextField(address, { address = it }, label = { Text("PC adresi") }, singleLine = true)
        OutlinedTextField(pin, { pin = it }, label = { Text("PC sertifika izi (SHA-256)") }, singleLine = true)
        OutlinedTextField(code, { code = it }, label = { Text("Tek kullanımlık kod") }, singleLine = true)
        Button(enabled = !busy, onClick = {
            busy = true
            scope.launch {
                status = withContext(Dispatchers.IO) {
                    try { LanClient.pair(context, address, pin, code); "PC ile eşleştirildi." }
                    catch (e: Exception) { "Bağlanamadı: " + (e.message ?: "Ağ bağlantısını kontrol edin.") }
                }
                if (status == "PC ile eşleştirildi.") startTimerService(context)
                busy = false
            }
        }) { Text(if (busy) "Bağlanıyor…" else "Eşleştir") }
        Text(status, fontSize = 13.sp)
    }
}
