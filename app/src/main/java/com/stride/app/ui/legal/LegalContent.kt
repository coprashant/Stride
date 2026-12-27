package com.stride.app.ui.legal

import androidx.annotation.StringRes
import com.stride.app.R

enum class LegalKind { PRIVACY, TERMS, DISCLAIMER, CREDITS }

data class LegalSection(@StringRes val heading: Int, @StringRes val body: Int)

data class LegalDocument(@StringRes val title: Int, val sections: List<LegalSection>)

// The wording lives in string resources so it is translated like the rest of the app
fun legalDocument(kind: LegalKind): LegalDocument = when (kind) {
        LegalKind.PRIVACY -> LegalDocument(
            title = R.string.legal_privacy_title,
            sections = listOf(
            LegalSection(R.string.legal_privacy_1_h, R.string.legal_privacy_1_b),
            LegalSection(R.string.legal_privacy_2_h, R.string.legal_privacy_2_b),
            LegalSection(R.string.legal_privacy_3_h, R.string.legal_privacy_3_b),
            LegalSection(R.string.legal_privacy_4_h, R.string.legal_privacy_4_b),
            LegalSection(R.string.legal_privacy_5_h, R.string.legal_privacy_5_b),
            LegalSection(R.string.legal_privacy_6_h, R.string.legal_privacy_6_b),
            LegalSection(R.string.legal_privacy_hc_h, R.string.legal_privacy_hc_b),
            LegalSection(R.string.legal_privacy_7_h, R.string.legal_privacy_7_b),
            LegalSection(R.string.legal_privacy_8_h, R.string.legal_privacy_8_b),
            LegalSection(R.string.legal_privacy_9_h, R.string.legal_privacy_9_b)
            )
        )
        LegalKind.TERMS -> LegalDocument(
            title = R.string.legal_terms_title,
            sections = listOf(
            LegalSection(R.string.legal_terms_1_h, R.string.legal_terms_1_b),
            LegalSection(R.string.legal_terms_2_h, R.string.legal_terms_2_b),
            LegalSection(R.string.legal_terms_3_h, R.string.legal_terms_3_b),
            LegalSection(R.string.legal_terms_4_h, R.string.legal_terms_4_b),
            LegalSection(R.string.legal_terms_5_h, R.string.legal_terms_5_b),
            LegalSection(R.string.legal_terms_6_h, R.string.legal_terms_6_b),
            LegalSection(R.string.legal_terms_7_h, R.string.legal_terms_7_b),
            LegalSection(R.string.legal_terms_8_h, R.string.legal_terms_8_b)
            )
        )
        LegalKind.DISCLAIMER -> LegalDocument(
            title = R.string.legal_disclaimer_title,
            sections = listOf(
            LegalSection(R.string.legal_disclaimer_1_h, R.string.legal_disclaimer_1_b),
            LegalSection(R.string.legal_disclaimer_2_h, R.string.legal_disclaimer_2_b),
            LegalSection(R.string.legal_disclaimer_3_h, R.string.legal_disclaimer_3_b),
            LegalSection(R.string.legal_disclaimer_4_h, R.string.legal_disclaimer_4_b),
            LegalSection(R.string.legal_disclaimer_5_h, R.string.legal_disclaimer_5_b),
            LegalSection(R.string.legal_disclaimer_6_h, R.string.legal_disclaimer_6_b),
            LegalSection(R.string.legal_disclaimer_7_h, R.string.legal_disclaimer_7_b)
            )
        )
        LegalKind.CREDITS -> LegalDocument(
            title = R.string.legal_credits_title,
            sections = listOf(
            LegalSection(R.string.legal_credits_1_h, R.string.legal_credits_1_b),
            LegalSection(R.string.legal_credits_2_h, R.string.legal_credits_2_b),
            LegalSection(R.string.legal_credits_3_h, R.string.legal_credits_3_b),
            LegalSection(R.string.legal_credits_4_h, R.string.legal_credits_4_b)
            )
        )
}
