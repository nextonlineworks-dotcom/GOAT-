package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        SavedPayoutAccountEntity::class,
        WalletTransactionEntity::class,
        UsedVerificationCodeEntity::class,
        GeneratedCodeEntity::class,
        TaskClaimEntity::class,
        LeaderboardPeerEntity::class,
        VipMoneyTransferEntity::class,
        TransferAuditLogEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class BirrTapDatabase : RoomDatabase() {
    abstract fun birrTapDao(): BirrTapDao

    companion object {
        private const val DB_NAME = "goat_platform_database.db"

        @Volatile
        private var INSTANCE: BirrTapDatabase? = null

        private fun upgradeToV5(db: SupportSQLiteDatabase) {
            val existingColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(`wallet_transactions`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0) {
                        existingColumns.add(cursor.getString(nameIdx))
                    }
                }
            }

            // Rebuild wallet_transactions with the exact v5 column definitions (including DEFAULT '')
            // so upgrades from v3, early v4 (without DEFAULT ''), and late v4 all match Room validation
            // while preserving every existing transaction row.
            db.execSQL("DROP TABLE IF EXISTS `wallet_transactions_v5_tmp`")
            db.execSQL(
                "CREATE TABLE `wallet_transactions_v5_tmp` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`referenceCode` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`providerId` TEXT NOT NULL, " +
                    "`title` TEXT NOT NULL, " +
                    "`accountHolderName` TEXT NOT NULL, " +
                    "`accountIdentifier` TEXT NOT NULL, " +
                    "`coinsDelta` INTEGER NOT NULL, " +
                    "`localAmountDelta` REAL NOT NULL, " +
                    "`currencyCode` TEXT NOT NULL, " +
                    "`usdEquivalent` REAL NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, " +
                    "`userPhone` TEXT NOT NULL DEFAULT '', " +
                    "`description` TEXT NOT NULL DEFAULT '', " +
                    "`screenshotBase64` TEXT NOT NULL DEFAULT '', " +
                    "`taxRef` TEXT NOT NULL DEFAULT '', " +
                    "`taxScreenshotBase64` TEXT NOT NULL DEFAULT '')"
            )

            val coreColumnsPresent = listOf(
                "id", "referenceCode", "type", "providerId", "title",
                "accountHolderName", "accountIdentifier", "coinsDelta",
                "localAmountDelta", "currencyCode", "usdEquivalent", "status", "createdAt",
            ).all { it in existingColumns }

            if (coreColumnsPresent) {
                val userPhoneExpr = if ("userPhone" in existingColumns) "COALESCE(`userPhone`, '')" else "''"
                val descExpr = if ("description" in existingColumns) "COALESCE(`description`, '')" else "''"
                val shotExpr = if ("screenshotBase64" in existingColumns) "COALESCE(`screenshotBase64`, '')" else "''"
                val taxRefExpr = if ("taxRef" in existingColumns) "COALESCE(`taxRef`, '')" else "''"
                val taxShotExpr = if ("taxScreenshotBase64" in existingColumns) "COALESCE(`taxScreenshotBase64`, '')" else "''"

                db.execSQL(
                    "INSERT INTO `wallet_transactions_v5_tmp` (" +
                        "`id`, `referenceCode`, `type`, `providerId`, `title`, " +
                        "`accountHolderName`, `accountIdentifier`, `coinsDelta`, " +
                        "`localAmountDelta`, `currencyCode`, `usdEquivalent`, `status`, `createdAt`, " +
                        "`userPhone`, `description`, `screenshotBase64`, `taxRef`, `taxScreenshotBase64`) " +
                        "SELECT `id`, `referenceCode`, `type`, `providerId`, `title`, " +
                        "`accountHolderName`, `accountIdentifier`, `coinsDelta`, " +
                        "`localAmountDelta`, `currencyCode`, `usdEquivalent`, `status`, `createdAt`, " +
                        "$userPhoneExpr, $descExpr, $shotExpr, $taxRefExpr, $taxShotExpr " +
                        "FROM `wallet_transactions`"
                )
            }

            db.execSQL("DROP TABLE IF EXISTS `wallet_transactions`")
            db.execSQL("ALTER TABLE `wallet_transactions_v5_tmp` RENAME TO `wallet_transactions`")

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `used_verification_codes` (" +
                    "`code` TEXT NOT NULL, " +
                    "`txId` INTEGER NOT NULL, " +
                    "`usedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`code`))"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `generated_verification_codes` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`code` TEXT NOT NULL, " +
                    "`phone` TEXT NOT NULL, " +
                    "`amount` TEXT NOT NULL, " +
                    "`reference` TEXT NOT NULL, " +
                    "`expiryTime` INTEGER NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL)"
            )
        }

        private fun upgradeToV6(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `vip_money_transfers` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`transactionId` TEXT NOT NULL, " +
                    "`codeHash` TEXT NOT NULL, " +
                    "`transferCode` TEXT NOT NULL, " +
                    "`direction` TEXT NOT NULL, " +
                    "`senderPhone` TEXT NOT NULL, " +
                    "`senderPhoneKey` TEXT NOT NULL, " +
                    "`recipientPhone` TEXT NOT NULL, " +
                    "`recipientPhoneKey` TEXT NOT NULL, " +
                    "`amountLocal` REAL NOT NULL, " +
                    "`currencyCode` TEXT NOT NULL, " +
                    "`amountUsd` REAL NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`createdAtMs` INTEGER NOT NULL, " +
                    "`expiresAtMs` INTEGER NOT NULL, " +
                    "`settledAtMs` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_vip_money_transfers_codeHash_direction` " +
                    "ON `vip_money_transfers` (`codeHash`, `direction`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_vip_money_transfers_transactionId` " +
                    "ON `vip_money_transfers` (`transactionId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_vip_money_transfers_status` " +
                    "ON `vip_money_transfers` (`status`)"
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `transfer_audit_logs` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`transactionId` TEXT NOT NULL, " +
                    "`codeHashPrefix` TEXT NOT NULL, " +
                    "`actorPhoneKey` TEXT NOT NULL, " +
                    "`action` TEXT NOT NULL, " +
                    "`outcome` TEXT NOT NULL, " +
                    "`amountUsd` REAL NOT NULL, " +
                    "`currencyCode` TEXT NOT NULL, " +
                    "`details` TEXT NOT NULL, " +
                    "`createdAtMs` INTEGER NOT NULL)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transfer_audit_logs_transactionId` " +
                    "ON `transfer_audit_logs` (`transactionId`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transfer_audit_logs_createdAtMs` " +
                    "ON `transfer_audit_logs` (`createdAtMs`)"
            )
        }

        private fun upgradeToV7(db: SupportSQLiteDatabase) {
            val existingColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(`user_profile`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0) {
                        existingColumns.add(cursor.getString(nameIdx))
                    }
                }
            }
            if ("purchaseWalletUsd" !in existingColumns) {
                db.execSQL(
                    "ALTER TABLE `user_profile` ADD COLUMN `purchaseWalletUsd` REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        internal val MIGRATION_3_5 = object : Migration(3, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV6(db)
            }
        }

        internal val MIGRATION_4_6 = object : Migration(4, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
                upgradeToV6(db)
            }
        }

        internal val MIGRATION_3_6 = object : Migration(3, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
                upgradeToV6(db)
            }
        }

        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV7(db)
            }
        }

        internal val MIGRATION_5_7 = object : Migration(5, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV6(db)
                upgradeToV7(db)
            }
        }

        internal val MIGRATION_4_7 = object : Migration(4, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
                upgradeToV6(db)
                upgradeToV7(db)
            }
        }

        internal val MIGRATION_3_7 = object : Migration(3, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                upgradeToV5(db)
                upgradeToV6(db)
                upgradeToV7(db)
            }
        }

        fun getInstance(context: Context): BirrTapDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BirrTapDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(
                        MIGRATION_3_5,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_4_6,
                        MIGRATION_3_6,
                        MIGRATION_6_7,
                        MIGRATION_5_7,
                        MIGRATION_4_7,
                        MIGRATION_3_7,
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
