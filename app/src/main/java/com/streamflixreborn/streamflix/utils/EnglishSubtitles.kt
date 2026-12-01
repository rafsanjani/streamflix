package com.streamflixreborn.streamflix.utils

import androidx.media3.common.C
import androidx.media3.common.TrackSelectionParameters
import com.streamflixreborn.streamflix.models.Video

/**
 * Makes English closed captions the default subtitle track for everything played.
 *
 * Side-loaded subtitles only have a free-text label, so English and CC/SDH
 * tracks are detected from that label. Subtitles embedded in the stream are
 * handled by the language and role preferences in [applyTo].
 */
object EnglishSubtitles {

    private val ENGLISH_REGEX = Regex("""(?i)\b(english|eng|en)\b""")
    private val CC_REGEX = Regex("""(?i)\b(cc|sdh|hi|closed\s*captions?|hearing\s*impaired)\b""")

    fun isEnglish(label: String): Boolean = ENGLISH_REGEX.containsMatchIn(label)

    fun isClosedCaption(label: String): Boolean = CC_REGEX.containsMatchIn(label)

    /**
     * Marks the best English subtitle as the only default: English CC first,
     * then any English track. When there is no English subtitle, no
     * side-loaded track stays default, so a foreign one is never forced on.
     */
    fun selectDefault(subtitles: List<Video.Subtitle>) {
        val english = subtitles.filter { isEnglish(it.label) }
        val best = english.firstOrNull { isClosedCaption(it.label) } ?: english.firstOrNull()
        subtitles.forEach { it.default = it === best }
    }

    /** Turns subtitles on and prefers English captions among embedded tracks. */
    fun applyTo(builder: TrackSelectionParameters.Builder): TrackSelectionParameters.Builder =
        builder
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setPreferredTextLanguage("en")
            .setPreferredTextRoleFlags(
                C.ROLE_FLAG_CAPTION or C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND
            )
}
