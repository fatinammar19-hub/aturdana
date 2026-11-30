package com.aturdana.app.data.repository

import android.content.Context
import com.aturdana.app.data.local.User
import com.aturdana.app.data.local.UserDao
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class AuthError {
    EMAIL_TAKEN,
    WRONG_CREDENTIALS,
    INVALID_EMAIL,
    WEAK_PASSWORD,
    NETWORK,
    TOO_MANY_REQUESTS,
    NOT_CONFIGURED,
    UNKNOWN
}

sealed interface AuthResult {
    data class Success(val userId: Long) : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}

/**
 * Autentikasi memakai Firebase Authentication (email + password). Data aplikasi tetap disimpan
 * lokal di Room; tiap akun Firebase dipetakan ke satu baris [User] lokal.
 */
class AuthRepository(private val context: Context, private val userDao: UserDao) {

    /** null bila google-services.json belum ditambahkan, supaya aplikasi tidak crash. */
    private fun firebaseAuth(): FirebaseAuth? =
        if (FirebaseApp.getApps(context).isEmpty()) null else FirebaseAuth.getInstance()

    val isFirebaseSignedIn: Boolean
        get() = firebaseAuth()?.currentUser != null

    suspend fun register(username: String, email: String, password: String): AuthResult {
        val auth = firebaseAuth() ?: return AuthResult.Failure(AuthError.NOT_CONFIGURED)
        return try {
            val user = auth.createUserWithEmailAndPassword(email, password).await().user
                ?: return AuthResult.Failure(AuthError.UNKNOWN)
            // Nama tampilan disimpan di akun Firebase; kegagalan di sini tidak membatalkan registrasi.
            try {
                user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(username).build()).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // abaikan
            }
            AuthResult.Success(upsertLocal(user.uid, username, email))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Failure(e.toAuthError())
        }
    }

    suspend fun login(email: String, password: String): AuthResult {
        val auth = firebaseAuth() ?: return AuthResult.Failure(AuthError.NOT_CONFIGURED)
        return try {
            val user = auth.signInWithEmailAndPassword(email, password).await().user
                ?: return AuthResult.Failure(AuthError.UNKNOWN)
            val username = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
            AuthResult.Success(upsertLocal(user.uid, username, email))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Failure(e.toAuthError())
        }
    }

    /** Mengirim email reset password; mengembalikan null bila berhasil. */
    suspend fun sendPasswordReset(email: String): AuthError? {
        val auth = firebaseAuth() ?: return AuthError.NOT_CONFIGURED
        return try {
            auth.sendPasswordResetEmail(email).await()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.toAuthError()
        }
    }

    fun logout() {
        firebaseAuth()?.signOut()
    }

    /** Sesi valid bila akun Firebase masih masuk dan profil lokalnya ada. */
    suspend fun isSessionValid(userId: Long): Boolean =
        isFirebaseSignedIn && withContext(Dispatchers.IO) { userDao.findById(userId) != null }

    fun observeUser(userId: Long): Flow<User?> = userDao.observeById(userId)

    /** Mengubah nama pengguna (nama tampilan Firebase + profil lokal). Email tidak dapat diubah. */
    suspend fun updateUsername(userId: Long, username: String): AuthResult {
        return try {
            firebaseAuth()?.currentUser
                ?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(username).build())
                ?.await()
            withContext(Dispatchers.IO) {
                val current = userDao.findById(userId)
                    ?: return@withContext AuthResult.Failure(AuthError.UNKNOWN)
                userDao.update(current.copy(username = username))
                AuthResult.Success(userId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Failure(e.toAuthError())
        }
    }

    /** Menghubungkan akun Firebase ke baris profil lokal (dibuat bila belum ada). */
    private suspend fun upsertLocal(uid: String, username: String, email: String): Long =
        withContext(Dispatchers.IO) {
            val normalizedEmail = email.lowercase()
            val existing = userDao.findByFirebaseUid(uid) ?: userDao.findByEmail(normalizedEmail)
            if (existing != null) {
                userDao.update(existing.copy(username = username, email = normalizedEmail, firebaseUid = uid))
                existing.id
            } else {
                userDao.insert(User(username = username, email = normalizedEmail, firebaseUid = uid))
            }
        }

    private fun Exception.toAuthError(): AuthError = when (this) {
        is FirebaseNetworkException -> AuthError.NETWORK
        is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
        is FirebaseAuthWeakPasswordException -> AuthError.WEAK_PASSWORD
        is FirebaseAuthUserCollisionException -> AuthError.EMAIL_TAKEN
        is FirebaseAuthInvalidUserException -> AuthError.WRONG_CREDENTIALS
        is FirebaseAuthInvalidCredentialsException ->
            if (errorCode == "ERROR_INVALID_EMAIL") AuthError.INVALID_EMAIL else AuthError.WRONG_CREDENTIALS
        else -> AuthError.UNKNOWN
    }
}
