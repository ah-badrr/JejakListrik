package com.example

import com.example.data.repo.WriteResult
import com.example.data.repo.runWrite
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RunWriteTest {
    @Test
    fun returnsSuccessWhenBlockCompletesWithinTimeout() = runTest {
        val result = runWrite(timeoutMs = 1_000L) {
            // completes immediately
        }
        assertEquals(WriteResult.Success, result)
    }

    @Test
    fun returnsQueuedWhenBlockExceedsTimeout() = runTest {
        val result = runWrite(timeoutMs = 100L) {
            delay(5_000L)
        }
        assertEquals(WriteResult.Queued, result)
    }

    @Test(expected = CancellationException::class)
    fun rethrowsCancellationException() = runTest {
        runWrite {
            throw CancellationException("cancelled")
        }
    }

    @Test
    fun returnsFailureOnNonCancellationException() = runTest {
        val result = runWrite(path = "users/u1/devices") {
            throw IllegalStateException("write error")
        }
        assertTrue(result is WriteResult.Failure)
    }
}
