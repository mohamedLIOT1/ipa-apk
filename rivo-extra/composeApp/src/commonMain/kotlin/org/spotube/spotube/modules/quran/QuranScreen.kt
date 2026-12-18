package org.spotube.spotube.modules.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.BookOpen
import compose.icons.feathericons.Play
import compose.icons.feathericons.Radio
import compose.icons.feathericons.Search
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.MediaItem
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.ui.component.RivoTopBar
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import kotlin.time.Duration

private val QuranBg = Color(0xFF0A1110)
private val QuranCard = Color(0xFF111917)
private val QuranBorder = Color(0xFF21312D)
private val QuranTeal = Color(0xFF17A398)
private val QuranTealBright = Color(0xFF1ED7B5)
private val QuranAmber = Color(0xFFE5B53A)
private val QuranInk = Color(0xFF0B1110)
private val QuranMuted = Color(0xFF8AA09B)

private data class QuranRadioItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val coverUrl: String,
)

private data class QuranReciterOption(
    val id: String,
    val displayName: String,
    val serverBase: String,
    val photoUrl: String = "",
)

@Serializable
private data class SuwarApiResponse(
    val suwar: List<SuwarApiItem> = emptyList(),
)

@Serializable
private data class SuwarApiItem(
    val id: Int = 0,
    val name: String = "",
    @SerialName("start_page") val startPage: Int = 0,
)

private val LIVE_STATIONS = listOf(
    QuranRadioItem("cairo", "إذاعة القرآن الكريم - القاهرة", "البث الرسمي المباشر 24/7", "https://stream.radiojar.com/8s5u5tpdtwzuv", ""),
    QuranRadioItem("saudi", "إذاعة القرآن الكريم - السعودية", "مكة المكرمة والرياض • بث مباشر 24/7", "https://stream.radiojar.com/0tpy1h0kxtzuv", ""),
    QuranRadioItem("minshawi", "إذاعة الشيخ محمد صديق المنشاوي", "المصحف المرتل • 24/7", "https://qurango.net/radio/mohammed_siddiq_alminshawi", ""),
    QuranRadioItem("husary", "إذاعة الشيخ محمود خليل الحصري", "المصحف المرتل • 24/7", "https://qurango.net/radio/mahmoud_khalil_alhussary", ""),
    QuranRadioItem("abdulbasit", "إذاعة الشيخ عبد الباسط عبد الصمد", "تلاوات مجودة ومرتلة • 24/7", "https://qurango.net/radio/abdulbasit_abdulsamad", ""),
    QuranRadioItem("maher", "إذاعة الشيخ ماهر المعيقلي", "تلاوات خاشعة • 24/7", "https://qurango.net/radio/maher", ""),
    QuranRadioItem("alafasy", "إذاعة الشيخ مشاري العفاسي", "بث متواصل • 24/7", "https://qurango.net/radio/mishary_alafasy", ""),
)

private val QURAN_RECITERS = listOf(
    QuranReciterOption("alafasy", "مشاري العفاسي", "https://server8.mp3quran.net/afs/"),
    QuranReciterOption("minshawi", "محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/"),
    QuranReciterOption("husary", "محمود خليل الحصري", "https://server13.mp3quran.net/husr/"),
    QuranReciterOption("abdulbasit", "عبد الباسط عبد الصمد", "https://server7.mp3quran.net/basit/"),
    QuranReciterOption("maher", "ماهر المعيقلي", "https://server12.mp3quran.net/maher/"),
    QuranReciterOption("yasser", "ياسر الدوسري", "https://server11.mp3quran.net/yasser/"),
    QuranReciterOption("sudais", "عبد الرحمن السديس", "https://server11.mp3quran.net/sds/"),
    QuranReciterOption("ajamy", "أحمد بن علي العجمي", "https://server10.mp3quran.net/ajm/"),
    QuranReciterOption("hazza", "هزاع البلوشي", "https://server11.mp3quran.net/hazza/"),
    QuranReciterOption("ghamdi", "سعد الغامدي", "https://server7.mp3quran.net/s_gmd/"),
    QuranReciterOption("shuraim", "سعود الشريم", "https://server7.mp3quran.net/shur/"),
    QuranReciterOption("muhaisni", "محمد المحيسني", "https://server11.mp3quran.net/mhsny/"),
    QuranReciterOption("fares", "فارس عباد", "https://server8.mp3quran.net/frs_a/"),
)

