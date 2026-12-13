package com.ohadsam.specialevents.ui.family

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.Tie

/** A tie in words from the card's point of view: "הורה של דנה", "ילד/ה של יוסי", "בן/בת זוג של ...". */
@Composable
fun tieText(t: Tie): String = when (t.kind) {
    LinkKind.PARENT -> stringResource(if (t.mineIsFrom) R.string.family_link_parent_of else R.string.family_link_child_of, t.otherName)
    else -> stringResource(R.string.family_link_spouse_of, t.otherName)
}
