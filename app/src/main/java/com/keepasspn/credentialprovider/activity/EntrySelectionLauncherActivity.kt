/*
 * Copyright 2019 Jeremy Jamet / Kunzisoft.
 * Modified by hidefbi, 2026.
 *
 * This file is part of KeePassPN.
 *
 *  KeePassPN is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  KeePassPN is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with KeePassPN.  If not, see <http://www.gnu.org/licenses/>.
 *
 */
package com.keepasspn.credentialprovider.activity

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.keepasspn.R
import com.keepasspn.activities.FileDatabaseSelectActivity
import com.keepasspn.activities.GroupActivity
import com.keepasspn.activities.legacy.DatabaseModeActivity
import com.keepasspn.credentialprovider.EntrySelectionHelper.addSearchInfo
import com.keepasspn.credentialprovider.EntrySelectionHelper.setActivityResult
import com.keepasspn.credentialprovider.TypeMode
import com.keepasspn.credentialprovider.magikeyboard.MagikeyboardService
import com.keepasspn.credentialprovider.viewmodel.CredentialLauncherViewModel
import com.keepasspn.credentialprovider.viewmodel.EntrySelectionViewModel
import com.keepasspn.database.ContextualDatabase
import com.keepasspn.model.SearchInfo
import com.keepasspn.view.toastError
import kotlinx.coroutines.launch

/**
 * Activity to search or select entry in database,
 * Commonly used with Magikeyboard
 */
class EntrySelectionLauncherActivity : DatabaseModeActivity() {

    private val entrySelectionViewModel: EntrySelectionViewModel by viewModels()

    private var mEntrySelectionActivityResultLauncher: ActivityResultLauncher<Intent>? =
        this.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            entrySelectionViewModel.manageSelectionResult(it)
        }

    /** The app that started this screen, from its referrer, when Android gives it */
    private fun referrerPackage(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) return null
        return referrer?.host
    }

    private fun showExternalRequestDialog(state: EntrySelectionViewModel.UIState.ConfirmExternalRequest) {
        val source = state.source ?: getString(R.string.external_source_unknown)
        val message = if (state.isOtp) {
            getString(R.string.external_otp_message, source)
        } else {
            getString(R.string.external_search_message, source, state.query)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.external_request_title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok) { _, _ -> entrySelectionViewModel.confirmExternalRequest() }
            .setNegativeButton(android.R.string.cancel) { _, _ -> entrySelectionViewModel.declineExternalRequest() }
            .setOnCancelListener { entrySelectionViewModel.declineExternalRequest() }
            .show()
    }

    override fun applyCustomStyle(): Boolean = false

    override fun finishActivityIfReloadRequested(): Boolean = false

    override fun manageDatabaseInfo(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Taps are dropped while another app's window covers this one (tapjacking)
        window.decorView.filterTouchesWhenObscured = true
        entrySelectionViewModel.initialize()
        entrySelectionViewModel.setExternalSource(referrerPackage())
        lifecycleScope.launch {
            // Initialize the parameters
            entrySelectionViewModel.uiState.collect { uiState ->
                when (uiState) {
                    is EntrySelectionViewModel.UIState.Loading -> {}
                    is EntrySelectionViewModel.UIState.PopulateKeyboard -> {
                        MagikeyboardService.addEntries(
                            context = this@EntrySelectionLauncherActivity,
                            entryList = uiState.entryInfoList,
                            autoSwitchKeyboard = true,
                            from = TypeMode.MAGIKEYBOARD
                        )
                    }
                    is EntrySelectionViewModel.UIState.LaunchFileDatabaseSelectForSearch -> {
                        FileDatabaseSelectActivity.launchForSearch(
                            context = this@EntrySelectionLauncherActivity,
                            searchInfo = uiState.searchInfo
                        )
                        finish()
                    }
                    is EntrySelectionViewModel.UIState.ConfirmExternalRequest -> {
                        showExternalRequestDialog(uiState)
                    }
                    is EntrySelectionViewModel.UIState.LaunchGroupActivityForSearch -> {
                        GroupActivity.launchForSearch(
                            context = this@EntrySelectionLauncherActivity,
                            database = uiState.database,
                            searchInfo = uiState.searchInfo
                        )
                        finish()
                    }
                }
            }
        }
        lifecycleScope.launch {
            // Retrieve the UI
            entrySelectionViewModel.credentialUiState.collect { uiState ->
                when (uiState) {
                    is CredentialLauncherViewModel.CredentialState.Loading -> {}
                    is CredentialLauncherViewModel.CredentialState.LaunchGroupActivityForSelection -> {
                        GroupActivity.launchForSelection(
                            context = this@EntrySelectionLauncherActivity,
                            database = uiState.database,
                            searchInfo = uiState.searchInfo,
                            typeMode = uiState.typeMode,
                            activityResultLauncher = mEntrySelectionActivityResultLauncher
                        )
                    }
                    is CredentialLauncherViewModel.CredentialState.LaunchGroupActivityForRegistration -> {
                        GroupActivity.launchForRegistration(
                            context = this@EntrySelectionLauncherActivity,
                            database = uiState.database,
                            registerInfo = uiState.registerInfo,
                            typeMode = uiState.typeMode,
                            activityResultLauncher = null // Null to not get any callback
                        )
                        finish()
                    }
                    is CredentialLauncherViewModel.CredentialState.LaunchFileDatabaseSelectActivityForSelection -> {
                        FileDatabaseSelectActivity.launchForSelection(
                            context = this@EntrySelectionLauncherActivity,
                            searchInfo = uiState.searchInfo,
                            typeMode = uiState.typeMode,
                            activityResultLauncher = mEntrySelectionActivityResultLauncher
                        )
                    }
                    is CredentialLauncherViewModel.CredentialState.LaunchFileDatabaseSelectActivityForRegistration -> {
                        FileDatabaseSelectActivity.launchForRegistration(
                            context = this@EntrySelectionLauncherActivity,
                            registerInfo = uiState.registerInfo,
                            typeMode = uiState.typeMode,
                            activityResultLauncher = null // Null to not get any callback
                        )
                        finish()
                    }
                    is CredentialLauncherViewModel.CredentialState.SetActivityResult -> {
                        setActivityResult(
                            lockDatabase = uiState.lockDatabase,
                            resultCode = uiState.resultCode,
                            data = uiState.data
                        )
                    }
                    is CredentialLauncherViewModel.CredentialState.ShowError -> {
                        toastError(uiState.error)
                        entrySelectionViewModel.cancelResult()
                    }
                }
            }
        }
    }

    override fun onUnknownDatabaseRetrieved(database: ContextualDatabase?) {
        super.onUnknownDatabaseRetrieved(database)
        entrySelectionViewModel.launchActionIfNeeded(intent, mSpecialMode, database)
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    companion object {

        fun launch(
            context: Context,
            searchInfo: SearchInfo? = null
        ) {
            context.startActivity(Intent(
                context,
                EntrySelectionLauncherActivity::class.java
            ).apply {
                addSearchInfo(searchInfo)
                // New task needed because don't launch from an Activity context
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
    }
}
