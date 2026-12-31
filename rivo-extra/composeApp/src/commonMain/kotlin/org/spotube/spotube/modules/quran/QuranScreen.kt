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
import compose.icons.feathericons.X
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
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import kotlin.time.Duration

private val QuranCard = Color(0xFF181C1F)
private val QuranBorder = Color(0xFF282F34)
private val QuranTeal = Color(0xFF17A398)
private val QuranTealBright = Color(0xFF1ED7B5)
private val QuranAmber = Color(0xFFE5B53A)
private val QuranInk = Color(0xFF0E1012)
private val QuranMuted = Color(0xFF94A3B8)

private const val QURAN_ASSETS = "https://rivo-m.duckdns.org/public/assets/quran"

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
    val aliases: List<String> = emptyList(),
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
    QuranRadioItem("cairo", "إذاعة القرآن الكريم - القاهرة", "البث الرسمي المباشر 24/7", "https://stream.radiojar.com/8s5u5tpdtwzuv", "$QURAN_ASSETS/cairo.jpg"),
    QuranRadioItem("saudi", "إذاعة القرآن الكريم - السعودية", "مكة المكرمة والرياض • بث مباشر 24/7", "https://stream.radiojar.com/0tpy1h0kxtzuv", "$QURAN_ASSETS/saudi.jpg"),
    QuranRadioItem("minshawi", "إذاعة الشيخ محمد صديق المنشاوي", "المصحف المرتل • 24/7", "https://qurango.net/radio/mohammed_siddiq_alminshawi", "$QURAN_ASSETS/minshawi.jpg"),
    QuranRadioItem("husary", "إذاعة الشيخ محمود خليل الحصري", "المصحف المرتل • 24/7", "https://qurango.net/radio/mahmoud_khalil_alhussary", "$QURAN_ASSETS/hussary.jpg"),
    QuranRadioItem("abdulbasit", "إذاعة الشيخ عبد الباسط عبد الصمد", "تلاوات مجودة ومرتلة • 24/7", "https://qurango.net/radio/abdulbasit_abdulsamad", "$QURAN_ASSETS/abdulbasit.jpg"),
    QuranRadioItem("maher", "إذاعة الشيخ ماهر المعيقلي", "تلاوات خاشعة • 24/7", "https://qurango.net/radio/maher", "$QURAN_ASSETS/maher.jpg"),
    QuranRadioItem("alafasy", "إذاعة الشيخ مشاري العفاسي", "بث متواصل • 24/7", "https://qurango.net/radio/mishary_alafasy", "$QURAN_ASSETS/afasy.jpg"),
)

private val QURAN_RECITERS = listOf(
    QuranReciterOption("alafasy", "مشاري العفاسي", "https://server8.mp3quran.net/afs/", "$QURAN_ASSETS/afasy.jpg", listOf("alafasy", "mishary", "مشاري راشد")),
    QuranReciterOption("minshawi", "محمد صديق المنشاوي", "https://server10.mp3quran.net/minsh/", "$QURAN_ASSETS/minshawi.jpg", listOf("minshawi", "menshawy")),
    QuranReciterOption("husary", "محمود خليل الحصري", "https://server13.mp3quran.net/husr/", "$QURAN_ASSETS/hussary.jpg", listOf("hussary", "husary")),
    QuranReciterOption("abdulbasit", "عبد الباسط عبد الصمد", "https://server7.mp3quran.net/basit/", "$QURAN_ASSETS/abdulbasit.jpg", listOf("abdulbasit", "abdul basit")),
    QuranReciterOption("maher", "ماهر المعيقلي", "https://server12.mp3quran.net/maher/", "$QURAN_ASSETS/maher.jpg", listOf("maher", "muaiqly")),
    QuranReciterOption("yasser", "ياسر الدوسري", "https://server11.mp3quran.net/yasser/", "$QURAN_ASSETS/dosari.jpg", listOf("yasser", "dosari", "dossari")),
    QuranReciterOption("sudais", "عبد الرحمن السديس", "https://server11.mp3quran.net/sds/", "$QURAN_ASSETS/sudais.jpg", listOf("sudais")),
    QuranReciterOption("ajamy", "أحمد بن علي العجمي", "https://server10.mp3quran.net/ajm/", "$QURAN_ASSETS/ajmi.jpg", listOf("ajmi", "ajamy", "ahmed")),
    QuranReciterOption("hazza", "هزاع البلوشي", "https://server11.mp3quran.net/hazza/", "$QURAN_ASSETS/balushi.jpg", listOf("hazza", "balushi")),
    QuranReciterOption("ghamdi", "سعد الغامدي", "https://server7.mp3quran.net/s_gmd/", "$QURAN_ASSETS/ghamdi.jpg", listOf("ghamdi", "saad")),
    QuranReciterOption("shuraim", "سعود الشريم", "https://server7.mp3quran.net/shur/", "$QURAN_ASSETS/shuraim.jpg", listOf("shuraim", "saud")),
    QuranReciterOption("banna", "محمود علي البنا", "https://server8.mp3quran.net/bna/", "$QURAN_ASSETS/banna.jpg", listOf("banna", "el banna")),
    QuranReciterOption("tablawi", "محمد محمود الطبلاوي", "https://server12.mp3quran.net/tblwi/", "$QURAN_ASSETS/tablawi.jpg", listOf("tablawi")),
    QuranReciterOption("mustafa", "مصطفى إسماعيل", "https://server8.mp3quran.net/mustafa/", "$QURAN_ASSETS/ismail.jpg", listOf("mustafa", "ismail")),
    QuranReciterOption("fares", "فارس عباد", "https://server8.mp3quran.net/frs_a/", "$QURAN_ASSETS/abbad.jpg", listOf("fares", "abbad")),
    QuranReciterOption("muhaisni", "محمد المحيسني", "https://server11.mp3quran.net/mhsny/", "$QURAN_ASSETS/tarateel.jpg", listOf("muhaisni")),
)

