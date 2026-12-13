package com.example.data.repo

import androidx.annotation.StringRes
import com.example.util.ErrorMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

sealed interface WriteResult {
    data object Success : WriteResult
    data object Queued : WriteResult
    data class Failure(@StringRes val messageRes: Int) : WriteResult
}

suspend fun runWrite(
    timeoutMs: Long = 5_000L,
    path: String = "",
    operationType: OperationType = OperationType.WRITE,
    block: suspend () -> Unit
): WriteResult {
    return try {
        val completed = withTimeoutOrNull(timeoutMs) {
            block()
            true
        }
        if (completed == true) WriteResult.Success else WriteResult.Queued
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, operationType, path)
        WriteResult.Failure(ErrorMapper.toMessageRes(e))
    }
}
