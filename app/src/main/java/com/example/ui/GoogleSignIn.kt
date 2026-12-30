package com.example.ui

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** The web client of the Firebase project. It only names the project and is not a secret. */
private const val SERVER_CLIENT_ID =
    "148094263153-33tl0cbh238vk2441bgfpb1vcs39o50n.apps.googleusercontent.com"

/**
 * Shows Google's own account sheet and returns the ID token, or null when the user closes it.
 * Google accepts the app only if its package and signing key are registered in the project.
 */
suspend fun requestGoogleIdToken(context: Context): String? {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(SERVER_CLIENT_ID).build())
        .build()
    val credential = try {
        CredentialManager.create(context).getCredential(context, request).credential
    } catch (e: GetCredentialCancellationException) {
        return null
    } catch (e: GetCredentialException) {
        throw Exception("Google-ით შესვლა ვერ მოხერხდა (${e.type.substringAfterLast('.')})")
    }
    if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        throw Exception("Google-ით შესვლა ვერ მოხერხდა")
    }
    return GoogleIdTokenCredential.createFrom(credential.data).idToken
}
