package com.example.quizz_app.ui.auth

import android.app.Activity
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.Fragment
import com.example.quizz_app.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.util.concurrent.Executors

/**
 * Shared Google Sign-In (Credential Manager + legacy account picker) for [LoginFragment], [WelcomeFragment], etc.
 */
object GoogleSignInHelper {

    private const val TAG = "GoogleSignInHelper"

    fun registerLegacyLauncher(
        fragment: Fragment,
        onIdToken: (String) -> Unit
    ): ActivityResultLauncher<android.content.Intent> {
        return fragment.registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account?.idToken
                if (!idToken.isNullOrBlank()) {
                    onIdToken(idToken)
                } else {
                    Log.w(TAG, "Legacy Google Sign-In: idToken null")
                    Toast.makeText(
                        fragment.requireContext(),
                        fragment.getString(R.string.google_sign_in_no_id_token),
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: ApiException) {
                Log.w(TAG, "Legacy Google Sign-In failed", e)
                val msg = when (e.statusCode) {
                    10 -> "Google Sign-In setup: add your app’s SHA-1 in Firebase (Project settings → Android app)."
                    12501 -> "Sign-in cancelled"
                    else -> e.message ?: "Google sign-in failed (${e.statusCode})"
                }
                Toast.makeText(fragment.requireContext(), msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun launchLegacySignIn(
        fragment: Fragment,
        webClientId: String,
        legacyLauncher: ActivityResultLauncher<android.content.Intent>
    ) {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(webClientId)
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(fragment.requireActivity(), gso)
        client.signOut().addOnCompleteListener {
            legacyLauncher.launch(client.signInIntent)
        }
    }

    /**
     * Starts Credential Manager Google Sign-In; on failure falls back to legacy account picker.
     */
    fun startGoogleSignIn(
        fragment: Fragment,
        viewModel: AuthViewModel,
        legacyLauncher: ActivityResultLauncher<android.content.Intent>,
        webClientId: String
    ) {
        if (webClientId == "REPLACE_WITH_YOUR_WEB_CLIENT_ID" || webClientId.isBlank()) {
            Toast.makeText(
                fragment.requireContext(),
                "Google Sign-In not configured. Set default_web_client_id in strings.xml",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val credentialManager = CredentialManager.create(fragment.requireContext())
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val executor = Executors.newSingleThreadExecutor()

        credentialManager.getCredentialAsync(
            fragment.requireContext(),
            request,
            null,
            executor,
            object : CredentialManagerCallback<androidx.credentials.GetCredentialResponse, GetCredentialException> {
                override fun onResult(response: androidx.credentials.GetCredentialResponse) {
                    fragment.requireActivity().runOnUiThread {
                        val credential = response.credential
                        if (credential is CustomCredential) {
                            when (credential.type) {
                                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
                                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL -> {
                                    try {
                                        val googleIdTokenCredential =
                                            GoogleIdTokenCredential.createFrom(credential.data)
                                        val idToken = googleIdTokenCredential.idToken
                                        if (!idToken.isNullOrBlank()) {
                                            viewModel.signInWithGoogle(idToken)
                                        } else {
                                            Toast.makeText(
                                                fragment.requireContext(),
                                                fragment.getString(R.string.google_sign_in_no_id_token),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Parse GoogleIdTokenCredential failed", e)
                                        Toast.makeText(
                                            fragment.requireContext(),
                                            fragment.getString(R.string.google_sign_in_invalid_token),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                                else -> {
                                    Log.w(TAG, "Unexpected credential type: ${credential.type}")
                                    Toast.makeText(
                                        fragment.requireContext(),
                                        "Unexpected credential type",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        } else {
                            Log.w(TAG, "Credential is not CustomCredential: ${credential::class.java.name}")
                            Toast.makeText(
                                fragment.requireContext(),
                                "Google sign-in failed",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                override fun onError(e: GetCredentialException) {
                    fragment.requireActivity().runOnUiThread {
                        if (e is NoCredentialException) {
                            Log.i(TAG, "Credential Manager: no credential, legacy Google Sign-In", e)
                            launchLegacySignIn(fragment, webClientId, legacyLauncher)
                        } else {
                            Log.w(TAG, "Credential Manager failed", e)
                            Toast.makeText(
                                fragment.requireContext(),
                                e.message ?: "Google sign-in failed",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
        )
    }
}
