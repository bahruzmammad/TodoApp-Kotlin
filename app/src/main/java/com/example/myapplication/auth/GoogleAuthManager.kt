package com.example.myapplication.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.myapplication.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

data class GoogleSignInPayload(
    val idToken: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?
)

object GoogleAuthManager {
    suspend fun signIn(context: Context): Result<GoogleSignInPayload> {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        if (webClientId.isEmpty()) {
            return Result.failure(
                IllegalStateException("Google Sign-In requires GOOGLE_WEB_CLIENT_ID in local.properties.")
            )
        }

        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = context
            )

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                Result.success(
                    GoogleSignInPayload(
                        idToken = googleCredential.idToken,
                        email = googleCredential.id,
                        displayName = googleCredential.displayName ?: googleCredential.id.substringBefore("@"),
                        avatarUrl = googleCredential.profilePictureUri?.toString()
                    )
                )
            } else {
                Result.failure(IllegalStateException("Unsupported credential type returned."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Sign-in cancelled."))
        } catch (_: NoCredentialException) {
            Result.failure(IllegalStateException("No Google account available on this device."))
        } catch (e: GoogleIdTokenParsingException) {
            Result.failure(IllegalStateException("Failed to parse Google ID token: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Sign-In failed."))
        }
    }

    suspend fun clearCredentials(context: Context) {
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }
}
