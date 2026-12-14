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
package com.keepasspn.credentialprovider.autofill

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.assist.AssistStructure
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.BlendMode
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.service.autofill.Dataset
import android.service.autofill.Field
import android.service.autofill.FillResponse
import android.service.autofill.InlinePresentation
import android.service.autofill.Presentations
import com.keepasspn.utils.NoOpLog
import android.view.autofill.AutofillId
import android.view.autofill.AutofillManager
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.v1.InlineSuggestionUi
import com.keepasspn.R
import com.keepasspn.activities.stylish.Stylish
import com.keepasspn.credentialprovider.EntrySelectionHelper.buildIcon
import com.keepasspn.credentialprovider.activity.AutofillLauncherActivity
import com.keepasspn.database.ContextualDatabase
import com.keepasspn.database.element.icon.IconImage
import com.keepasspn.model.EntryInfo
import com.keepasspn.model.OtpModel
import com.keepasspn.otp.OtpType
import com.keepasspn.model.SearchInfo
import com.keepasspn.settings.AutofillSettingsActivity
import com.keepasspn.settings.PreferencesUtil
import com.keepasspn.utils.AppUtil
import com.keepasspn.utils.AppUtil.randomRequestCode
import com.keepasspn.utils.getParcelableCompat
import com.keepasspn.utils.getParcelableExtraCompat
import java.io.IOException
import java.util.Locale
import kotlin.math.min


object AutofillHelper {

    private const val EXTRA_BASE_STRUCTURE = "com.keepasspn.autofill.BASE_STRUCTURE"
    private const val EXTRA_INLINE_SUGGESTIONS_REQUEST = "com.keepasspn.autofill.INLINE_SUGGESTIONS_REQUEST"

