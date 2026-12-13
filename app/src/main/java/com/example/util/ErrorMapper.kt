package com.example.util

import androidx.annotation.StringRes
import com.example.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

object ErrorMapper {
    @StringRes
    fun toMessageRes(t: Throwable): Int {
        val root = generateSequence(t) { it.cause }
            .firstOrNull { it is FirebaseFirestoreException }
            ?: t
        return when (root) {
            is FirebaseAuthWeakPasswordException -> R.string.err_password_short
            is FirebaseAuthInvalidCredentialsException -> R.string.err_generic
            is FirebaseAuthInvalidUserException -> R.string.err_generic
            is FirebaseAuthUserCollisionException -> R.string.err_generic
            is FirebaseTooManyRequestsException -> R.string.err_server_unavailable
            is FirebaseNetworkException -> R.string.err_network
            is FirebaseFirestoreException -> when (root.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> R.string.err_permission
                FirebaseFirestoreException.Code.UNAVAILABLE -> R.string.err_server_unavailable
                else -> R.string.err_generic
            }
            else -> R.string.err_generic
        }
    }
}
