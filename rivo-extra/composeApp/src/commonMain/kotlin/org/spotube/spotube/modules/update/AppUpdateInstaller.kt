package org.spotube.spotube.modules.update

import io.ktor.client.HttpClient

/**
 * Downloads and installs an app update on platforms that support in-app installation
 * (Android, using a binary `.rpatch` delta when available and falling back to full APK),
 * or opens the download URL in the browser elsewhere.
 */
expect suspend fun installAppUpdate(
    apkUrl: String,
    patchUrl: String?,
    httpClient: HttpClient,
    onProgress: (Float?) -> Unit,
    onOpenBrowser: (String) -> Unit,
)