    fun Intent.addAutofillComponent(autofillComponent: AutofillComponent?): Intent {
        autofillComponent?.let {
            this.putExtra(EXTRA_BASE_STRUCTURE, autofillComponent.assistStructure)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                autofillComponent.compatInlineSuggestionsRequest?.let {
                    this.putExtra(EXTRA_INLINE_SUGGESTIONS_REQUEST, it)
                }
            }
        }
        return this
    }

    fun Intent.retrieveAutofillComponent(): AutofillComponent? {
        this.getParcelableExtraCompat<AssistStructure>(EXTRA_BASE_STRUCTURE)?.let { assistStructure ->
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                AutofillComponent(
                    assistStructure,
                    this.getParcelableExtraCompat(EXTRA_INLINE_SUGGESTIONS_REQUEST))
            } else {
                AutofillComponent(assistStructure, null)
            }
        }
        return null
    }

    fun Bundle.addAutofillComponent(autofillComponent: AutofillComponent?): Bundle {
        autofillComponent?.let {
            this.putParcelable(EXTRA_BASE_STRUCTURE, autofillComponent.assistStructure)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                autofillComponent.compatInlineSuggestionsRequest?.let {
                    this.putParcelable(EXTRA_INLINE_SUGGESTIONS_REQUEST, it)
                }
            }
        }
        return this
    }

    fun Bundle.retrieveAutofillComponent(): AutofillComponent? {
        this.getParcelableCompat<AssistStructure>(EXTRA_BASE_STRUCTURE)?.let { assistStructure ->
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                AutofillComponent(
                    assistStructure,
                    this.getParcelableCompat(EXTRA_INLINE_SUGGESTIONS_REQUEST)
                )
            } else {
                AutofillComponent(assistStructure, null)
            }
        }
        return null
    }

    private fun makeEntryTitle(entryInfo: EntryInfo): String {
        if (entryInfo.title.isNotEmpty() && entryInfo.username.isNotEmpty())
            return String.format(Locale.ROOT, "%s (%s)", entryInfo.title, entryInfo.username)
        if (entryInfo.title.isNotEmpty())
            return entryInfo.title
        if (entryInfo.url.isNotEmpty())
            return entryInfo.url
        if (entryInfo.username.isNotEmpty())
            return entryInfo.username
        return ""
    }

    private fun newRemoteViews(context: Context,
                               database: ContextualDatabase,
                               remoteViewsText: String,
                               remoteViewsIcon: IconImage? = null): RemoteViews {
        val remoteViews = RemoteViews(context.packageName, R.layout.item_autofill_entry)
        remoteViews.setTextViewText(R.id.autofill_entry_text, remoteViewsText)
        remoteViews.setInt(R.id.autofill_entry_root, "setBackgroundColor",
                Stylish.colorOf(context, R.attr.colorSurfaceContainerHigh))
        remoteViews.setTextColor(R.id.autofill_entry_text, Stylish.colorOf(context, R.attr.colorOnSurface))
        if (remoteViewsIcon != null) {
            try {
                database.iconDrawableFactory.getBitmapFromIcon(context,
                        remoteViewsIcon, Stylish.colorOf(context, R.attr.colorPrimary))?.let { bitmap ->
                    remoteViews.setImageViewBitmap(R.id.autofill_entry_icon, bitmap)
                }
            } catch (e: Exception) {
                NoOpLog.e(RemoteViews::class.java.name, "Unable to assign icon in remote view", e)
            }
        }
        return remoteViews
    }

    private fun Dataset.Builder.addValueToDatasetBuilder(
        id: AutofillId,
        autofillValue: AutofillValue?
    ): Dataset.Builder {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setField(
                id, autofillValue?.let {
                    Field.Builder()
                        .setValue(it)
                        .build()
                }
            )
        } else {
            @Suppress("DEPRECATION")
            setValue(id, autofillValue)
        }
        return this
    }

    private fun newDatasetBuilder(
        context: Context,
        database: ContextualDatabase,
        entryInfo: EntryInfo,
        inlinePresentation: InlinePresentation?
    ): Dataset.Builder {
        val remoteViews: RemoteViews = newRemoteViews(context, database, makeEntryTitle(entryInfo), entryInfo.icon)

        val datasetBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Dataset.Builder(Presentations.Builder()
                .apply {
                    inlinePresentation?.let {
                        setInlinePresentation(inlinePresentation)
                    }
                }
                .setDialogPresentation(remoteViews)
                .setMenuPresentation(remoteViews)
                .build())
        } else {
            @Suppress("DEPRECATION")
            Dataset.Builder(remoteViews).apply {
                inlinePresentation?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        setInlinePresentation(inlinePresentation)
                    }
                }
            }
        }

        datasetBuilder.setId(entryInfo.nodeId.toString())
        return datasetBuilder
    }

    private fun buildDatasetForEntry(
        context: Context,
        database: ContextualDatabase,
        entryInfo: EntryInfo,
        struct: StructureParser.Result,
        inlinePresentation: InlinePresentation?
    ): Dataset {
        val datasetBuilder = newDatasetBuilder(context, database, entryInfo, inlinePresentation)

        struct.usernameId?.let { usernameId ->
            datasetBuilder.addValueToDatasetBuilder(
                usernameId,
                AutofillValue.forText(entryInfo.username)
            )
        }
        struct.passwordId?.let { passwordId ->
            datasetBuilder.addValueToDatasetBuilder(
                passwordId,
                AutofillValue.forText(String(entryInfo.password))
            )
        }

        // Credit Card
        val creditCard = entryInfo.creditCard
        struct.creditCardHolderId?.let { ccNameId ->
            datasetBuilder.addValueToDatasetBuilder(
                ccNameId,
                AutofillValue.forText(creditCard?.cardholder)
            )
        }
        struct.creditCardNumberId?.let { ccnId ->
            datasetBuilder.addValueToDatasetBuilder(
                ccnId,
                AutofillValue.forText(creditCard?.number?.let { String(it) })
            )
        }
        struct.cardVerificationValueId?.let { ccnId ->
            datasetBuilder.addValueToDatasetBuilder(
                ccnId,
                AutofillValue.forText(creditCard?.cvv?.let { String(it) })
            )
        }

        if (entryInfo.expires) {
            val expiration = entryInfo.expiryTime
            val year = expiration.getYear()
            val month = expiration.getMonth()
            val monthString = month.toString().padStart(2, '0')
            val day = expiration.getDay()
            val dayString = day.toString().padEnd(2, '0')

            struct.creditCardExpirationDateId?.let {
                if (struct.isWebView) {
                    // set date string as defined in https://html.spec.whatwg.org
                    datasetBuilder.addValueToDatasetBuilder(
                        it,
                        AutofillValue.forText("$year\u002D$monthString")
                    )
                } else {
                    datasetBuilder.addValueToDatasetBuilder(
                        it,
                        AutofillValue.forDate(entryInfo.expiryTime.toMilliseconds())
                    )
                }
            }
            struct.creditCardExpirationYearId?.let {
                var autofillValue: AutofillValue? = null

                struct.creditCardExpirationYearOptions?.let { options ->
                    var yearIndex = options.indexOf(year.toString().substring(0, 2))

                    if (yearIndex == -1) {
                        yearIndex = options.indexOf(year.toString())
                    }
                    if (yearIndex != -1) {
                        autofillValue = AutofillValue.forList(yearIndex)
                        datasetBuilder.addValueToDatasetBuilder(
                            it,
                            autofillValue
                        )
                    }
                }

                if (autofillValue == null) {
                    datasetBuilder.addValueToDatasetBuilder(
                        it,
                        AutofillValue.forText(year.toString())
                    )
                }
            }
            struct.creditCardExpirationMonthId?.let {
                if (struct.isWebView) {
                    datasetBuilder.addValueToDatasetBuilder(
                        it,
                        AutofillValue.forText(monthString)
                    )
                } else {
                    if (struct.creditCardExpirationMonthOptions != null) {
                        // index starts at 0
                        datasetBuilder.addValueToDatasetBuilder(
                            it,
                            AutofillValue.forList(month - 1)
                        )
                    } else {
                        datasetBuilder.addValueToDatasetBuilder(
                            it,
                            AutofillValue.forText(monthString)
                        )
                    }
                }
            }
            struct.creditCardExpirationDayId?.let {
                if (struct.isWebView) {
                    datasetBuilder.addValueToDatasetBuilder(
                        it,
                        AutofillValue.forText(dayString)
                    )
                } else {
                    if (struct.creditCardExpirationDayOptions != null) {
                        datasetBuilder.addValueToDatasetBuilder(
                            it,
                            AutofillValue.forList(day - 1)
                        )
                    } else {
                        datasetBuilder.addValueToDatasetBuilder(
                            it,
                            AutofillValue.forText(dayString)
                        )
                    }
                }
            }
        }

        // OTP
        struct.otpTokenId?.let { otpTokenId ->
            entryInfo.getOtpToken()?.let {
                datasetBuilder.addValueToDatasetBuilder(
                    otpTokenId,
                    AutofillValue.forText(String(it))
                )
            }
        }

        val dataset = datasetBuilder.build()
        return dataset
    }

    /**
     * Returns the TOTP to copy when the entry is autofilled, or null when the feature
     * is disabled or the entry has no TOTP.
     */
    private fun totpToCopyOnAutofill(context: Context, entryInfo: EntryInfo): OtpModel? {
        if (!PreferencesUtil.isAutofillCopyTotpEnable(context)) return null
        return entryInfo.otpModel?.takeIf { it.type == OtpType.TOTP }
    }

    private fun buildTotpCopyDataset(
        context: Context,
        database: ContextualDatabase,
        entryInfo: EntryInfo,
        struct: StructureParser.Result,
        inlinePresentation: InlinePresentation?,
        otpModel: OtpModel,
        filledDataset: Dataset
    ): Dataset {
        val copyIntent = Intent(context, AutofillTotpCopyActivity::class.java)
            .putExtra(AutofillTotpCopyActivity.EXTRA_OTP_MODEL, otpModel)
            .putExtra(AutofillTotpCopyActivity.EXTRA_FILLED_DATASET, filledDataset)
        val pendingIntent = PendingIntent.getActivity(
            context,
            randomRequestCode(),
            copyIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        return buildAuthDatasetForEntry(
            context = context,
            database = database,
            entryInfo = entryInfo,
            struct = struct,
            inlinePresentation = inlinePresentation,
            authIntentSender = pendingIntent.intentSender
        )
    }

    private fun buildAuthDatasetForEntry(
        context: Context,
        database: ContextualDatabase,
        entryInfo: EntryInfo,
        struct: StructureParser.Result,
        inlinePresentation: InlinePresentation?,
        authIntentSender: IntentSender
    ): Dataset {
        val datasetBuilder = newDatasetBuilder(context, database, entryInfo, inlinePresentation)
        struct.allAutofillIds().forEach { id ->
            datasetBuilder.addValueToDatasetBuilder(id, null)
        }
        datasetBuilder.setAuthentication(authIntentSender)
        return datasetBuilder.build()
    }

    @SuppressLint("RestrictedApi")
    @RequiresApi(Build.VERSION_CODES.R)
    private fun buildInlinePresentationForEntry(
        context: Context,
        database: ContextualDatabase,
        compatInlineSuggestionsRequest: CompatInlineSuggestionsRequest,
        positionItem: Int,
        entryInfo: EntryInfo
    ): InlinePresentation? {
        compatInlineSuggestionsRequest.inlineSuggestionsRequest?.let { inlineSuggestionsRequest ->
            val inlinePresentationSpecs = inlineSuggestionsRequest.inlinePresentationSpecs
            val maxSuggestion = inlineSuggestionsRequest.maxSuggestionCount

            if (positionItem <= maxSuggestion - 1) {

                // If positionItem is larger than the number of specs in the list, then
                // the last spec is used for the remainder of the suggestions
                val inlinePresentationSpec = inlinePresentationSpecs[min(positionItem, inlinePresentationSpecs.size - 1)]

                // Make sure that the IME spec claims support for v1 UI template.
                val imeStyle = inlinePresentationSpec.style
                if (!UiVersions.getVersions(imeStyle).contains(UiVersions.INLINE_UI_VERSION_1))
                    return null

                // Build the content for IME UI
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    randomRequestCode(),
                    Intent(context, AutofillSettingsActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
                return InlinePresentation(
                    InlineSuggestionUi.newContentBuilder(pendingIntent).apply {
                        setContentDescription(context.getString(R.string.autofill_sign_in_prompt))
                        setTitle(entryInfo.title)
                        setSubtitle(entryInfo.username)
                        setStartIcon(
                            Icon.createWithResource(context, R.mipmap.ic_launcher_round).apply {
                                setTintBlendMode(BlendMode.DST)
                            })
                        entryInfo.buildIcon(context, database)?.let { icon ->
                            setEndIcon(icon.apply {
                                setTintBlendMode(BlendMode.DST)
                            })
                        }
                    }.build().slice, inlinePresentationSpec, false
                )
            }
        }
        return null
    }

    @RequiresApi(Build.VERSION_CODES.R)
    @SuppressLint("RestrictedApi")
    private fun buildInlinePresentationForManualSelection(
        context: Context,
        inlinePresentationSpec: InlinePresentationSpec,
        pendingIntent: PendingIntent
    ): InlinePresentation? {
        // Make sure that the IME spec claims support for v1 UI template.
        val imeStyle = inlinePresentationSpec.style
        if (!UiVersions.getVersions(imeStyle).contains(UiVersions.INLINE_UI_VERSION_1))
            return null

        // Build the content for IME UI
        return InlinePresentation(
                InlineSuggestionUi.newContentBuilder(pendingIntent).apply {
                    setContentDescription(context.getString(R.string.autofill_sign_in_prompt))
                    setTitle(context.getString(R.string.autofill_select_entry))
                    setStartIcon(Icon.createWithResource(context, R.drawable.ic_arrow_right_green_24dp).apply {
                        setTintBlendMode(BlendMode.DST)
                    })
                }.build().slice, inlinePresentationSpec, false)
    }

    fun buildResponse(
        context: Context,
        database: ContextualDatabase,
        entriesInfo: List<EntryInfo>,
        parseResult: StructureParser.Result,
        autofillComponent: AutofillComponent
    ): FillResponse? {
        val responseBuilder = FillResponse.Builder()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val packageName = context.packageName
            val primary = Stylish.colorOf(context, R.attr.colorPrimary)
            val onPrimary = Stylish.colorOf(context, R.attr.colorOnPrimary)
            parseResult.webDomain?.let { webDomain ->
                responseBuilder.setHeader(RemoteViews(packageName, R.layout.item_autofill_web_domain).apply {
                    setTextViewText(R.id.autofill_web_domain_text, webDomain)
                    setInt(R.id.autofill_web_domain_root, "setBackgroundColor", primary)
                    setTextColor(R.id.autofill_web_domain_text, onPrimary)
                })
            } ?: kotlin.run {
                parseResult.applicationId?.let { applicationId ->
                    responseBuilder.setHeader(RemoteViews(packageName, R.layout.item_autofill_app_id).apply {
                        setTextViewText(R.id.autofill_app_id_text, applicationId)
                        setInt(R.id.autofill_app_id_root, "setBackgroundColor", primary)
                        setTextColor(R.id.autofill_app_id_text, onPrimary)
                    })
                }
            }
        }

        // Add inline suggestion for new IME and dataset
        var numberInlineSuggestions = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            autofillComponent.compatInlineSuggestionsRequest
                ?.inlineSuggestionsRequest?.let { inlineSuggestionsRequest ->
                numberInlineSuggestions = minOf(inlineSuggestionsRequest.maxSuggestionCount, entriesInfo.size)
                if (PreferencesUtil.isAutofillManualSelectionEnable(context)) {
                    if (entriesInfo.size >= inlineSuggestionsRequest.maxSuggestionCount) {
                        --numberInlineSuggestions
                    }
                }
            }
        }

        entriesInfo.forEachIndexed { _, entry ->
            try {
                // Build inline presentation for compatible keyboard
                var inlinePresentation: InlinePresentation? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    && numberInlineSuggestions > 0
                    && autofillComponent.compatInlineSuggestionsRequest != null) {
                    inlinePresentation = buildInlinePresentationForEntry(
                        context,
                        database,
                        autofillComponent.compatInlineSuggestionsRequest,
                        numberInlineSuggestions--,
                        entry
                    )
                }
                val filledDataset = buildDatasetForEntry(
                    context = context,
                    database = database,
                    entryInfo = entry,
                    struct = parseResult,
                    inlinePresentation = inlinePresentation
                )
                val totpToCopy = totpToCopyOnAutofill(context, entry)
                responseBuilder.addDataset(
                    if (totpToCopy != null) {
                        buildTotpCopyDataset(
                            context = context,
                            database = database,
                            entryInfo = entry,
                            struct = parseResult,
                            inlinePresentation = inlinePresentation,
                            otpModel = totpToCopy,
                            filledDataset = filledDataset
                        )
                    } else {
                        filledDataset
                    }
                )
            } catch (e: Exception) {
                NoOpLog.e(TAG, "Unable to add dataset", e)
            }
        }

        // Add a new dataset for manual selection, only when there is an entry to suggest
        if (entriesInfo.isNotEmpty() && PreferencesUtil.isAutofillManualSelectionEnable(context)) {
            val searchInfo = SearchInfo().apply {
                applicationId = parseResult.applicationId
                webDomain = parseResult.webDomain
                webScheme = parseResult.webScheme
                manualSelection = true
            }
            val manualSelectionView = RemoteViews(
                context.packageName,
                R.layout.item_autofill_select_entry
            )
            AutofillLauncherActivity.getPendingIntentForSelection(
                context,
                searchInfo,
                autofillComponent
            )?.let { pendingIntent ->

                var inlinePresentation: InlinePresentation? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    autofillComponent.compatInlineSuggestionsRequest
                        ?.inlineSuggestionsRequest?.let { inlineSuggestionsRequest ->
                            val inlinePresentationSpec =
                                inlineSuggestionsRequest.inlinePresentationSpecs[0]
                            inlinePresentation = buildInlinePresentationForManualSelection(
                                context,
                                inlinePresentationSpec,
                                pendingIntent
                            )
                        }
                }

                val datasetBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Dataset.Builder(Presentations.Builder()
                        .apply {
                            inlinePresentation?.let {
                                setInlinePresentation(it)
                            }
                        }
                        .setDialogPresentation(manualSelectionView)
                        .setMenuPresentation(manualSelectionView)
                        .build())
                } else {
                    @Suppress("DEPRECATION")
                    Dataset.Builder(manualSelectionView).apply {
                        inlinePresentation?.let {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                setInlinePresentation(it)
                            }
                        }
                    }
                }

                parseResult.allAutofillIds().let { autofillIds ->
                    autofillIds.forEach { id ->
                        datasetBuilder.addValueToDatasetBuilder(id, null)
                        datasetBuilder.setAuthentication(pendingIntent.intentSender)
                    }
                    val dataset = datasetBuilder.build()
                    responseBuilder.addDataset(dataset)
                }
            }
        }

        return try {
            responseBuilder.build()
        } catch (e: Exception) {
            NoOpLog.e(TAG, "Unable to create Autofill response", e)
            null
        }
    }

    fun buildResponse(
        context: Context,
        autofillComponent: AutofillComponent,
        database: ContextualDatabase,
        entriesInfo: List<EntryInfo>,
        onIntentCreated: (Intent) -> Unit
    ) {
        if (entriesInfo.isEmpty()) {
            throw IOException("No entries found")
        } else {
            StructureParser(
                structure = autofillComponent.assistStructure,
                trustedBrowserPackages = { AppUtil.trustedBrowserPackages(context) }
            ).parseOrNull()?.let { result ->
                // New Response
                onIntentCreated(Intent().putExtra(
                    AutofillManager.EXTRA_AUTHENTICATION_RESULT,
                    buildResponse(
                        context = context,
                        database = database,
                        entriesInfo = entriesInfo,
                        parseResult = result,
                        autofillComponent = autofillComponent
                    )
                ))
            } ?: throw IOException("Unable to parse the structure")
        }
    }

    private val TAG = AutofillHelper::class.java.name
}
