package com.nomoney.security.di

import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.nomoney.security.android.AndroidBackupCrypto
import com.nomoney.security.android.AndroidSecurityStorage
import com.nomoney.security.android.KeystoreCrypto
import com.nomoney.security.android.SqlCipherDatabaseManager
import com.nomoney.security.port.BackupCryptoPort
import com.nomoney.security.port.SecurityStoragePort
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val securityAndroidModule = module {
    single { KeystoreCrypto(androidContext()) }
    single<SecurityStoragePort> { AndroidSecurityStorage(androidContext(), get()) }
    single<BackupCryptoPort> { AndroidBackupCrypto() }
    single { SqlCipherDatabaseManager(androidContext(), get()) }
    single<SupportSQLiteOpenHelper.Factory> { get<SqlCipherDatabaseManager>().createOpenHelperFactory() }
}
