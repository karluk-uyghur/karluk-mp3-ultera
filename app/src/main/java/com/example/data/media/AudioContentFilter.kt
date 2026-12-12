package com.example.data.media

import java.text.Normalizer
import java.util.Locale

enum class HalalFilterCategory {
    ALLOWED_NASHEED,
    ALLOWED_QURAN,
    ALLOWED_DAWAH,
    ALLOWED_GENERAL,
    BLOCKED_DJ_REMIX,
    BLOCKED_BEATBOX,
    BLOCKED_INSTRUMENTAL,
    BLOCKED_MUSIC_SONG
}

data class HalalFilterDecision(
    val isBlocked: Boolean,
    val category: HalalFilterCategory,
    val matchedToken: String? = null
)

/**
 * Dedicated Sharia-compliant Halal Audio Filter Agent.
 *
 * Strictly isolates and blocks music, songs, musical instruments, DJ remixes, beatbox,
 * karaoke, EDM, and instrumental tracks across Uyghur, Arabic, Turkish, and English —
 * while actively protecting pure vocal Nasheeds, Quran recitations, and spoken audio Dawah / lectures
 * (even when a lecture discusses the Islamic ruling on music or songs).
 */
object HalalAudioFilterAgent {

    private val DIACRITICS_REGEX = Regex("\\p{M}+")

    private val NO_MUSIC_PHRASES = listOf(
        "no music",
        "without music",
        "no instruments",
        "without instruments",
        "vocals only",
        "vocal only",
        "voice only",
        "a capella",
        "a cappella",
        "acapella",
        "acappella",
        "duff only",
        "daf only",
        "مۇزىكىسىز",
        "چالغۇسىز",
        "پەقەت ئاۋاز",
        "بدون موسيقى",
        "بدون موسيقي",
        "بدون ايقاع",
        "بدون إيقاع",
        "بدون معازف",
        "بدون آلات",
        "muziksiz",
        "calgisiz",
        "enstrumansiz"
    )

    private val QURAN_TOKENS = listOf(
        "quran", "qur'an", "kuran", "tilawat", "tilavet", "qiraat", "surah", "sura", "ayah", "ayat",
        "قۇرئان", "تىلاۋەت", "سۈرە", "ئايەت", "قارى", "قارىم",
        "قرآن", "تلاوة", "تلاوه", "سورة", "آية", "القارئ"
    )

    private val DAWAH_OR_LECTURE_STEMS = listOf(
        "dawah", "da'wah", "dawa", "dawat", "davet", "khutba", "khutbah", "hutbe", "vaaz", "waaz",
        "sohbet", "tefsir", "tafsir", "tafseer", "hadith", "hadis", "sermon", "lecture", "speech",
        "audio dawah", "islamic lecture", "fatwa", "fiqh", "aqidah", "seerah",
        "ئاۋازلىق دەۋەت", "ئاۋازلىق دەئۋەت", "ئاۋازلىق دەرس", "ئاۋازلىق نەسىھەت",
        "دەئۋەت", "دەۋەت", "دعوة", "دعوه", "خۇتبە", "خطبة", "خطبه", "ۋەز", "وعظ",
        "نەسىھەت", "نصيحة", "سۆھبەت", "مەرۇزە", "مەۋئىزە", "موعظة",
        "دەرس", "درس", "تەپسىر", "تفسير", "ھەدىس", "حديث", "محاضرة", "محاضره",
        "ئۇستاز", "شەيخ", "ھۆكمى", "پەتىۋا", "تەۋھىد", "ئەقىدە", "فىقھى", "سىيرەت",
        "الشيخ", "شيخ", "حكم", "فتوى", "فتاوى", "دروس", "خطب"
    )

