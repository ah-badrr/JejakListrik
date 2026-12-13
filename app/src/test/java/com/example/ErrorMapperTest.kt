package com.example

import com.example.util.ErrorMapper
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ErrorMapperTest {
    @Test
    fun mapsFirestoreAndNetworkErrorsToIndonesianMessages() {
        val denied = FirebaseFirestoreException(
            "denied",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        assertEquals(R.string.err_permission, ErrorMapper.toMessageRes(denied))

        val unavailable = FirebaseFirestoreException(
            "unavailable",
            FirebaseFirestoreException.Code.UNAVAILABLE
        )
        assertEquals(R.string.err_server_unavailable, ErrorMapper.toMessageRes(unavailable))

        val network = FirebaseNetworkException("offline")
        assertEquals(R.string.err_network, ErrorMapper.toMessageRes(network))

        assertEquals(R.string.err_generic, ErrorMapper.toMessageRes(IllegalStateException("boom")))
    }
}
