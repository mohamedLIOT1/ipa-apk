/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composeunstyled.Text
import com.mikepenz.markdown.m3.Markdown
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumAlertDialog
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.spotube.core.ui.theming.AppTheme
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.app_update_dialog_no_notes
import spotube.composeapp.generated.resources.app_update_dialog_title
import spotube.composeapp.generated.resources.update_action_ignore
import spotube.composeapp.generated.resources.update_action_update

/**
 * Prompts the user that a newer Rivo Extra release is available on GitHub. [onUpdate]
 * downloads/applies the delta patch (or full APK) in-app; [onIgnore] persistently
 * silences this specific release tag so the check moves on to the next newer one.
 */
@Composable
fun AppUpdateDialog(
    update: AvailableAppUpdate,
    isInstalling: Boolean = false,
    progress: Float? = null,
    installError: String? = null,
    onDismiss: () -> Unit,
    onIgnore: () -> Unit,
    onUpdate: () -> Unit) {
    MillenniumAlertDialog(
        visible = true,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.app_update_dialog_title, update.tag)) },
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (update.releaseNotesMarkdown.isNotBlank()) {
                    SelectionContainer {
                        Markdown(content = update.releaseNotesMarkdown)
                    }
                } else {
                    Text(stringResource(Res.string.app_update_dialog_no_notes))
                }
                if (isInstalling) {
                    val statusText = when {
                        progress == null && !update.patchUrl.isNullOrBlank() -> "Applying delta patch..."
                        progress == null -> "Downloading update..."
                        !update.patchUrl.isNullOrBlank() -> "Downloading delta patch (${(progress * 100).toInt()}%)..."
                        else -> "Downloading APK (${(progress * 100).toInt()}%)..."
                    }
                    Text(text = statusText, color = AppTheme.colors.primary)
                }
                if (!installError.isNullOrBlank()) {
                    Text(text = "$installError\nTap Update to retry.", color = AppTheme.colors.error)
                }
            }
        }) {
        MillenniumButton(
            onClick = onIgnore,
            enabled = !isInstalling,
            style = MillenniumButtonStyle.Secondary) {
            Text(stringResource(Res.string.update_action_ignore))
        }
        MillenniumButton(
            onClick = onUpdate,
            enabled = !isInstalling) {
            Text(if (isInstalling) "Updating..." else stringResource(Res.string.update_action_update))
        }
    }
}