    private val NASHEED_ALLOW_TOKENS = listOf(
        "nasheed", "nasheeds", "nashid", "nasyid", "neshid", "nesid", "neside",
        "anashid", "anasheed", "ilahi", "ilahiler", "ezan", "adhan", "azan",
        "naat", "munajat", "zikr", "dhikr", "salawat", "salavat", "hamd",
        "ahang", "ahangi", "ahanglar", "ahenk", "qasida", "qasidah",
        "tasbih", "takbir", "mawlid", "mevlid",
        "نەشىد", "ناشىد", "نەشىدە", "نەشىدلەر", "نەشىدىسى", "نەشىدلىرى",
        "ئاھاڭ", "ئاھاڭى", "ئاھاڭلار", "ئاھاڭلىرى", "ئىلاھىي",
        "قەسىدە", "نەزمە", "تەسبىھ", "تەكبىر",
        "مۇناجات", "مۇناجاتلار", "زېكىر", "دۇئا", "ئەزان", "نائات",
        "نشيد", "أناشيد", "اناشيد", "أنشودة", "انشودة",
        "ابتهال", "مديح", "قصيدة", "ذكر", "أذان"
    ) + QURAN_TOKENS + DAWAH_OR_LECTURE_STEMS

    private val ALLOW_STEM_PREFIXES = listOf(
        "nasheed", "nashid", "nasyid", "ilahi", "ahang", "dawah", "davet", "khutb",
        "نەشىد", "ناشىد", "ئاھاڭ", "دەئۋەت", "دەۋەت", "قۇرئان", "تەپسىر", "ھەدىس",
        "خۇتبە", "مۇناجات", "نشيد", "اناشيد", "دعوة", "دعوه"
    )

    // Strictly blocked Beatbox variants across English, Uyghur, Arabic, Turkish (even if tagged vocal/acapella)
    private val STRICT_BEATBOX_PHRASES = listOf(
        "beatbox",
        "beat box",
        "beat-box",
        "beatboxing",
        "human beatbox",
        "bitbox",
        "bitboks",
        "بىتبوكىس",
        "بىبوكىس",
        "بىت بوكىس",
        "بىتبوكس",
        "بيتبوكس",
        "بيت بوكس"
    )

    // Strictly blocked DJ / Remix / Electronic / Club markers (always blocked regardless of Nasheed/No-Music tags)
    private val STRICT_DJ_REMIX_PHRASES = listOf(
        "dj", "deejay", "remix", "rmx", "club mix", "extended mix", "party mix", "radio edit",
        "mashup", "megamix", "bootleg", "nightcore", "bass boosted", "bassboost", "8d audio",
        "edm", "techno", "trance", "dubstep", "hardstyle", "psytrance", "phonk", "synthwave",
        "deep house", "tech house", "electro house", "progressive house", "house music",
        "trap beat", "trap music", "type beat", "drum and bass", "dnb", "chillhop", "lofi", "lo-fi",
        "دىجى", "دىجېي", "دى جى", "رېمىكىس", "رېمىكس", "دي جي", "ريمكس", "ريميكس",
        "توزيع موسيقي", "مهرجان", "مهرجانات"
    )

    // Karaoke / Instrumental / Musical Instruments (blocked for general tracks & Nasheeds; Dawah lectures discussing rulings are shielded unless karaoke/instrumental/backing track)
    private val HARD_PRODUCTION_INSTRUMENTAL_PHRASES = listOf(
        "instrumental", "karaoke", "minus one", "backing track", "enstrumantal", "piano solo", "guitar solo", "drum solo", "ney solo"
    )

