package com.example.quizz_app.ui.settings

import android.content.Intent
import android.util.Log
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.content.res.AppCompatResources
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.quizz_app.MainActivity
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.remote.UpdateProfileRequest
import com.example.quizz_app.R
import com.example.quizz_app.utils.ApiErrorMessages
import com.example.quizz_app.utils.AppLocaleHelper
import com.example.quizz_app.utils.SessionManager
import com.example.quizz_app.utils.settingsMaterialDialogBuilder
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import android.graphics.drawable.Drawable
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsFragment : Fragment() {

    private lateinit var session: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())

        setupProfile(view)
        setupLanguage(view)
        setupAppearance(view)
        setupAppInfo(view)
        setupLegal(view)
        setupAccountActions(view)
    }

    private fun setupProfile(view: View) {
        val user = FirebaseAuth.getInstance().currentUser
        val tvDisplayName = view.findViewById<TextView>(R.id.tvDisplayName)
        val tvEmail = view.findViewById<TextView>(R.id.tvEmail)
        val tvAvatarLetter = view.findViewById<TextView>(R.id.tvAvatarLetter)
        val cardProfile = view.findViewById<CardView>(R.id.cardProfile)

        fun updateProfileUI() {
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (currentUser != null) {
                val name = currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.profile_quizzer)
                val email = currentUser.email ?: ""
                tvDisplayName.text = name
                tvEmail.text = email
                tvAvatarLetter.text = name.firstOrNull()?.uppercaseChar()?.toString()
                    ?: email.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            } else {
                tvDisplayName.text = getString(R.string.profile_guest)
                tvEmail.text = ""
                tvAvatarLetter.text = "?"
            }
        }

        updateProfileUI()

        cardProfile.setOnClickListener {
            showEditNameDialog { updateProfileUI() }
        }
    }

    private fun iconTinted(drawableRes: Int, colorRes: Int): Drawable? {
        val base = AppCompatResources.getDrawable(requireContext(), drawableRes)?.mutate() ?: return null
        base.setTint(ContextCompat.getColor(requireContext(), colorRes))
        return base
    }

    private fun showEditNameDialog(onSuccess: () -> Unit) {
        val user = FirebaseAuth.getInstance().currentUser ?: return

        val dialogView = layoutInflater.inflate(R.layout.dialog_edit_display_name, null)
        val editText = dialogView.findViewById<TextInputEditText>(R.id.editDisplayName)
        editText.setText(user.displayName ?: "")

        settingsMaterialDialogBuilder()
            .setTitle(R.string.dialog_title_edit_display_name)
            .setIcon(R.drawable.ic_dialog_edit)
            .setView(dialogView)
            .setNegativeButton(R.string.dialog_action_cancel, null)
            .setPositiveButton(R.string.dialog_action_save) { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty()) {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(newName)
                        .build()

                    user.updateProfile(profileUpdates)
                        .addOnSuccessListener {
                            lifecycleScope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        RetrofitClient.create(requireContext())
                                            .updateProfile(UpdateProfileRequest(newName))
                                    }
                                    Toast.makeText(
                                        context,
                                        R.string.toast_name_updated,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onSuccess()
                                } catch (e: Exception) {
                                    Log.e("Settings", "PATCH /me failed", e)
                                    val msg = ApiErrorMessages.profileSaveFailed(requireContext(), e)
                                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    onSuccess()
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(
                                context,
                                getString(R.string.toast_failed_generic, e.message ?: ""),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }
            .show()
    }

    private fun setupLanguage(view: View) {
        val spinner = view.findViewById<Spinner>(R.id.spinnerLanguage)
        val names = resources.getStringArray(R.array.language_names)
        val tags = AppLocaleHelper.supportedTags
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        val current = session.getAppLanguage()
        val idx = tags.indexOf(current).takeIf { it >= 0 } ?: 0
        spinner.setSelection(idx, false)
        spinner.post {
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                    val tag = tags[position]
                    if (tag == session.getAppLanguage()) return
                    AppLocaleHelper.setLocale(requireContext(), tag)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
    }

    private fun setupAppearance(view: View) {
        val spinner = view.findViewById<Spinner>(R.id.spinnerTheme)
        val modes = listOf("light", "dark", "system")
        val names = resources.getStringArray(R.array.theme_mode_names)

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, names)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter

        val current = session.getThemeMode()
        val idx = modes.indexOf(current).takeIf { it >= 0 } ?: 2
        spinner.setSelection(idx, false)

        spinner.post {
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                    val mode = modes[position]
                    if (mode == session.getThemeMode()) return
                    session.setThemeMode(mode)
                    AppCompatDelegate.setDefaultNightMode(
                        when (mode) {
                            "dark"  -> AppCompatDelegate.MODE_NIGHT_YES
                            "light" -> AppCompatDelegate.MODE_NIGHT_NO
                            else    -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                        }
                    )
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
    }

    private fun setupAppInfo(view: View) {
        val tvAppVersion = view.findViewById<TextView>(R.id.tvAppVersion)
        try {
            val versionName = requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0).versionName
            tvAppVersion.text = versionName
        } catch (e: Exception) {
            tvAppVersion.text = "1.0.0"
        }

        view.findViewById<LinearLayout>(R.id.btnRateApp).setOnClickListener {
            openPlayStore()
        }

        view.findViewById<LinearLayout>(R.id.btnShareApp).setOnClickListener {
            shareApp()
        }
    }

    private fun openPlayStore() {
        val packageName = requireContext().packageName
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
        } catch (e: Exception) {
            startActivity(Intent(Intent.ACTION_VIEW, 
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
    }

    private fun shareApp() {
        val packageName = requireContext().packageName
        val shareText = getString(R.string.share_app_message, packageName)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_app_subject))
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_app_chooser_title)))
    }

    private fun setupLegal(view: View) {
        view.findViewById<LinearLayout>(R.id.btnPrivacyPolicy).setOnClickListener {
            findNavController().navigate(R.id.action_settingsFragment_to_privacyPolicyFragment)
        }

        view.findViewById<LinearLayout>(R.id.btnTermsOfService).setOnClickListener {
            openUrl("https://quizly.app/terms")
        }

        view.findViewById<LinearLayout>(R.id.btnContactSupport).setOnClickListener {
            sendSupportEmail()
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(context, R.string.toast_could_not_open_link, Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendSupportEmail() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:support@quizly.app")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.support_email_subject))
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, R.string.toast_no_email_app, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupAccountActions(view: View) {
        view.findViewById<MaterialButton>(R.id.btnLogout).setOnClickListener {
            settingsMaterialDialogBuilder()
                .setTitle(R.string.dialog_title_log_out)
                .setMessage(R.string.dialog_message_log_out)
                .setIcon(R.drawable.ic_dialog_logout)
                .setNegativeButton(R.string.dialog_action_cancel, null)
                .setPositiveButton(R.string.dialog_action_log_out) { _, _ ->
                    logout()
                }
                .show()
        }

        view.findViewById<MaterialButton>(R.id.btnDeleteAccount).setOnClickListener {
            showDeleteAccountDialog()
        }
    }

    private fun logout() {
        FirebaseAuth.getInstance().signOut()
        session.clearSession()
        navigateToLogin()
    }

    private fun showDeleteAccountDialog() {
        settingsMaterialDialogBuilder()
            .setTitle(R.string.dialog_title_delete_account)
            .setMessage(R.string.dialog_message_delete_account)
            .setIcon(iconTinted(R.drawable.ic_dialog_delete, R.color.error))
            .setNegativeButton(R.string.dialog_action_cancel, null)
            .setPositiveButton(R.string.dialog_action_delete) { _, _ ->
                showFinalDeleteConfirmation()
            }
            .show()
    }

    private fun showFinalDeleteConfirmation() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_confirm_delete_account, null)
        val editText = dialogView.findViewById<TextInputEditText>(R.id.editConfirmDelete)
        settingsMaterialDialogBuilder()
            .setTitle(R.string.dialog_title_confirm_deletion)
            .setMessage(R.string.dialog_message_confirm_deletion)
            .setIcon(iconTinted(R.drawable.ic_dialog_delete, R.color.error))
            .setView(dialogView)
            .setNegativeButton(R.string.dialog_action_cancel, null)
            .setPositiveButton(R.string.dialog_action_confirm) { _, _ ->
                if (editText.text.toString().uppercase() == "DELETE") {
                    deleteAccount()
                } else {
                    Toast.makeText(context, R.string.toast_type_delete_confirm, Toast.LENGTH_SHORT)
                        .show()
                }
            }
            .show()
    }

    private fun deleteAccount() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(context, R.string.toast_no_user_logged_in, Toast.LENGTH_SHORT).show()
            return
        }

        user.delete()
            .addOnSuccessListener {
                Toast.makeText(context, R.string.toast_account_deleted, Toast.LENGTH_SHORT).show()
                session.clearSession()
                navigateToLogin()
            }
            .addOnFailureListener { e ->
                if (e.message?.contains("recent") == true) {
                    Toast.makeText(context, R.string.toast_reauth_before_delete, Toast.LENGTH_LONG)
                        .show()
                } else {
                    Toast.makeText(
                        context,
                        getString(R.string.toast_delete_account_failed, e.message ?: ""),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun navigateToLogin() {
        startActivity(Intent(requireContext(), MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        requireActivity().finish()
    }
}
