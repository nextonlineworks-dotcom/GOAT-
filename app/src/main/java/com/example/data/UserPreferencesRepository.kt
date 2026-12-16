package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.CountryRegistry
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.goatDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "goat_settings"
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val darkTheme: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val countryIso: String = "ET",
    val isAutoDetectedCountry: Boolean = true,
    val dailyRemindersEnabled: Boolean = true,
    val transactionAlertsEnabled: Boolean = true,
    val reminderHour: Int = 18,
    val autoCheckUpdates: Boolean = true,
    val dismissedUpdateVersion: String = "",
    val lastNotifiedUpdateVersion: String = "",
    val registeredPhone: String = "",
    val registeredPasswordHash: String = "",
    val userRole: String = "user", // "user" or "admin"
    val withdrawalProviderId: String = "",
    val withdrawalAccNo: String = "",
    val withdrawalAccName: String = "",
    val requireTaskForWithdraw: Boolean = false,
    val rememberMeEnabled: Boolean = false,
    val rememberedPasswordCipher: String = "",
    val passkeyRecoveryEnabled: Boolean = false,
    val tempRecoveryPasswordHash: String = "",
    val tempRecoveryPasswordExpiryMs: Long = 0L,
    val boundInviterName: String = "",
    val boundInviterPhone: String = "",
    val generatedGiftCodeForInviter: String = "",
    val inviterGiftCodeGeneratedOnce: Boolean = false,
    val inviterCodeCopyCount: Int = 0,
    val assignedUserRank: Int = 0,
    val leaderboardAnchorEpochDay: Long = 0L,
) {
    val hasRegisteredAccount: Boolean
        get() = registeredPhone.isNotBlank() && registeredPasswordHash.isNotBlank()

    val hasRegisteredWithdrawalAccount: Boolean
        get() = withdrawalProviderId.isNotBlank() && withdrawalAccNo.isNotBlank() && withdrawalAccName.isNotBlank()

    val hasBoundInviter: Boolean
        get() = boundInviterName.isNotBlank() && boundInviterPhone.isNotBlank() && generatedGiftCodeForInviter.isNotBlank()

    val hasUsedOneTimeGiftGeneration: Boolean
        get() = inviterGiftCodeGeneratedOnce || hasBoundInviter
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val COUNTRY_OVERRIDE = stringPreferencesKey("country_override_iso")
        val DAILY_REMINDERS = booleanPreferencesKey("daily_reminders_enabled")
        val TRANSACTION_ALERTS = booleanPreferencesKey("transaction_alerts_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
        val LAST_NOTIFIED_UPDATE_VERSION = stringPreferencesKey("last_notified_update_version")
        val REGISTERED_PHONE = stringPreferencesKey("registered_phone")
        val REGISTERED_PASSWORD_HASH = stringPreferencesKey("registered_password_hash")
        val USER_ROLE = stringPreferencesKey("user_role")
        val WITHDRAWAL_PROVIDER_ID = stringPreferencesKey("withdrawal_provider_id")
        val WITHDRAWAL_ACC_NO = stringPreferencesKey("withdrawal_acc_no")
        val WITHDRAWAL_ACC_NAME = stringPreferencesKey("withdrawal_acc_name")
        val REQUIRE_TASK_FOR_WITHDRAW = booleanPreferencesKey("require_task_for_withdraw")
        val REMEMBER_ME_ENABLED = booleanPreferencesKey("remember_me_enabled")
        val REMEMBERED_PASSWORD_CIPHER = stringPreferencesKey("remembered_password_cipher")
        val PASSKEY_RECOVERY_ENABLED = booleanPreferencesKey("passkey_recovery_enabled")
        val TEMP_RECOVERY_PASSWORD_HASH = stringPreferencesKey("temp_recovery_password_hash")
        val TEMP_RECOVERY_PASSWORD_EXPIRY_MS = longPreferencesKey("temp_recovery_password_expiry_ms")
        val BOUND_INVITER_NAME = stringPreferencesKey("bound_inviter_name")
        val BOUND_INVITER_PHONE = stringPreferencesKey("bound_inviter_phone")
        val GENERATED_GIFT_CODE_FOR_INVITER = stringPreferencesKey("generated_gift_code_for_inviter")
        val INVITER_GIFT_CODE_GENERATED_ONCE = booleanPreferencesKey("inviter_gift_code_generated_once")
        val INVITER_CODE_COPY_COUNT = intPreferencesKey("inviter_code_copy_count")
        val ASSIGNED_USER_RANK = intPreferencesKey("assigned_user_rank")
        val LEADERBOARD_ANCHOR_EPOCH_DAY = longPreferencesKey("leaderboard_anchor_epoch_day")
    }

    private val detectedIso: String by lazy {
        runCatching { CountryRegistry.detectDeviceCountryIso(context) }.getOrDefault("ET")
    }

    val preferencesFlow: Flow<UserPreferences> = context.goatDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
        val activeIso = detectedIso
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            countryIso = activeIso,
            isAutoDetectedCountry = true,
            dailyRemindersEnabled = prefs[Keys.DAILY_REMINDERS] ?: true,
            transactionAlertsEnabled = prefs[Keys.TRANSACTION_ALERTS] ?: true,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 18,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            dismissedUpdateVersion = prefs[Keys.DISMISSED_UPDATE_VERSION].orEmpty(),
            lastNotifiedUpdateVersion = prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION].orEmpty(),
            registeredPhone = prefs[Keys.REGISTERED_PHONE].orEmpty(),
            registeredPasswordHash = prefs[Keys.REGISTERED_PASSWORD_HASH].orEmpty(),
            userRole = "user",
            withdrawalProviderId = prefs[Keys.WITHDRAWAL_PROVIDER_ID].orEmpty(),
            withdrawalAccNo = prefs[Keys.WITHDRAWAL_ACC_NO].orEmpty(),
            withdrawalAccName = prefs[Keys.WITHDRAWAL_ACC_NAME].orEmpty(),
            requireTaskForWithdraw = prefs[Keys.REQUIRE_TASK_FOR_WITHDRAW] ?: false,
            rememberMeEnabled = prefs[Keys.REMEMBER_ME_ENABLED] ?: false,
            rememberedPasswordCipher = prefs[Keys.REMEMBERED_PASSWORD_CIPHER].orEmpty(),
            passkeyRecoveryEnabled = prefs[Keys.PASSKEY_RECOVERY_ENABLED] ?: false,
            tempRecoveryPasswordHash = prefs[Keys.TEMP_RECOVERY_PASSWORD_HASH].orEmpty(),
            tempRecoveryPasswordExpiryMs = prefs[Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS] ?: 0L,
            boundInviterName = prefs[Keys.BOUND_INVITER_NAME].orEmpty(),
            boundInviterPhone = prefs[Keys.BOUND_INVITER_PHONE].orEmpty(),
            generatedGiftCodeForInviter = prefs[Keys.GENERATED_GIFT_CODE_FOR_INVITER].orEmpty(),
            inviterGiftCodeGeneratedOnce = (prefs[Keys.INVITER_GIFT_CODE_GENERATED_ONCE] ?: false) ||
                !prefs[Keys.GENERATED_GIFT_CODE_FOR_INVITER].isNullOrBlank(),
            inviterCodeCopyCount = (prefs[Keys.INVITER_CODE_COPY_COUNT] ?: 0).coerceAtLeast(0),
            assignedUserRank = (prefs[Keys.ASSIGNED_USER_RANK] ?: 0).coerceAtLeast(0),
            leaderboardAnchorEpochDay = (prefs[Keys.LEADERBOARD_ANCHOR_EPOCH_DAY] ?: 0L).coerceAtLeast(0L),
        )
    }.catch {
        emit(UserPreferences())
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.HAPTICS] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setCountryOverride(@Suppress("UNUSED_PARAMETER") isoCode: String?) {
        // Country is strictly locked to the auto-detected device region.
        context.goatDataStore.edit { prefs ->
            prefs.remove(Keys.COUNTRY_OVERRIDE)
        }
    }

    suspend fun setDailyRemindersEnabled(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.DAILY_REMINDERS] = enabled
        }
    }

    suspend fun setTransactionAlertsEnabled(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.TRANSACTION_ALERTS] = enabled
        }
    }

    suspend fun setReminderHour(hour: Int) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.AUTO_CHECK_UPDATES] = enabled
        }
    }

    suspend fun setDismissedUpdateVersion(version: String) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_UPDATE_VERSION] = version.trim()
        }
    }

    suspend fun setLastNotifiedUpdateVersion(version: String) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_UPDATE_VERSION] = version.trim()
        }
    }

    suspend fun saveRegisteredAccount(normalizedPhone: String, passwordHash: String) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.REGISTERED_PHONE] = normalizedPhone
            prefs[Keys.REGISTERED_PASSWORD_HASH] = passwordHash
            prefs[Keys.PASSKEY_RECOVERY_ENABLED] = false
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_HASH)
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS)
            prefs.remove(Keys.WITHDRAWAL_PROVIDER_ID)
            prefs.remove(Keys.WITHDRAWAL_ACC_NO)
            prefs.remove(Keys.WITHDRAWAL_ACC_NAME)
            prefs.remove(Keys.REMEMBERED_PASSWORD_CIPHER)
            // Preserve BOUND_INVITER_* and INVITER_GIFT_CODE_GENERATED_ONCE permanently so an invited
            // user/device can generate a Gift Code for their inviter strictly ONE TIME ONLY.
        }
    }

    suspend fun saveBoundInviter(
        inviterName: String,
        inviterPhone: String,
        generatedGiftCode: String,
        assignedUserRank: Int = 0,
    ) {
        context.goatDataStore.edit { prefs ->
            val alreadyLocked = (prefs[Keys.INVITER_GIFT_CODE_GENERATED_ONCE] ?: false) ||
                !prefs[Keys.GENERATED_GIFT_CODE_FOR_INVITER].isNullOrBlank()
            if (!alreadyLocked) {
                prefs[Keys.BOUND_INVITER_NAME] = inviterName.trim()
                prefs[Keys.BOUND_INVITER_PHONE] = inviterPhone.trim()
                prefs[Keys.GENERATED_GIFT_CODE_FOR_INVITER] = generatedGiftCode.trim()
                prefs[Keys.INVITER_GIFT_CODE_GENERATED_ONCE] = true
                if (assignedUserRank > 0) {
                    prefs[Keys.ASSIGNED_USER_RANK] = assignedUserRank
                }
            }
        }
    }

    /**
     * Silently tracks how many times the inviter has copied or shared their personal Inviter Code
     * so each newly invited user is placed realistically further down after the inviter's rank.
     */
    suspend fun incrementInviterCodeCopyCount(minFloor: Int = 0) {
        context.goatDataStore.edit { prefs ->
            val current = (prefs[Keys.INVITER_CODE_COPY_COUNT] ?: 0).coerceAtLeast(minFloor.coerceAtLeast(0))
            prefs[Keys.INVITER_CODE_COPY_COUNT] = current + 1
        }
    }

    suspend fun ensureLeaderboardAnchorEpochDay(todayEpochDay: Long) {
        if (todayEpochDay <= 0L) return
        context.goatDataStore.edit { prefs ->
            val existing = prefs[Keys.LEADERBOARD_ANCHOR_EPOCH_DAY] ?: 0L
            if (existing <= 0L) {
                prefs[Keys.LEADERBOARD_ANCHOR_EPOCH_DAY] = todayEpochDay
            }
        }
    }

    suspend fun saveWithdrawalAccount(
        providerId: String,
        accountNumber: String,
        accountHolderName: String,
    ) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.WITHDRAWAL_PROVIDER_ID] = providerId.trim()
            prefs[Keys.WITHDRAWAL_ACC_NO] = accountNumber.trim()
            prefs[Keys.WITHDRAWAL_ACC_NAME] = accountHolderName.trim()
        }
    }

    suspend fun setRequireTaskForWithdraw(required: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.REQUIRE_TASK_FOR_WITHDRAW] = required
        }
    }

    suspend fun setRememberMe(enabled: Boolean, encryptedPassword: String = "") {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_ME_ENABLED] = enabled
            if (enabled && encryptedPassword.isNotBlank()) {
                prefs[Keys.REMEMBERED_PASSWORD_CIPHER] = encryptedPassword
            } else {
                prefs.remove(Keys.REMEMBERED_PASSWORD_CIPHER)
            }
        }
    }

    suspend fun setPasskeyRecoveryEnabled(enabled: Boolean) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.PASSKEY_RECOVERY_ENABLED] = enabled
            if (!enabled) {
                prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_HASH)
                prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS)
            }
        }
    }

    suspend fun saveTempRecoveryPassword(passwordHash: String, expiryMs: Long) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.TEMP_RECOVERY_PASSWORD_HASH] = passwordHash
            prefs[Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS] = expiryMs
        }
    }

    suspend fun clearTempRecoveryPassword() {
        context.goatDataStore.edit { prefs ->
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_HASH)
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS)
        }
    }

    suspend fun updatePasswordHash(newPasswordHash: String, updatedEncryptedRememberMe: String?) {
        context.goatDataStore.edit { prefs ->
            prefs[Keys.REGISTERED_PASSWORD_HASH] = newPasswordHash
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_HASH)
            prefs.remove(Keys.TEMP_RECOVERY_PASSWORD_EXPIRY_MS)
            val rememberOn = prefs[Keys.REMEMBER_ME_ENABLED] ?: false
            if (rememberOn && !updatedEncryptedRememberMe.isNullOrBlank()) {
                prefs[Keys.REMEMBERED_PASSWORD_CIPHER] = updatedEncryptedRememberMe
            } else if (!rememberOn) {
                prefs.remove(Keys.REMEMBERED_PASSWORD_CIPHER)
            }
        }
    }
}