    private val MUSICAL_INSTRUMENT_AND_GENRE_PHRASES = listOf(
        "electro", "hip hop", "hip-hop", "hiphop", "rap", "r&b", "rnb",
        "heavy metal", "death metal", "jazz", "blues", "reggae", "disco", "funk",
        "salsa", "tango", "waltz", "dance music", "oyun havasi", "halay", "dabs", "dabke",
        "enstruman", "calgi", "calgili",
        "piano", "guitar", "violin", "cello", "flute", "saxophone", "sax", "trumpet",
        "accordion", "synthesizer", "synth", "drums", "percussion", "orchestra",
        "symphony", "concerto", "sonata", "overture", "ukulele", "banjo", "mandolin",
        "clarinet", "harpsichord", "baglama", "keman", "gitar", "piyano", "bateri",
        "davul", "zurna", "darbuka", "kanun", "ud", "oud",
        "چالغۇ", "چالغۇلۇق", "ساز", "دۇتتار", "دۇتار", "راۋاب", "غىجەك", "تەمبۇر", "چاڭ",
        "سۇناي", "ناغرا", "پىئانىنو", "پىيانىنو", "گىتتار", "گىتار", "ئىسكىرىپكا", "ئاككوردىئون",
        "ئۇسسۇل", "ئۇسۇل", "مەشرەپ", "مۇقام",
        "دبكة", "عزف", "معازف", "آلات موسيقية", "الات موسيقية",
        "بيانو", "جيتار", "قيتار", "كمان", "عود", "قانون", "أورغ", "اورغ", "طبل", "طبلة",
        "راب", "هيب هوب"
    )

    // Music / song words rejected when present in title/filename and NOT a pure Nasheed / Quran / Dawah track
    private val GENERAL_MUSIC_TOKENS = listOf(
        "music", "musical", "muzik", "muzika", "muzikli", "song", "songs", "pop song", "love song",
        "pop music", "k-pop", "kpop", "j-pop", "jpop", "hard rock", "punk",
        "sarki", "sarkisi", "sarkilar", "turku", "arabesk", "konser", "concert",
        "مۇزىكا", "مۇزىكىلىق", "ناخشا", "ناخشىسى", "ناخشىلار", "ناخشىچى",
        "موسيقى", "موسيقي", "موسيقية", "أغنية", "اغنية", "أغاني", "اغاني", "غناء", "طرب"
    )

    // Unambiguous club / electronic / instrumental / hip-hop ID3 genres
    private val STRICT_MUSIC_GENRE_VALUES = setOf(
        "metal", "heavy metal", "death metal", "hip hop", "hip-hop", "rap",
        "electronic", "edm", "house", "techno", "trance", "dubstep",
        "jazz", "reggae", "disco", "funk", "instrumental", "karaoke",
        "club", "dj", "remix", "punk", "trap", "phonk", "lofi", "beatbox"
    )

    private val regexCache = HashMap<String, Regex>()

