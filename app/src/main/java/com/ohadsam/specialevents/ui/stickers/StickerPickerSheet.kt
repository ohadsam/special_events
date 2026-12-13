package com.ohadsam.specialevents.ui.stickers

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.stickers.Sticker
import com.ohadsam.specialevents.domain.stickers.StickerCategory
import com.ohadsam.specialevents.domain.stickers.Stickers

@StringRes
private fun StickerCategory.label(): Int = when (this) {
    StickerCategory.OCCASIONS -> R.string.stk_cat_occasions
    StickerCategory.PARTY -> R.string.stk_cat_party
    StickerCategory.FAMILY -> R.string.stk_cat_family
    StickerCategory.LEARNING -> R.string.stk_cat_learning
    StickerCategory.WELLNESS -> R.string.stk_cat_wellness
    StickerCategory.NATURE -> R.string.stk_cat_nature
}

/**
 * Pick one of the app's stickers: category chips on top, a grid below. Tapping a sticker picks it and closes the sheet;
 * [selectedId] is outlined so the current choice is visible. [onClear] (optional) offers "use the emoji instead".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(onPick: (Sticker) -> Unit, onDismiss: () -> Unit, selectedId: String? = null, onClear: (() -> Unit)? = null) {
    var category by rememberSaveable { mutableStateOf((Stickers.find(selectedId?.let(Stickers::key))?.category ?: StickerCategory.OCCASIONS).name) }
    val current = StickerCategory.valueOf(category)
    val stickers = remember(current) { Stickers.inCategory(current) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.sticker_picker_title), style = MaterialTheme.typography.titleMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StickerCategory.entries.forEach { c ->
                    FilterChip(selected = c == current, onClick = { category = c.name }, label = { Text(stringResource(c.label())) })
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(76.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(stickers, key = { it.id }) { s ->
                    val picked = s.id == selectedId
                    Box(
                        Modifier.size(76.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(role = Role.Button) { onPick(s) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) { StickerImage(s, Modifier.size(64.dp)) }
                }
            }
            if (onClear != null) {
                TextButton(onClick = onClear) { Text(stringResource(R.string.sticker_use_emoji)) }
            }
        }
    }
}
