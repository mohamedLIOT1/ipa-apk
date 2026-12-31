package org.spotube.spotube.modules.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.composeunstyled.Text
import compose.icons.FeatherIcons
import compose.icons.feathericons.BookOpen
import compose.icons.feathericons.ChevronLeft
import compose.icons.feathericons.ChevronRight
import compose.icons.feathericons.Moon
import compose.icons.feathericons.RefreshCw
import compose.icons.feathericons.Sun
import org.spotube.millennium.composables.MillenniumBarsLoader
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.quran.SurahMetadata
import org.spotube.spotube.modules.quran.getMushafPageUrl

private val MushafGold = Color(0xFFD4AF37)
private val MushafCard = Color(0xFF14181B)
private val MushafBorder = Color(0xFF283036)
private val MushafMuted = Color(0xFF94A3B8)

private val DarkMushafMatrix = ColorMatrix(
    floatArrayOf(
        -0.92f, 0f, 0f, 0f, 240f,
        0f, -0.92f, 0f, 0f, 236f,
        0f, 0f, -0.88f, 0f, 224f,
        0f, 0f, 0f, 1f, 0f,
    )
)

@Composable
internal fun QuranMushafViewer(
    surah: SurahMetadata,
    modifier: Modifier = Modifier,
) {
    var currentPage by remember(surah.id) { mutableIntStateOf(surah.startPage) }
    var darkMode by remember { mutableStateOf(true) }
    var isLoading by remember(currentPage) { mutableStateOf(true) }
    var hasError by remember(currentPage) { mutableStateOf(false) }
    var retryKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(surah.id, surah.startPage) {
        currentPage = surah.startPage
    }

    val isFirst = currentPage <= surah.startPage
    val isLast = currentPage >= surah.endPage
    val pageUrl = remember(currentPage, retryKey) { getMushafPageUrl(currentPage) }

    val goPrev = {
        if (!isFirst) {
            isLoading = true
            hasError = false
            currentPage -= 1
        }
    }
    val goNext = {
        if (!isLast) {
            isLoading = true
            hasError = false
            currentPage += 1
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MushafCard)
                .border(1.dp, MushafBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppIcon(FeatherIcons.BookOpen, contentDescription = null, tint = MushafGold, modifier = Modifier.size(15.dp))
                Text("سورة ${surah.name}", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Black)
                Text("• ${surah.verses} آية", color = MushafMuted, fontSize = 11.sp)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1F262B))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text("$currentPage / ${surah.endPage}", color = MushafGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1F262B))
                        .clickable { darkMode = !darkMode },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        imageVector = if (darkMode) FeatherIcons.Moon else FeatherIcons.Sun,
                        contentDescription = "Toggle Mushaf theme",
                        tint = if (darkMode) MushafGold else Color(0xFFF59E0B),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (darkMode) Color(0xFF0E1114) else Color(0xFFFBF7EE))
                .border(1.dp, MushafBorder, RoundedCornerShape(16.dp))
                .pointerInput(currentPage, surah.startPage, surah.endPage) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                        onDragEnd = {
                            if (totalDrag < -70f) goNext()
                            else if (totalDrag > 70f) goPrev()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = "$pageUrl?r=$retryKey",
                contentDescription = "Mushaf page $currentPage",
                contentScale = ContentScale.Fit,
                colorFilter = if (darkMode) ColorFilter.colorMatrix(DarkMushafMatrix) else null,
                onState = { state ->
                    when (state) {
                        is AsyncImagePainter.State.Loading -> {
                            isLoading = true
                            hasError = false
                        }
                        is AsyncImagePainter.State.Success -> {
                            isLoading = false
                            hasError = false
                        }
                        is AsyncImagePainter.State.Error -> {
                            isLoading = false
                            hasError = true
                        }
                        else -> Unit
                    }
                },
                modifier = Modifier.fillMaxSize().padding(6.dp),
            )

            if (isLoading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MillenniumBarsLoader(size = 36.dp)
                    Text("جاري تحميل صفحة $currentPage...", color = MushafMuted, fontSize = 12.sp)
                }
            }

            if (hasError) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("تعذر تحميل صفحة المصحف", color = Color(0xFFFCA5A5), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MushafGold)
                            .clickable {
                                isLoading = true
                                hasError = false
                                retryKey++
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppIcon(FeatherIcons.RefreshCw, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                        Text("إعادة المحاولة", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MushafCard)
                .border(1.dp, MushafBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isLast, onClick = goNext)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AppIcon(
                    FeatherIcons.ChevronLeft,
                    contentDescription = "Next page",
                    tint = if (isLast) Color(0xFF4B5563) else MushafGold,
                    modifier = Modifier.size(16.dp),
                )
                Text("التالي", color = if (isLast) Color(0xFF4B5563) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Text(
                text = "${currentPage - surah.startPage + 1} / ${surah.endPage - surah.startPage + 1}",
                color = MushafMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isFirst, onClick = goPrev)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("السابق", color = if (isFirst) Color(0xFF4B5563) else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                AppIcon(
                    FeatherIcons.ChevronRight,
                    contentDescription = "Previous page",
                    tint = if (isFirst) Color(0xFF4B5563) else MushafGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
