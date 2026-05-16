package com.example.secure_qr_scanner.security

import android.content.Context
import android.net.Uri
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.IDN
import java.util.Locale

@Entity(
    tableName = "blacklist",
    indices = [Index(value = ["domain_hash"], unique = true)],
)
data class BlacklistEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "domain_hash") val domainHash: String,
    @ColumnInfo(name = "label") val label: String = "",
    @ColumnInfo(name = "added_at") val addedAt: Long = System.currentTimeMillis() / 1_000,
    @ColumnInfo(name = "expires_at") val expiresAt: Long = 0L,
)

@Dao
interface BlacklistDao {

    @Query(
        """SELECT COUNT(*) FROM blacklist
           WHERE domain_hash = :hash
           AND (expires_at = 0 OR expires_at > :nowSec)"""
    )
    suspend fun countByHash(hash: String, nowSec: Long = System.currentTimeMillis() / 1_000): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BlacklistEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<BlacklistEntry>)

    @Query("DELETE FROM blacklist WHERE domain_hash = :hash")
    suspend fun deleteByHash(hash: String)

    @Query("DELETE FROM blacklist WHERE expires_at != 0 AND expires_at <= :nowSec")
    suspend fun purgeExpired(nowSec: Long = System.currentTimeMillis() / 1_000): Int

    @Query("SELECT COUNT(*) FROM blacklist")
    suspend fun totalCount(): Int
}

@Database(entities = [BlacklistEntry::class], version = 1, exportSchema = false)
abstract class BlacklistDatabase : RoomDatabase() {
    abstract fun blacklistDao(): BlacklistDao

    companion object {
        @Volatile private var INSTANCE: BlacklistDatabase? = null

        fun get(context: Context): BlacklistDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BlacklistDatabase::class.java,
                    "secure_qr_blacklist.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

interface RemoteThreatApi {
    suspend fun isDomainMalicious(domain: String, timeoutMs: Long = 3_000L): Boolean
}

object NoOpRemoteThreatApi : RemoteThreatApi {
    override suspend fun isDomainMalicious(domain: String, timeoutMs: Long) = false
}

class BlacklistChecker(
    private val db: BlacklistDatabase,
    private val remoteApi: RemoteThreatApi = NoOpRemoteThreatApi,
    private val cacheRemoteHits: Boolean = true,
    private val remoteCacheTtlSec: Long = 86_400L,
) {

    data class Result(
        val blacklisted: Boolean,
        val source: Source,
        val domain: String,
    ) {
        enum class Source { LOCAL_DB, REMOTE_API, NOT_FOUND }
    }

    suspend fun check(url: String, useRemote: Boolean = true): Result =
        withContext(Dispatchers.IO) {
            val domain = extractDomain(url)
                ?: return@withContext Result(false, Result.Source.NOT_FOUND, "")

            val hash = sha256Hex(domain)

            if (db.blacklistDao().countByHash(hash) > 0) {
                return@withContext Result(true, Result.Source.LOCAL_DB, domain)
            }

            if (useRemote) {
                val remoteHit = runCatching { remoteApi.isDomainMalicious(domain) }
                    .getOrDefault(false)

                if (remoteHit) {
                    if (cacheRemoteHits) persistToLocal(hash, domain)
                    return@withContext Result(true, Result.Source.REMOTE_API, domain)
                }
            }

            Result(false, Result.Source.NOT_FOUND, domain)
        }

    suspend fun addDomain(rawDomain: String, label: String = "", ttlSec: Long = 0L) =
        withContext(Dispatchers.IO) {
            val domain  = normaliseDomain(rawDomain) ?: return@withContext
            val hash    = sha256Hex(domain)
            val expiry  = if (ttlSec > 0) System.currentTimeMillis() / 1_000 + ttlSec else 0L
            db.blacklistDao().insert(BlacklistEntry(domainHash = hash, label = label, expiresAt = expiry))
        }

    suspend fun seedDomains(domains: List<String>, label: String = "seed", ttlSec: Long = 0L) =
        withContext(Dispatchers.IO) {
            val now    = System.currentTimeMillis() / 1_000
            val expiry = if (ttlSec > 0) now + ttlSec else 0L
            val entries = domains
                .mapNotNull { normaliseDomain(it) }
                .distinct()
                .map { d -> BlacklistEntry(domainHash = sha256Hex(d), label = label, expiresAt = expiry) }
            db.blacklistDao().insertAll(entries)
        }

    suspend fun purgeExpired(): Int =
        withContext(Dispatchers.IO) { db.blacklistDao().purgeExpired() }

    suspend fun size(): Int =
        withContext(Dispatchers.IO) { db.blacklistDao().totalCount() }

    private fun extractDomain(url: String): String? {
        if (url.isBlank() || url.length > 2_048) return null
        val uri  = Uri.parse(url.trim())
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        return normaliseDomain(host)
    }

    private fun normaliseDomain(raw: String): String? {
        val trimmed = raw.trim().lowercase(Locale.ROOT).trimEnd('.')
        if (trimmed.isEmpty()) return null
        return try {
            IDN.toASCII(trimmed, IDN.ALLOW_UNASSIGNED)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private suspend fun persistToLocal(hash: String, domain: String) {
        val expiry = System.currentTimeMillis() / 1_000 + remoteCacheTtlSec
        db.blacklistDao().insert(
            BlacklistEntry(domainHash = hash, label = "remote-hit-cached", expiresAt = expiry)
        )
    }

    private fun sha256Hex(input: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }
}
