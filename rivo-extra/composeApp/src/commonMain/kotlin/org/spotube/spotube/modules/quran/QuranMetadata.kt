package org.spotube.spotube.modules.quran

data class SurahMetadata(
    val id: Int,
    val name: String,
    val englishName: String,
    val startPage: Int,
    val endPage: Int,
    val verses: Int,
)

private val ARABIC_DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

fun normalizeQuranArabic(input: String): String =
    input.trim()
        .lowercase()
        .replace(ARABIC_DIACRITICS, "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace(Regex("[-_.]"), " ")
        .replace(Regex("\\s+"), " ")

fun getMushafPageUrl(pageNum: Int): String {
    val safe = pageNum.coerceIn(1, 604)
    val pageStr = safe.toString().padStart(3, '0')
    return "https://android.quran.com/data/width_1260/page$pageStr.png"
}

val ALL_SURAHS: List<SurahMetadata> = listOf(
    SurahMetadata(1, "الفاتحة", "Al-Fatihah", 1, 1, 7),
    SurahMetadata(2, "البقرة", "Al-Baqarah", 2, 49, 286),
    SurahMetadata(3, "آل عمران", "Ali 'Imran", 50, 76, 200),
    SurahMetadata(4, "النساء", "An-Nisa", 77, 106, 176),
    SurahMetadata(5, "المائدة", "Al-Ma'idah", 106, 127, 120),
    SurahMetadata(6, "الأنعام", "Al-An'am", 128, 150, 165),
    SurahMetadata(7, "الأعراف", "Al-A'raf", 151, 176, 206),
    SurahMetadata(8, "الأنفال", "Al-Anfal", 177, 186, 75),
    SurahMetadata(9, "التوبة", "At-Tawbah", 187, 207, 129),
    SurahMetadata(10, "يونس", "Yunus", 208, 221, 109),
    SurahMetadata(11, "هود", "Hud", 221, 235, 123),
    SurahMetadata(12, "يوسف", "Yusuf", 235, 248, 111),
    SurahMetadata(13, "الرعد", "Ar-Ra'd", 249, 255, 43),
    SurahMetadata(14, "إبراهيم", "Ibrahim", 255, 261, 52),
    SurahMetadata(15, "الحجر", "Al-Hijr", 262, 267, 99),
    SurahMetadata(16, "النحل", "An-Nahl", 267, 281, 128),
    SurahMetadata(17, "الإسراء", "Al-Isra", 282, 293, 111),
    SurahMetadata(18, "الكهف", "Al-Kahf", 293, 304, 110),
    SurahMetadata(19, "مريم", "Maryam", 305, 312, 98),
    SurahMetadata(20, "طه", "Taha", 312, 321, 135),
    SurahMetadata(21, "الأنبياء", "Al-Anbiya", 322, 331, 112),
    SurahMetadata(22, "الحج", "Al-Hajj", 332, 341, 78),
    SurahMetadata(23, "المؤمنون", "Al-Mu'minun", 342, 349, 118),
    SurahMetadata(24, "النور", "An-Nur", 350, 359, 64),
    SurahMetadata(25, "الفرقان", "Al-Furqan", 359, 366, 77),
    SurahMetadata(26, "الشعراء", "Ash-Shu'ara", 367, 376, 227),
    SurahMetadata(27, "النمل", "An-Naml", 377, 385, 93),
    SurahMetadata(28, "القصص", "Al-Qasas", 385, 396, 88),
    SurahMetadata(29, "العنكبوت", "Al-'Ankabut", 396, 404, 69),
    SurahMetadata(30, "الروم", "Ar-Rum", 404, 410, 60),
    SurahMetadata(31, "لقمان", "Luqman", 411, 414, 34),
    SurahMetadata(32, "السجدة", "As-Sajdah", 415, 417, 30),
    SurahMetadata(33, "الأحزاب", "Al-Ahzab", 418, 427, 73),
    SurahMetadata(34, "سبأ", "Saba", 428, 434, 54),
    SurahMetadata(35, "فاطر", "Fatir", 434, 440, 45),
    SurahMetadata(36, "يس", "Ya-Sin", 440, 445, 83),
    SurahMetadata(37, "الصافات", "As-Saffat", 446, 452, 182),
    SurahMetadata(38, "ص", "Sad", 453, 458, 88),
    SurahMetadata(39, "الزمر", "Az-Zumar", 458, 467, 75),
    SurahMetadata(40, "غافر", "Ghafir", 467, 476, 85),
    SurahMetadata(41, "فصلت", "Fussilat", 477, 482, 54),
    SurahMetadata(42, "الشورى", "Ash-Shura", 483, 489, 53),
    SurahMetadata(43, "الزخرف", "Az-Zukhruf", 489, 495, 89),
    SurahMetadata(44, "الدخان", "Ad-Dukhan", 496, 498, 59),
    SurahMetadata(45, "الجاثية", "Al-Jathiyah", 499, 502, 37),
    SurahMetadata(46, "الأحقاف", "Al-Ahqaf", 502, 506, 35),
    SurahMetadata(47, "محمد", "Muhammad", 507, 510, 38),
    SurahMetadata(48, "الفتح", "Al-Fath", 511, 515, 29),
    SurahMetadata(49, "الحجرات", "Al-Hujurat", 515, 517, 18),
    SurahMetadata(50, "ق", "Qaf", 518, 520, 45),
    SurahMetadata(51, "الذاريات", "Adh-Dhariyat", 520, 523, 60),
    SurahMetadata(52, "الطور", "At-Tur", 523, 525, 49),
    SurahMetadata(53, "النجم", "An-Najm", 526, 528, 62),
    SurahMetadata(54, "القمر", "Al-Qamar", 528, 531, 55),
    SurahMetadata(55, "الرحمن", "Ar-Rahman", 531, 534, 78),
    SurahMetadata(56, "الواقعة", "Al-Waqi'ah", 534, 537, 96),
    SurahMetadata(57, "الحديد", "Al-Hadid", 537, 541, 29),
    SurahMetadata(58, "المجادلة", "Al-Mujadila", 542, 545, 22),
    SurahMetadata(59, "الحشر", "Al-Hashr", 545, 548, 24),
    SurahMetadata(60, "الممتحنة", "Al-Mumtahanah", 549, 551, 13),
    SurahMetadata(61, "الصف", "As-Saff", 551, 552, 14),
    SurahMetadata(62, "الجمعة", "Al-Jumu'ah", 553, 554, 11),
    SurahMetadata(63, "المنافقون", "Al-Munafiqun", 554, 555, 11),
    SurahMetadata(64, "التغابن", "At-Taghabun", 556, 557, 18),
    SurahMetadata(65, "الطلاق", "At-Talaq", 558, 559, 12),
    SurahMetadata(66, "التحريم", "At-Tahrim", 560, 561, 12),
    SurahMetadata(67, "الملك", "Al-Mulk", 562, 564, 30),
    SurahMetadata(68, "القلم", "Al-Qalam", 564, 566, 52),
    SurahMetadata(69, "الحاقة", "Al-Haqqah", 566, 568, 52),
    SurahMetadata(70, "المعارج", "Al-Ma'arij", 568, 570, 44),
    SurahMetadata(71, "نوح", "Nuh", 570, 571, 28),
    SurahMetadata(72, "الجن", "Al-Jinn", 572, 573, 28),
    SurahMetadata(73, "المزمل", "Al-Muzzammil", 574, 575, 20),
    SurahMetadata(74, "المدثر", "Al-Muddaththir", 575, 577, 56),
    SurahMetadata(75, "القيامة", "Al-Qiyamah", 577, 578, 40),
    SurahMetadata(76, "الإنسان", "Al-Insan", 578, 580, 31),
    SurahMetadata(77, "المرسلات", "Al-Mursalat", 580, 581, 50),
    SurahMetadata(78, "النبأ", "An-Naba", 582, 583, 40),
    SurahMetadata(79, "النازعات", "An-Nazi'at", 583, 584, 46),
    SurahMetadata(80, "عبس", "'Abasa", 585, 585, 42),
    SurahMetadata(81, "التكوير", "At-Takwir", 586, 586, 29),
    SurahMetadata(82, "الانفطار", "Al-Infitar", 587, 587, 19),
    SurahMetadata(83, "المطففين", "Al-Mutaffifin", 587, 589, 36),
    SurahMetadata(84, "الانشقاق", "Al-Inshiqaq", 589, 590, 25),
    SurahMetadata(85, "البروج", "Al-Buruj", 590, 591, 22),
    SurahMetadata(86, "الطارق", "At-Tariq", 591, 591, 17),
    SurahMetadata(87, "الأعلى", "Al-A'la", 591, 592, 19),
    SurahMetadata(88, "الغاشية", "Al-Ghashiyah", 592, 593, 26),
    SurahMetadata(89, "الفجر", "Al-Fajr", 593, 594, 30),
    SurahMetadata(90, "البلد", "Al-Balad", 594, 595, 20),
    SurahMetadata(91, "الشمس", "Ash-Shams", 595, 595, 15),
    SurahMetadata(92, "الليل", "Al-Layl", 595, 596, 21),
    SurahMetadata(93, "الضحى", "Ad-Duha", 596, 596, 11),
    SurahMetadata(94, "الشرح", "Ash-Sharh", 596, 596, 8),
    SurahMetadata(95, "التين", "At-Tin", 597, 597, 8),
    SurahMetadata(96, "العلق", "Al-'Alaq", 597, 597, 19),
    SurahMetadata(97, "القدر", "Al-Qadr", 598, 598, 5),
    SurahMetadata(98, "البينة", "Al-Bayyinah", 598, 599, 8),
    SurahMetadata(99, "الزلزلة", "Az-Zalzalah", 599, 599, 8),
    SurahMetadata(100, "العاديات", "Al-'Adiyat", 599, 600, 11),
    SurahMetadata(101, "القارعة", "Al-Qari'ah", 600, 600, 11),
    SurahMetadata(102, "التكاثر", "At-Takathur", 600, 600, 8),
    SurahMetadata(103, "العصر", "Al-'Asr", 601, 601, 3),
    SurahMetadata(104, "الهمزة", "Al-Humazah", 601, 601, 9),
    SurahMetadata(105, "الفيل", "Al-Fil", 601, 601, 5),
    SurahMetadata(106, "قريش", "Quraysh", 602, 602, 4),
    SurahMetadata(107, "الماعون", "Al-Ma'un", 602, 602, 7),
    SurahMetadata(108, "الكوثر", "Al-Kawthar", 602, 602, 3),
    SurahMetadata(109, "الكافرون", "Al-Kafirun", 603, 603, 6),
    SurahMetadata(110, "النصر", "An-Nasr", 603, 603, 3),
    SurahMetadata(111, "المسد", "Al-Masad", 603, 603, 5),
    SurahMetadata(112, "الإخلاص", "Al-Ikhlas", 604, 604, 4),
    SurahMetadata(113, "الفلق", "Al-Falaq", 604, 604, 5),
    SurahMetadata(114, "الناس", "An-Nas", 604, 604, 6),
)

private val KNOWN_RECITER_HINTS = listOf(
    "العفاسي", "المنشاوي", "الحصري", "عبد الباسط", "عبدالباسط", "المعيقلي",
    "الدوسري", "السديس", "العجمي", "البلوشي", "الغامدي", "الشريم", "البنا",
    "الطبلاوي", "مصطفى اسماعيل", "فارس عباد", "المحيسني", "اسلام صبحي",
    "رعد الكردي", "وديع اليمني", "alafasy", "minshawi", "husary", "hussary",
    "abdulbasit", "muaiqly", "dosari", "sudais", "ajamy", "ajmi", "ghamdi",
    "shuraim", "balushi", "tablawi", "abbad",
)

fun detectQuranSurah(title: String, artist: String = "", album: String = ""): SurahMetadata? {
    val cleanTitle = title.trim()
    if (cleanTitle.isEmpty()) return null

    val normTitle = normalizeQuranArabic(cleanTitle)
    val normArtist = normalizeQuranArabic(artist)
    val normAlbum = normalizeQuranArabic(album)

    val isExplicitQuranTrack = normAlbum.contains("holy quran") ||
        normAlbum.contains("قران") ||
        normTitle.contains("سوره ") ||
        normTitle.contains("surah ") ||
        normTitle.contains("surat ") ||
        normTitle.startsWith("القران") ||
        KNOWN_RECITER_HINTS.any { normArtist.contains(normalizeQuranArabic(it)) }

    Regex("(?:surah|surat|سوره|سورة)\\s*#?\\s*0*([1-9][0-9]?|10[0-9]|11[0-4])\\b", RegexOption.IGNORE_CASE)
        .find(cleanTitle)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { num ->
            ALL_SURAHS.firstOrNull { it.id == num }?.let { return it }
        }

    var cleaned = normTitle
        .replace(Regex("عبد\\s*الرحمن|عبدالرحمن"), " ")
        .replace(Regex("abdul(?:\\s*|-)?(?:rhman|rahman)"), " ")
    if (normArtist.length > 2) cleaned = cleaned.replace(normArtist, " ")

    val withoutPrefix = cleaned
        .replace(Regex("^(?:سوره|سورة|surah|surat)\\s+"), "")
        .trim()

    ALL_SURAHS.sortedByDescending { it.name.length }.forEach { surah ->
        val normName = normalizeQuranArabic(surah.name)
        val normEn = normalizeQuranArabic(surah.englishName)
        val bareName = normName.removePrefix("ال")
        if (withoutPrefix == normName || withoutPrefix == bareName || withoutPrefix == normEn) {
            return surah
        }
        if (isExplicitQuranTrack) {
            if (surah.id == 55) {
                if (Regex("(?:^|\\s)الرحمن(?:\\s|$)").containsMatchIn(cleaned)) return surah
                return@forEach
            }
            if (surah.id == 47) {
                if (Regex("(?:^|\\s)محمد(?:\\s|$)").containsMatchIn(cleaned)) return surah
                return@forEach
            }
            if (normName.length >= 2 && Regex("(?:^|\\s)${Regex.escape(normName)}(?:\\s|$)").containsMatchIn(cleaned)) {
                return surah
            }
            if (normEn.length >= 3 && Regex("(?:^|\\s)${Regex.escape(normEn)}(?:\\s|$)").containsMatchIn(cleaned)) {
                return surah
            }
        }
    }

    return if (isExplicitQuranTrack) ALL_SURAHS.first() else null
}
