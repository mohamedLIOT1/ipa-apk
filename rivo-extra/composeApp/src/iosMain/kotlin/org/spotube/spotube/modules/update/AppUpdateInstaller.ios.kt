package org.spotube.spotube.modules.update

import io.ktor.client.HttpClient

actual suspend fun installAppUpdate(
    apkUrl: String,
    patchUrl: String?,
    httpClient: HttpClient,
    onProgress: (Float?) -> Unit,
    onOpenBrowser: (String) -> Unit,
) {
    onOpenBrowser(apkUrl)
}