@Composable
fun QuranScreen(
    navigationCommands: NavigationCommands = koinInject(),
    audioPlayer: AudioPlayerInterface = koinInject(),
    httpClientFactory: HttpClientFactory = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val bottomInset = LocalAppShellBottomInset.current
    val json = remember { Json { ignoreUnknownKeys = true; isLenient = true } }
    var showRadio by remember { mutableStateOf(false) }
    var selectedReciter by remember { mutableStateOf<QuranReciterOption?>(null) }
    var query by remember { mutableStateOf("") }
    var surahList by remember { mutableStateOf<List<SuwarApiItem>>(emptyList()) }
    var loadingList by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        loadingList = true
        runCatching {
            val res = httpClientFactory.json.get("https://www.mp3quran.net/api/v3/suwar?language=ar")
            val parsed = json.decodeFromString<SuwarApiResponse>(res.body())
            if (parsed.suwar.isNotEmpty()) surahList = parsed.suwar
        }
        loadingList = false
    }

    val activeReciter = selectedReciter
    val filteredSurahs = remember(surahList, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) surahList
        else surahList.filter { it.name.lowercase().contains(q) || it.id.toString() == q }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QuranBg)
    ) {
        RivoTopBar(navigationCommands = navigationCommands)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomInset + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Card (matching orig_quran.jpg)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0E4A3E))
                        .border(1.2.dp, QuranTeal.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranInk, modifier = Modifier.size(11.dp))
                            Text("HOLY QURAN AUDIO", color = QuranInk, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                        Text("RECITATIONS", color = QuranTealBright, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                    }
                    Text("The Holy Quran", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    // Gold Radio Pill Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showRadio) QuranTealBright else QuranAmber)
                            .border(1.5.dp, QuranInk, RoundedCornerShape(10.dp))
                            .clickable { showRadio = !showRadio },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(FeatherIcons.Radio, contentDescription = null, tint = QuranInk, modifier = Modifier.size(15.dp))
                        Text(
                            text = if (showRadio) "  ← Back to Reciters & Recitations" else "  Holy Quran Radio (Live 24/7)",
                            color = QuranInk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                    // Search bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppIcon(FeatherIcons.Search, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(14.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("Search recitation or number (1-114)...", color = Color(0xFF64748B), fontSize = 12.sp)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = QuranInk, fontSize = 12.sp),
                                cursorBrush = SolidColor(QuranTeal),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (showRadio) {
                items(LIVE_STATIONS, key = { it.id }) { st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(QuranCard)
                            .border(1.dp, QuranBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                scope.launch {
                                    audioPlayer.load(
                                        playlist = listOf(MediaItem(st.title, st.subtitle, "Quran Radio", Duration.ZERO, st.coverUrl, st.streamUrl)),
                                        autoPlay = true,
                                        startPosition = 0,
                                    )
                                }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(st.title, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(st.subtitle, color = QuranTeal, fontSize = 11.sp)
                        }
                        Box(
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(QuranTealBright),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(FeatherIcons.Play, contentDescription = "Play", tint = QuranInk, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            } else {
                // Reciters Horizontal Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("RECITERS (${QURAN_RECITERS.size})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.7.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (activeReciter == null) QuranTealBright else QuranCard)
                                        .border(1.dp, if (activeReciter == null) QuranTealBright else QuranBorder, RoundedCornerShape(8.dp))
                                        .clickable { selectedReciter = null }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text("All (${QURAN_RECITERS.size})", color = if (activeReciter == null) QuranInk else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            items(QURAN_RECITERS, key = { it.id }) { reciter ->
                                val selected = activeReciter?.id == reciter.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) QuranTealBright else QuranCard)
                                        .border(1.dp, if (selected) QuranTealBright else QuranBorder, RoundedCornerShape(8.dp))
                                        .clickable { selectedReciter = reciter }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(reciter.displayName, color = if (selected) QuranInk else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (activeReciter == null) {
                    // 2-Column Reciters Grid (matching orig_quran.jpg!)
                    items(QURAN_RECITERS.chunked(2)) { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { reciter ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(QuranCard)
                                        .border(1.dp, QuranBorder, RoundedCornerShape(14.dp))
                                        .clickable { selectedReciter = reciter }
                                        .padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF15342E)).border(1.2.dp, QuranTeal, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(20.dp))
                                    }
                                    Text(reciter.displayName, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(QuranTeal.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text("${surahList.size.takeIf { it > 0 } ?: 114} Tracks", color = QuranTealBright, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0E2B25))
                                .border(1.dp, QuranTeal.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeReciter.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                Text("${filteredSurahs.size} items available", color = QuranTealBright, fontSize = 10.5.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(QuranTealBright)
                                    .clickable { selectedReciter = null }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text("← All", color = QuranInk, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    if (loadingList && filteredSurahs.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text("Loading recitations...", color = QuranMuted, fontSize = 12.5.sp)
                            }
                        }
                    } else {
                        items(filteredSurahs, key = { it.id }) { item ->
                            val trackUrl = "${activeReciter.serverBase}${item.id.toString().padStart(3, '0')}.mp3"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QuranCard)
                                    .border(1.dp, QuranBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        scope.launch {
                                            val startIdx = filteredSurahs.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
                                            val queue = filteredSurahs.map { s ->
                                                MediaItem(
                                                    title = s.name,
                                                    artist = activeReciter.displayName,
                                                    album = "Holy Quran",
                                                    duration = Duration.ZERO,
                                                    coverURL = activeReciter.photoUrl,
                                                    url = "${activeReciter.serverBase}${s.id.toString().padStart(3, '0')}.mp3",
                                                )
                                            }
                                            audioPlayer.load(playlist = queue, autoPlay = true, startPosition = startIdx)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF162824)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(item.id.toString(), color = QuranTealBright, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(activeReciter.displayName, color = QuranMuted, fontSize = 10.5.sp)
                                }
                                Box(
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(QuranTealBright),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon(FeatherIcons.Play, contentDescription = "Play", tint = QuranInk, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