private val ARABIC_DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

private fun normalizeArabic(input: String): String =
    input.trim()
        .lowercase()
        .replace(ARABIC_DIACRITICS, "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace(Regex("\\s+"), " ")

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
    val normQuery = remember(query) { normalizeArabic(query) }

    val filteredStations = remember(normQuery) {
        if (normQuery.isEmpty()) LIVE_STATIONS
        else LIVE_STATIONS.filter { st ->
            normalizeArabic(st.title).contains(normQuery) ||
                normalizeArabic(st.subtitle).contains(normQuery)
        }
    }

    val filteredReciters = remember(normQuery) {
        if (normQuery.isEmpty()) QURAN_RECITERS
        else QURAN_RECITERS.filter { reciter ->
            normalizeArabic(reciter.displayName).contains(normQuery) ||
                reciter.aliases.any { normalizeArabic(it).contains(normQuery) }
        }
    }

    val filteredSurahs = remember(surahList, normQuery) {
        if (normQuery.isEmpty()) surahList
        else surahList.filter { s ->
            val stripped = normalizeArabic(s.name)
            val withoutAl = stripped.removePrefix("سوره ").removePrefix("ال")
            stripped.contains(normQuery) ||
                withoutAl.contains(normQuery.removePrefix("ال")) ||
                s.id.toString() == normQuery
        }
    }

    val searchPlaceholder = when {
        showRadio -> "Search live stations..."
        activeReciter != null -> "Search surah or number (1-114)..."
        else -> "Search reciter or surah (e.g. الكهف)..."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .appBackground()
    ) {
        // Hide the main Rivo search bar inside Quran so there's only one clean Quran search!
        RivoTopBar(
            navigationCommands = navigationCommands,
            showSearchBar = false,
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = bottomInset + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0E4A3E))
                        .border(1.2.dp, QuranTeal.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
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
                    Text("The Holy Quran", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
                    // Gold Radio Pill Toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showRadio) QuranTealBright else QuranAmber)
                            .border(1.5.dp, QuranInk, RoundedCornerShape(10.dp))
                            .clickable {
                                showRadio = !showRadio
                                query = ""
                            },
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
                    // Working Dedicated Quran Search Bar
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
                                Text(searchPlaceholder, color = Color(0xFF64748B), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        if (query.isNotEmpty()) {
                            AppIcon(
                                FeatherIcons.X,
                                contentDescription = "Clear",
                                tint = Color(0xFF475569),
                                modifier = Modifier.size(14.dp).clickable { query = "" },
                            )
                        }
                    }
                }
            }

            if (showRadio) {
                if (filteredStations.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                            Text("No radio stations match \"$query\"", color = QuranMuted, fontSize = 12.5.sp)
                        }
                    }
                } else {
                    items(filteredStations, key = { it.id }) { st ->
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
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF15342E)),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(FeatherIcons.Radio, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(20.dp))
                                AsyncImage(
                                    model = st.coverUrl,
                                    contentDescription = st.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(st.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(st.subtitle, color = QuranTealBright, fontSize = 10.5.sp)
                            }
                            Box(
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(QuranTealBright),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(FeatherIcons.Play, contentDescription = "Play", tint = QuranInk, modifier = Modifier.size(14.dp))
                            }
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
                                        .clickable {
                                            selectedReciter = null
                                        }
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
                                        .clickable {
                                            selectedReciter = reciter
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(reciter.displayName, color = if (selected) QuranInk else Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (activeReciter == null) {
                    val hasSurahResults = normQuery.isNotEmpty() && filteredSurahs.isNotEmpty()
                    if (hasSurahResults) {
                        val surahMatches = filteredSurahs.take(3).flatMap { s ->
                            QURAN_RECITERS.map { reciter -> s to reciter }
                        }
                        item {
                            Text(
                                text = "SURAH RESULTS (${surahMatches.size})",
                                color = QuranTealBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp,
                            )
                        }
                        items(surahMatches, key = { (s, r) -> "all_surah_${s.id}_${r.id}" }) { (s, reciter) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(QuranCard)
                                    .border(1.dp, QuranTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        scope.launch {
                                            val startIdx = surahList.indexOfFirst { it.id == s.id }.coerceAtLeast(0)
                                            val queue = (if (surahList.isNotEmpty()) surahList else listOf(s)).map { qItem ->
                                                MediaItem(
                                                    title = qItem.name,
                                                    artist = reciter.displayName,
                                                    album = "Holy Quran",
                                                    duration = Duration.ZERO,
                                                    coverURL = reciter.photoUrl,
                                                    url = "${reciter.serverBase}${qItem.id.toString().padStart(3, '0')}.mp3",
                                                )
                                            }
                                            audioPlayer.load(
                                                playlist = queue,
                                                autoPlay = true,
                                                startPosition = startIdx,
                                            )
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF15342E))
                                        .border(1.2.dp, QuranTeal, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(16.dp))
                                    if (reciter.photoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = reciter.photoUrl,
                                            contentDescription = reciter.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${reciter.displayName} • #${s.id}", color = QuranMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

                    if (filteredReciters.isEmpty() && !hasSurahResults) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text("No results match \"$query\"", color = QuranMuted, fontSize = 12.5.sp)
                            }
                        }
                    } else if (filteredReciters.isNotEmpty()) {
                        // 2-Column Reciters Grid with Authentic Portraits!
                        if (hasSurahResults) {
                            item {
                                Text(
                                    text = "MATCHING RECITERS (${filteredReciters.size})",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.7.sp,
                                )
                            }
                        }
                        items(filteredReciters.chunked(2)) { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { reciter ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(QuranCard)
                                            .border(1.dp, QuranBorder, RoundedCornerShape(14.dp))
                                            .clickable {
                                                selectedReciter = reciter
                                                query = ""
                                            }
                                            .padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF15342E))
                                                .border(1.5.dp, QuranTeal, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(22.dp))
                                            if (reciter.photoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = reciter.photoUrl,
                                                    contentDescription = reciter.displayName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                )
                                            }
                                        }
                                        Text(reciter.displayName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(QuranCard)
                                .border(1.dp, QuranTeal.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(46.dp).clip(CircleShape).background(Color(0xFF15342E)).border(1.2.dp, QuranTeal, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(18.dp))
                                if (activeReciter.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = activeReciter.photoUrl,
                                        contentDescription = activeReciter.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeReciter.displayName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                Text("${filteredSurahs.size} items available", color = QuranTealBright, fontSize = 10.5.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(QuranTealBright)
                                    .clickable {
                                        selectedReciter = null
                                        query = ""
                                    }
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
                    } else if (filteredSurahs.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                Text("No recitations match \"$query\"", color = QuranMuted, fontSize = 12.5.sp)
                            }
                        }
                    } else {
                        items(filteredSurahs, key = { it.id }) { item ->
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
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF15342E))
                                        .border(1.2.dp, QuranTeal, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = QuranTealBright, modifier = Modifier.size(16.dp))
                                    if (activeReciter.photoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = activeReciter.photoUrl,
                                            contentDescription = activeReciter.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${activeReciter.displayName} • #${item.id}", color = QuranMuted, fontSize = 10.5.sp)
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
