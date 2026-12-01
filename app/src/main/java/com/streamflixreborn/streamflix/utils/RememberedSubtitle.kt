package com.streamflixreborn.streamflix.utils

import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import com.streamflixreborn.streamflix.models.Video
import java.util.Locale

/**
 * Restores the subtitle language the user picked last time.
 *
 * The player settings store that choice in [UserPreferences.subtitleName] as a
 * short text such as "En", "English" or "Español". This turns it into an ISO
 * language code so it can match both side-loaded subtitles (by label) and
 * subtitles embedded in the stream (by language).
 */
object RememberedSubtitle {

    /**
     * ISO 639-1 code of the last picked subtitle language for [video], or null
     * if subtitles were off or the user disabled automatic server subtitles
     * for a server that honours that setting.
     */
    fun languageCode(video: Video): String? {
        if (video.useServerSubtitleSetting && UserPreferences.serverAutoSubtitlesDisabled) return null
        return UserPreferences.subtitleName?.let { toLanguageCode(it) }
    }

    /** Turns a language code or name ("en", "eng", "English", "Inglés") into an ISO 639-1 code. */
    fun toLanguageCode(text: String): String? {
        val word = text.trim().split(WORD_SEPARATOR).firstOrNull()?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() } ?: return null
        return languagesByName[word]
    }

    /**
     * True when the label starts with the language ("en", "English [CC]") or
     * names it in full anywhere ("Subtitles - English"). Short words are only
     * checked at the start, so words like "it" or "no" in a title don't match.
     */
    fun matches(label: String, languageCode: String): Boolean {
        if (toLanguageCode(label) == languageCode) return true
        return label.split(WORD_SEPARATOR).any {
            it.length > 3 && languagesByName[it.lowercase(Locale.ROOT)] == languageCode
        }
    }

    /**
     * Marks the first side-loaded subtitle in [languageCode] as the only
     * default. Changes nothing and returns false when no subtitle matches,
     * so the provider's own defaults still apply.
     */
    fun selectDefault(subtitles: List<Video.Subtitle>, languageCode: String): Boolean {
        val match = subtitles.firstOrNull { matches(it.label, languageCode) } ?: return false
        subtitles.forEach { it.default = it === match }
        return true
    }

    /** Turns subtitles on and prefers [languageCode] among tracks embedded in the stream. */
    fun applyTo(
        builder: TrackSelectionParameters.Builder,
        languageCode: String,
    ): TrackSelectionParameters.Builder =
        builder
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setPreferredTextLanguage(languageCode)

    private val WORD_SEPARATOR = Regex("""[^\p{L}]+""")

    /** Lower-case language codes and names (in English, the device language and the language itself) to ISO 639-1 codes. */
    private val languagesByName: Map<String, String> by lazy {
        val map = HashMap<String, String>()
        for (code in Locale.getISOLanguages()) {
            val locale = Locale(code)
            map.putIfAbsent(code, code)
            runCatching { locale.isO3Language }.getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { map.putIfAbsent(it, code) }
            listOf(
                locale.getDisplayLanguage(Locale.ENGLISH),
                locale.getDisplayLanguage(),
                locale.getDisplayLanguage(locale),
            ).forEach { name ->
                name.lowercase(Locale.ROOT).split(WORD_SEPARATOR).firstOrNull()
                    ?.takeIf { it.length > 3 }
                    ?.let { map.putIfAbsent(it, code) }
            }
        }
        map
    }
}
