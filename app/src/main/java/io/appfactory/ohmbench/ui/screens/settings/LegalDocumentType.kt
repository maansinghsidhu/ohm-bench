package io.appfactory.ohmbench.ui.screens.settings

import androidx.annotation.StringRes
import io.appfactory.ohmbench.R

enum class LegalDocumentType(val title: String) {
    PRIVACY_POLICY("Privacy Policy"),
    TERMS_OF_SERVICE("Terms of Service"),
    OPEN_SOURCE_LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY_POLICY -> R.string.legal_privacy_policy
                TERMS_OF_SERVICE -> R.string.legal_terms_of_service
                OPEN_SOURCE_LICENSES -> R.string.legal_open_source_licenses
            }
}
