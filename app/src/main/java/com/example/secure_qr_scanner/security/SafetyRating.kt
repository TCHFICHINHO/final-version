package com.example.secure_qr_scanner.security

import androidx.annotation.Keep

/**
 * Immutable data class representing the final output of the URL detection engine.
 */
@Keep
data class SafetyRating(
    val score: Int,
    val label: Label,
    val matchedRules: List<String>,
    val blacklisted: Boolean,
    val rawUrl: String,
    val sanitisedUrl: String,
    val analysisMs: Long = 0L,
) {

    /** Three-tier verdict. */
    enum class Label(val displayName: String) {
        SAFE("Safe"),
        SUSPICIOUS("Suspicious"),
        UNSAFE("Unsafe");

        companion object {
            fun fromScore(score: Int): Label = when {
                score < 40  -> UNSAFE
                score < 70  -> SUSPICIOUS
                else        -> SAFE
            }
        }
    }

    val isSafe: Boolean get() = label == Label.SAFE

    override fun toString(): String =
        "SafetyRating(label=$label, score=$score, blacklisted=$blacklisted, " +
        "rules=${matchedRules.joinToString()}, url=$sanitisedUrl, ms=$analysisMs)"

    companion object {
        fun invalid(rawUrl: String) = SafetyRating(
            score        = 0,
            label        = Label.UNSAFE,
            matchedRules = listOf("INVALID_URL"),
            blacklisted  = false,
            rawUrl       = rawUrl,
            sanitisedUrl = rawUrl,
        )
    }
}
