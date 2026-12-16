package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.BirrTapDatabase
import com.example.data.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * WorkManager CoroutineWorker that finalizes background processing for bank/universal transfer
 * requests and sends push notifications when Coin Exchange, Recharge, or Transfer requests are processed.
 */
class TransactionNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val txId = inputData.getInt(KEY_TX_ID, -1)
        val txType = inputData.getString(KEY_TX_TYPE).orEmpty()
        val referenceCode = inputData.getString(KEY_REFERENCE_CODE).orEmpty()
        val methodLabel = inputData.getString(KEY_METHOD_LABEL).orEmpty()
        val amountSummary = inputData.getString(KEY_AMOUNT_SUMMARY).orEmpty()
        val markCompleted = inputData.getBoolean(KEY_MARK_COMPLETED, false)

        if (txId <= 0 || txType.isBlank()) {
            return Result.success()
        }

        if (markCompleted) {
            val dao = BirrTapDatabase.getInstance(applicationContext).birrTapDao()
            dao.updateTransactionStatus(txId = txId, status = "COMPLETED")
        }

        val prefs = UserPreferencesRepository(applicationContext).preferencesFlow.first()
        if (prefs.transactionAlertsEnabled) {
            GoatNotificationHelper.showTransactionProcessed(
                context = applicationContext,
                language = prefs.language,
                txId = txId,
                txType = txType,
                referenceCode = referenceCode,
                methodLabel = methodLabel,
                amountSummary = amountSummary,
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_TX_ID = "tx_id"
        const val KEY_TX_TYPE = "tx_type"
        const val KEY_REFERENCE_CODE = "reference_code"
        const val KEY_METHOD_LABEL = "method_label"
        const val KEY_AMOUNT_SUMMARY = "amount_summary"
        const val KEY_MARK_COMPLETED = "mark_completed"
    }
}
