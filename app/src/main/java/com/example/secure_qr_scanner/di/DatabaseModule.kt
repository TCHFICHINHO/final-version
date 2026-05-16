package com.example.secure_qr_scanner.di

import android.content.Context
import androidx.room.Room
import com.example.secure_qr_scanner.data.AppDatabase
import com.example.secure_qr_scanner.security.BlacklistChecker
import com.example.secure_qr_scanner.security.BlacklistDatabase
import com.example.secure_qr_scanner.security.NoOpRemoteThreatApi
import com.example.secure_qr_scanner.ui.audit.AuditLogDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "secure_qr_scanner_db"
        ).build()
    }

    @Provides
    fun provideAuditLogDao(database: AppDatabase): AuditLogDao {
        return database.auditLogDao()
    }

    @Provides
    @Singleton
    fun provideBlacklistDatabase(@ApplicationContext context: Context): BlacklistDatabase {
        return BlacklistDatabase.get(context)
    }

    @Provides
    @Singleton
    fun provideBlacklistChecker(database: BlacklistDatabase): BlacklistChecker {
        return BlacklistChecker(
            db = database,
            remoteApi = NoOpRemoteThreatApi,
            cacheRemoteHits = true
        )
    }
}
