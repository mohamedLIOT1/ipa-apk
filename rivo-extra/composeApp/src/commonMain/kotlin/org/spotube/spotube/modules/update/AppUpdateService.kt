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

import co.touchlab.kermit.Logger
import org.spotube.spotube.AppBuildInfo
import org.spotube.spotube.modules.settings.SettingsRepository
import kotlinx.serialization.json.Json
import org.spotube.spotube.core.network.github.GitHubClient
import org.spotube.spotube.core.network.github.GitHubTtl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent

data class AvailableAppUpdate(
    val tag: String,
    val releaseNotesMarkdown: String,
    val downloadUrl: String = "${AppBuildInfo.REPOSITORY_URL}/releases/latest",
    val patchUrl: String? = null)

/**
 * Checks GitHub for a newer app release on startup (through [GitHubClient], so the release list is fetched at most
 * once a day, even across restarts) and exposes it for the UI to
 * surface via [org.spotube.spotube.modules.update.AppUpdateDialog]. This is an
 * app-scoped singleton (not a ViewModel) since the check runs once for the whole
 * process, independent of any screen's lifecycle.
 */
class AppUpdateService(
    private val settingsRepository: SettingsRepository,
    private val github: GitHubClient) : KoinComponent {
    private val logger = Logger.withTag("AppUpdateService")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }

    private val _availableUpdate = MutableStateFlow<AvailableAppUpdate?>(null)
    val availableUpdate: StateFlow<AvailableAppUpdate?> = _availableUpdate.asStateFlow()

    private val _isInstalling = MutableStateFlow(false)
    val isInstalling: StateFlow<Boolean> = _isInstalling.asStateFlow()

    private val _installProgress = MutableStateFlow<Float?>(null)
    val installProgress: StateFlow<Float?> = _installProgress.asStateFlow()

    private val _installError = MutableStateFlow<String?>(null)
    val installError: StateFlow<String?> = _installError.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _checkStatusMessage = MutableStateFlow<String?>(null)
    val checkStatusMessage: StateFlow<String?> = _checkStatusMessage.asStateFlow()

    init {
        scope.launch {
            checkForUpdate(force = false)
        }
    }

    fun checkForUpdateNow() {
        if (_isChecking.value) return
        scope.launch {
            checkForUpdate(force = true)
        }
    }

    private suspend fun checkForUpdate(force: Boolean = false) {
        _isChecking.value = true
        if (force) _checkStatusMessage.value = null
        try {
            // Read directly from DataStore so the check honors persisted preferences,
            // rather than the repository StateFlow's default value during startup.
            val settings = settingsRepository.getCurrentSettings()
            if (!force && !settings.autoCheckForUpdates) return

            val currentVersion = AppReleaseSelector.parseTag(AppBuildInfo.VERSION)
                ?: return logger.w { "Ignoring update check for invalid app version: ${AppBuildInfo.VERSION}" }

            val releases = json.decodeFromString<List<GitHubRelease>>(
                github.get(AppBuildInfo.RELEASES_API_URL, GitHubTtl.UPDATE_CHECK, force = force, background = !force).successBody())

            val release = AppReleaseSelector.select(
                currentVersion,
                releases,
                if (force) null else settings.ignoredAppUpdateVersion
            )
            if (release != null) {
                val apkAssetUrl = release.assets.firstOrNull {
                    it.name.startsWith("RivoExtra", ignoreCase = true) &&
                        it.name.endsWith(".apk", ignoreCase = true)
                }?.browserDownloadUrl?.takeIf { it.isNotBlank() }
                val patchPrefix = "RivoExtra-patch-${currentVersion}-to-"
                val patchAssetUrl = release.assets.firstOrNull {
                    it.name.startsWith(patchPrefix, ignoreCase = true) &&
                        it.name.endsWith(".rpatch", ignoreCase = true)
                }?.browserDownloadUrl?.takeIf { it.isNotBlank() }
                val targetUrl = apkAssetUrl
                    ?: release.htmlUrl.takeIf { it.isNotBlank() }
                    ?: "${AppBuildInfo.REPOSITORY_URL}/releases/latest"
                _availableUpdate.value = AvailableAppUpdate(
                    tag = release.tagName,
                    releaseNotesMarkdown = release.body.orEmpty(),
                    downloadUrl = targetUrl,
                    patchUrl = patchAssetUrl)
                if (force) _checkStatusMessage.value = "Update ${release.tagName} available!"
            } else if (force) {
                _checkStatusMessage.value = "You're up to date (${AppBuildInfo.VERSION})"
            }
        } catch (e: Exception) {
            logger.w(e) { "Failed to check for app updates" }
            if (force) _checkStatusMessage.value = "Check failed: ${e.message ?: "Network error"}"
        } finally {
            _isChecking.value = false
        }
    }

    fun installUpdate(onOpenBrowser: (String) -> Unit) {
        val update = _availableUpdate.value ?: return
        if (_isInstalling.value) return
        _isInstalling.value = true
        _installProgress.value = 0f
        _installError.value = null
        scope.launch {
            runCatching {
                installAppUpdate(
                    apkUrl = update.downloadUrl,
                    patchUrl = update.patchUrl,
                    httpClient = github.rawHttpClient,
                    onProgress = { _installProgress.value = it },
                    onOpenBrowser = onOpenBrowser,
                )
            }.onSuccess {
                _isInstalling.value = false
                _installProgress.value = null
                _availableUpdate.value = null
            }.onFailure { err ->
                logger.w(err) { "In-app update failed" }
                _isInstalling.value = false
                _installProgress.value = null
                _installError.value = err.message ?: "Failed to download update"
            }
        }
    }

    fun ignoreUpdate() {
        val update = _availableUpdate.value ?: return
        _availableUpdate.value = null
        _installError.value = null
        scope.launch {
            runCatching {
                val settings = settingsRepository.getCurrentSettings()
                settingsRepository.updateSettings(settings.copy(ignoredAppUpdateVersion = update.tag))
            }.onFailure { e ->
                logger.e(e) { "Failed to persist ignored app version" }
            }
        }
    }

    fun dismissUpdate() {
        if (_isInstalling.value) return
        _availableUpdate.value = null
        _installError.value = null
    }
}