    fun evaluate(
        title: String,
        artist: String = "",
        album: String = "",
        genre: String? = null,
        displayName: String = "",
        folderPath: String? = null
    ): HalalFilterDecision {
        val normTitleAndFile = normalizeText("$title $displayName")
        val normArtist = normalizeText(artist)
        val normGenre = normalizeText(genre.orEmpty())
        val normAll = normalizeText("$title $displayName $artist $album ${genre.orEmpty()}")
        if (normAll.isBlank()) {
            return HalalFilterDecision(isBlocked = false, category = HalalFilterCategory.ALLOWED_GENERAL)
        }

        val hasNoMusicPhrase = containsAnyPhrase(normAll, NO_MUSIC_PHRASES)
        val hasQuranInTitle = containsAnyToken(normTitleAndFile, QURAN_TOKENS)
        val hasQuran = hasQuranInTitle || containsAnyToken(normArtist, QURAN_TOKENS)
        val hasDawahLectureInTitle = containsAnyStem(normTitleAndFile, DAWAH_OR_LECTURE_STEMS) ||
            containsAnyPhrase(normTitleAndFile, DAWAH_OR_LECTURE_STEMS)
        val hasDawahInArtist = containsAnyStem(normArtist, DAWAH_OR_LECTURE_STEMS)
        val hasNasheedInTitle = containsAllowedVocals(normTitleAndFile) && !hasQuranInTitle && !hasDawahLectureInTitle
        val hasExplicitAllowed = containsAllowedVocals(normTitleAndFile) || containsAllowedVocals(normArtist)

        // 1. ALWAYS block Beatbox across all metadata (even if labeled vocal / acapella / nasheed)
        findFirstToken(normTitleAndFile, STRICT_BEATBOX_PHRASES)?.let { tok ->
            if (!hasDawahLectureInTitle) {
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_BEATBOX, tok)
            }
        }
        if (!hasDawahLectureInTitle && !hasQuran) {
            findFirstToken(normArtist, STRICT_BEATBOX_PHRASES)?.let { tok ->
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_BEATBOX, tok)
            }
        }

        // 2. ALWAYS block DJ / Remix / Electronic / Club production tags
        findFirstToken(normTitleAndFile, STRICT_DJ_REMIX_PHRASES)?.let { tok ->
            return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_DJ_REMIX, tok)
        }
        if (!hasExplicitAllowed) {
            findFirstToken(normArtist, STRICT_DJ_REMIX_PHRASES)?.let { tok ->
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_DJ_REMIX, tok)
            }
        }

        // 3. Respect explicit "no music / vocals only / مۇزىكىسىز / بدون موسيقى" for pure vocal tracks
        if (hasNoMusicPhrase) {
            val cat = when {
                hasQuranInTitle -> HalalFilterCategory.ALLOWED_QURAN
                hasDawahLectureInTitle -> HalalFilterCategory.ALLOWED_DAWAH
                hasNasheedInTitle -> HalalFilterCategory.ALLOWED_NASHEED
                hasQuran -> HalalFilterCategory.ALLOWED_QURAN
                hasDawahInArtist -> HalalFilterCategory.ALLOWED_DAWAH
                else -> HalalFilterCategory.ALLOWED_NASHEED
            }
            return HalalFilterDecision(false, cat)
        }

        // 4. Block Karaoke / Instrumental / Backing Track production markers
        findFirstToken(normTitleAndFile, HARD_PRODUCTION_INSTRUMENTAL_PHRASES)?.let { tok ->
            return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_INSTRUMENTAL, tok)
        }

        // 5. Block musical instruments & dance/non-vocal genres in title or filename
        //    (Spoken Dawah / Lectures discussing rulings on instruments are shielded from false positives!)
        findFirstToken(normTitleAndFile, MUSICAL_INSTRUMENT_AND_GENRE_PHRASES)?.let { tok ->
            if (!hasDawahLectureInTitle && !hasQuran) {
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_INSTRUMENTAL, tok)
            }
        }

        // 6. Block strictly unambiguous DJ / Electronic / Instrumental / Hip-Hop / Beatbox ID3 genres
        //    unless the track is clearly a Nasheed, Quran recitation, or Dawah lecture
        if (normGenre.isNotBlank() && isMusicGenre(normGenre)) {
            if (!hasExplicitAllowed && !hasDawahLectureInTitle && !hasQuran) {
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_MUSIC_SONG, normGenre)
            }
        }

        // 7. Block explicit song / music words in title or filename when NOT a Nasheed, Quran, or Dawah lecture
        findFirstToken(normTitleAndFile, GENERAL_MUSIC_TOKENS)?.let { tok ->
            if (!hasExplicitAllowed && !hasDawahLectureInTitle && !hasDawahInArtist && !hasQuran) {
                return HalalFilterDecision(true, HalalFilterCategory.BLOCKED_MUSIC_SONG, tok)
            }
        }

        val allowedCategory = when {
            hasQuranInTitle -> HalalFilterCategory.ALLOWED_QURAN
            hasDawahLectureInTitle -> HalalFilterCategory.ALLOWED_DAWAH
            hasNasheedInTitle -> HalalFilterCategory.ALLOWED_NASHEED
            hasQuran -> HalalFilterCategory.ALLOWED_QURAN
            hasDawahInArtist -> HalalFilterCategory.ALLOWED_DAWAH
            hasExplicitAllowed -> HalalFilterCategory.ALLOWED_NASHEED
            else -> HalalFilterCategory.ALLOWED_GENERAL
        }
        return HalalFilterDecision(isBlocked = false, category = allowedCategory)
    }

    private fun containsAllowedVocals(normalized: String): Boolean {
        if (normalized.isBlank()) return false
        return containsAnyToken(normalized, NASHEED_ALLOW_TOKENS) ||
            containsAnyStem(normalized, ALLOW_STEM_PREFIXES)
    }

    private fun containsAnyStem(normalized: String, stems: List<String>): Boolean {
        if (normalized.isBlank()) return false
        return stems.any { stem ->
            val normStem = normalizeText(stem)
            normStem.isNotBlank() && containsWordPrefix(normalized, normStem)
        }
    }

    private fun containsWordPrefix(normalized: String, prefix: String): Boolean {
        val key = "prefix:$prefix"
        val regex = synchronized(regexCache) {
            regexCache.getOrPut(key) {
                Regex("(?<![\\p{L}\\p{N}])${Regex.escape(prefix)}[\\p{L}]*(?![\\p{L}\\p{N}])")
            }
        }
        return regex.containsMatchIn(normalized)
    }

    private fun isMusicGenre(normGenre: String): Boolean {
        if (normGenre in STRICT_MUSIC_GENRE_VALUES) return true
        return STRICT_MUSIC_GENRE_VALUES.any { token -> containsWord(normGenre, token) }
    }

    internal fun normalizeText(input: String): String {
        if (input.isBlank()) return ""
        val normalizedScript = input
            .replace('İ', 'i')
            .replace('I', 'i')
            .replace('ı', 'i')
            .replace('Ş', 's').replace('ş', 's')
            .replace('Ğ', 'g').replace('ğ', 'g')
            .replace('Ü', 'u').replace('ü', 'u')
            .replace('Ö', 'o').replace('ö', 'o')
            .replace('Ç', 'c').replace('ç', 'c')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
        val decomposed = Normalizer.normalize(normalizedScript, Normalizer.Form.NFKD)
        return DIACRITICS_REGEX.replace(decomposed, "")
            .lowercase(Locale.ROOT)
            .replace('_', ' ')
            .replace('-', ' ')
            .replace('.', ' ')
            .replace('/', ' ')
            .replace('\\', ' ')
            .replace('(', ' ')
            .replace(')', ' ')
            .replace('[', ' ')
            .replace(']', ' ')
            .replace('{', ' ')
            .replace('}', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsAnyPhrase(normalized: String, phrases: List<String>): Boolean {
        return phrases.any { phrase ->
            val normPhrase = normalizeText(phrase)
            normPhrase.isNotBlank() && containsWord(normalized, normPhrase)
        }
    }

    private fun containsAnyToken(normalized: String, tokens: List<String>): Boolean {
        return findFirstToken(normalized, tokens) != null
    }

    private fun findFirstToken(normalized: String, tokens: List<String>): String? {
        for (token in tokens) {
            val normToken = normalizeText(token)
            if (normToken.isNotBlank() && containsWord(normalized, normToken)) {
                return token
            }
        }
        return null
    }

    private fun containsWord(normalized: String, token: String): Boolean {
        val regex = synchronized(regexCache) {
            regexCache.getOrPut(token) {
                Regex("(?<![\\p{L}\\p{N}])${Regex.escape(token)}(?![\\p{L}\\p{N}])")
            }
        }
        return regex.containsMatchIn(normalized)
    }
}

/**
 * Facade retained for backwards compatibility with MediaScanner and repositories;
 * delegates all classification to [HalalAudioFilterAgent].
 */
object AudioContentFilter {

    fun evaluateTrack(
        title: String,
        artist: String = "",
        album: String = "",
        genre: String? = null,
        displayName: String = "",
        folderPath: String? = null
    ): HalalFilterDecision = HalalAudioFilterAgent.evaluate(
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        displayName = displayName,
        folderPath = folderPath
    )

    fun isExcludedMusicTrack(
        title: String,
        artist: String = "",
        album: String = "",
        genre: String? = null,
        displayName: String = "",
        folderPath: String? = null
    ): Boolean = HalalAudioFilterAgent.evaluate(
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        displayName = displayName,
        folderPath = folderPath
    ).isBlocked

    internal fun normalizeText(input: String): String = HalalAudioFilterAgent.normalizeText(input)
}
