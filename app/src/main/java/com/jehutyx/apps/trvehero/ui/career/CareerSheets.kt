package com.jehutyx.apps.trvehero.ui.career

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jehutyx.apps.trvehero.R
import com.jehutyx.apps.trvehero.data.career.FoundImage
import com.jehutyx.apps.trvehero.data.career.ImageSearch
import com.jehutyx.apps.trvehero.ui.components.Hint
import com.jehutyx.apps.trvehero.ui.components.LineField
import com.jehutyx.apps.trvehero.ui.components.RoundButton
import com.jehutyx.apps.trvehero.ui.components.Sheet
import com.jehutyx.apps.trvehero.ui.theme.Neon

/** The only screen that uses the internet. Nothing is sent until the button is touched. */
@Composable
internal fun ImageSearchSheet(viewModel: CareerViewModel, onPick: (FoundImage) -> Unit, onDismiss: () -> Unit) {
    var words by rememberSaveable { mutableStateOf("") }
    Sheet(stringResource(R.string.image_search), Neon.Turquoise, onDismiss) {
        val keyboard = LocalSoftwareKeyboardController.current
        Column(Modifier.fillMaxHeight().imePadding().navigationBarsPadding().padding(horizontal = 24.dp), Arrangement.spacedBy(12.dp)) {
            Row(Modifier.padding(top = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                LineField(words, { words = it.take(60) }, stringResource(R.string.image_search_hint), Modifier.weight(1f))
                RoundButton(Icons.Outlined.Search, stringResource(R.string.image_search_go), isEnabled = words.isNotBlank() && !viewModel.isBusy) {
                    keyboard?.hide()
                    viewModel.search(words.trim())
                }
            }
            if (viewModel.isBusy) Hint(stringResource(R.string.image_wait))
            when (val found = viewModel.found) {
                null -> Hint(stringResource(R.string.image_search_why))
                ImageSearch.TooMany -> Hint(stringResource(R.string.image_too_many))
                ImageSearch.NoAnswer -> Hint(stringResource(R.string.image_no_answer))
                is ImageSearch.Found -> {
                    if (viewModel.isImageBad) Hint(stringResource(R.string.image_bad))
                    if (found.images.isEmpty()) Hint(stringResource(R.string.image_none))
                    LazyVerticalGrid(GridCells.Adaptive(100.dp), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(found.images, key = { it.id }) { image ->
                            val shape = RoundedCornerShape(8.dp)
                            AsyncImage(
                                image.smallUrl, image.credit,
                                Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(Neon.Panel).border(1.dp, Neon.Turquoise.copy(alpha = 0.6f), shape)
                                    .clickable(!viewModel.isBusy, role = Role.Button) { onPick(image) },
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}
