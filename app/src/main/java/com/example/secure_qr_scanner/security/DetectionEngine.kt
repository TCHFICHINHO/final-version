package com.example.secure_qr_scanner.security

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DetectionEngine @Inject constructor(
    private val blacklistChecker: BlacklistChecker
) {

    data class Config(
        val useRemoteApi: Boolean    = false,
        val remoteTimeoutMs: Long    = 3_000L,
        val heuristicWeight: Double  = 1.0,
        val scoreFloor: Int          = 0,
    )

    private var config = Config()

    suspend fun analyse(rawUrl: String): SafetyRating = withContext(Dispatchers.Default) {
        val startMs = System.currentTimeMillis()
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext SafetyRating.invalid(rawUrl)
        }

        try {
            coroutineScope {
                val heuristicDeferred = async {
                    runCatching { HeuristicAnalyzer.analyse(trimmed) }
                        .getOrElse { ex ->
                            HeuristicAnalyzer.Result(
                                score        = 0,
                                matchedRules = listOf("HEURISTIC_ERROR:${ex.javaClass.simpleName}"),
                                sanitisedUrl = trimmed,
                            )
                        }
                }

                val blacklistDeferred = async(Dispatchers.IO) {
                    runCatching {
                        if (config.useRemoteApi) {
                            withTimeoutOrNull(config.remoteTimeoutMs) {
                                blacklistChecker.check(trimmed, useRemote = true)
                            } ?: blacklistChecker.check(trimmed, useRemote = false)
                        } else {
                            blacklistChecker.check(trimmed, useRemote = false)
                        }
                    }.getOrElse { ex ->
                        BlacklistChecker.Result(
                            blacklisted = false,
                            source      = BlacklistChecker.Result.Source.NOT_FOUND,
                            domain      = "error:${ex.javaClass.simpleName}",
                        )
                    }
                }

                val heuristic  = heuristicDeferred.await()
                val blacklist  = blacklistDeferred.await()

                merge(
                    rawUrl      = rawUrl,
                    heuristic   = heuristic,
                    blacklist   = blacklist,
                    elapsedMs   = System.currentTimeMillis() - startMs,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: Exception) {
            SafetyRating(
                score        = 0,
                label        = SafetyRating.Label.UNSAFE,
                matchedRules = listOf("ENGINE_FATAL_ERROR:${ex.javaClass.simpleName}"),
                blacklisted  = false,
                rawUrl       = rawUrl,
                sanitisedUrl = trimmed,
                analysisMs   = System.currentTimeMillis() - startMs,
            )
        }
    }

    private fun merge(
        rawUrl:    String,
        heuristic: HeuristicAnalyzer.Result,
        blacklist: BlacklistChecker.Result,
        elapsedMs: Long,
    ): SafetyRating {

        val allRules = mutableListOf<String>()
        allRules += heuristic.matchedRules

        val finalScore: Int
        val blacklisted: Boolean
        if (blacklist.blacklisted) {
            allRules += "BLACKLISTED:${blacklist.source.name}"
            finalScore  = 0
            blacklisted = true
        } else {
            val rawScore = (heuristic.score * config.heuristicWeight).toInt()
            finalScore  = rawScore.coerceAtLeast(config.scoreFloor)
            blacklisted = false
        }

        val label = SafetyRating.Label.fromScore(finalScore)

        return SafetyRating(
            score        = finalScore,
            label        = label,
            matchedRules = allRules.distinct(),
            blacklisted  = blacklisted,
            rawUrl       = rawUrl,
            sanitisedUrl = heuristic.sanitisedUrl,
            analysisMs   = elapsedMs,
        )
    }

    fun setConfig(newConfig: Config) {
        config = newConfig
    }
}
