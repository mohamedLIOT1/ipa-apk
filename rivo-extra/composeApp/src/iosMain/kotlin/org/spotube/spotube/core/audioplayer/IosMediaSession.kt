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

@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package org.spotube.spotube.core.audioplayer

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionModeDefault
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.Foundation.create
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyAlbumTitle
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommand
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusCommandFailed
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIImage
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

internal class IosMediaSession(
    private val fetchRemoteArtworkBytes: (suspend (String) -> ByteArray?)? = null,
) {
    private val audioSession = AVAudioSession.sharedInstance()
    private val nowPlayingInfoCenter = MPNowPlayingInfoCenter.defaultCenter()
    private val remoteCommandCenter = MPRemoteCommandCenter.sharedCommandCenter()
    private val artworkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var configured = false
    private val notificationCenter = NSNotificationCenter.defaultCenter()
    private val notificationTokens = mutableListOf<Any>()
    private val remoteCommandTokens = mutableListOf<Pair<MPRemoteCommand, Any>>()
    private var onPlay: (() -> Unit)? = null
    private var onPause: (() -> Unit)? = null
    private var onSeek: ((Double) -> Unit)? = null
    private var onNext: (() -> Unit)? = null
    private var onPrevious: (() -> Unit)? = null

    private var lastArtworkKey: String? = null
    private var pendingArtworkKey: String? = null
    private var lastArtwork: MPMediaItemArtwork? = null
    private var lastInfo: MutableMap<Any?, Any?>? = null
    private var artworkJob: Job? = null

    fun configure(
        onPlay: () -> Unit,
        onPause: () -> Unit,
        onSeek: (Double) -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit
    ) {
        this.onPlay = onPlay
        this.onPause = onPause
        this.onSeek = onSeek
        this.onNext = onNext
        this.onPrevious = onPrevious

        if (configured) return
        configured = true

        audioSession.setCategory(
            category = AVAudioSessionCategoryPlayback,
            mode = AVAudioSessionModeDefault,
            options = 0u,
            error = null)
        registerAudioSessionNotifications()
        registerRemoteCommands()
    }

    fun activate() {
        audioSession.setActive(true, error = null)
    }

    fun deactivate() {
        audioSession.setActive(false, error = null)
    }

    fun update(
        item: MediaItem?,
        positionSeconds: Double,
        durationSeconds: Double,
        isPlaying: Boolean
    ) {
        if (item == null) {
            lastArtworkKey = null
            pendingArtworkKey = null
            lastArtwork = null
            lastInfo = null
            dispatch_async(dispatch_get_main_queue()) {
                nowPlayingInfoCenter.nowPlayingInfo = null
            }
            return
        }

        val bytes = item.coverBytes?.takeIf { it.isNotEmpty() }
        val urlString = item.coverURL.takeIf { it.isNotBlank() }
        val artworkKey = when {
            bytes != null -> "bytes:${item.url}:${bytes.size}"
            urlString != null -> "url:$urlString"
            else -> null
        }

        if (artworkKey != lastArtworkKey) {
            lastArtworkKey = artworkKey
            lastArtwork = null
            if (bytes != null) {
                lastArtwork = bytes.toArtwork()
                pendingArtworkKey = null
            } else if (urlString != null) {
                fetchRemoteArtwork(artworkKey!!, urlString)
            } else {
                pendingArtworkKey = null
            }
        }

        val info = mutableMapOf<Any?, Any?>().apply {
            put(MPMediaItemPropertyTitle, item.title)
            put(MPMediaItemPropertyArtist, item.artist)
            item.album.takeIf { it.isNotBlank() }?.let {
                put(MPMediaItemPropertyAlbumTitle, it)
            }
            if (durationSeconds.isFinite() && durationSeconds > 0) {
                put(MPMediaItemPropertyPlaybackDuration, durationSeconds)
            }
            if (positionSeconds.isFinite() && positionSeconds >= 0) {
                put(MPNowPlayingInfoPropertyElapsedPlaybackTime, positionSeconds)
            }
            put(MPNowPlayingInfoPropertyPlaybackRate, if (isPlaying) 1.0 else 0.0)
            lastArtwork?.let { put(MPMediaItemPropertyArtwork, it) }
        }
        lastInfo = info
        dispatch_async(dispatch_get_main_queue()) {
            nowPlayingInfoCenter.nowPlayingInfo = info
        }
    }

    private fun fetchRemoteArtwork(key: String, urlString: String) {
        val fetcher = fetchRemoteArtworkBytes ?: return
        if (pendingArtworkKey == key) return
        pendingArtworkKey = key
        artworkJob?.cancel()
        artworkJob = artworkScope.launch {
            val bytes = runCatching { fetcher(urlString) }.getOrNull()
            val artwork = bytes?.toArtwork()
            dispatch_async(dispatch_get_main_queue()) {
                if (pendingArtworkKey == key) pendingArtworkKey = null
                if (lastArtworkKey == key && artwork != null) {
                    lastArtwork = artwork
                    val updated = lastInfo?.toMutableMap() ?: return@dispatch_async
                    updated[MPMediaItemPropertyArtwork] = artwork
                    lastInfo = updated
                    nowPlayingInfoCenter.nowPlayingInfo = updated
                }
            }
        }
    }

    private fun ByteArray.toArtwork(): MPMediaItemArtwork? {
        if (isEmpty()) return null
        val nsData = usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
        }
        val image = UIImage(data = nsData) ?: return null
        return MPMediaItemArtwork(boundsSize = image.size) { _ -> image }
    }

    fun clear() {
        lastArtworkKey = null
        pendingArtworkKey = null
        lastArtwork = null
        lastInfo = null
        artworkJob?.cancel()
        artworkJob = null
        dispatch_async(dispatch_get_main_queue()) {
            nowPlayingInfoCenter.nowPlayingInfo = null
        }
        notificationTokens.forEach { notificationCenter.removeObserver(it) }
        notificationTokens.clear()
        remoteCommandTokens.forEach { (command, token) -> command.removeTarget(token) }
        remoteCommandTokens.clear()
        configured = false
        onPlay = null
        onPause = null
        onSeek = null
        onNext = null
        onPrevious = null
    }

    private fun registerAudioSessionNotifications() {
        notificationCenter.addObserverForName(
            name = platform.AVFAudio.AVAudioSessionInterruptionNotification,
            `object` = audioSession,
            queue = NSOperationQueue.mainQueue()) { notification ->
            val type = notification?.userInfo?.get(
                platform.AVFAudio.AVAudioSessionInterruptionTypeKey) as? NSNumber
            if (type?.unsignedLongValue == platform.AVFAudio.AVAudioSessionInterruptionTypeBegan) {
                onPause?.invoke()
            } else if (type?.unsignedLongValue == platform.AVFAudio.AVAudioSessionInterruptionTypeEnded) {
                activate()
                val options = notification?.userInfo?.get(
                    platform.AVFAudio.AVAudioSessionInterruptionOptionKey) as? NSNumber
                val shouldResume = options?.unsignedLongValue
                    ?.and(platform.AVFAudio.AVAudioSessionInterruptionOptionShouldResume)
                    ?.let { it != 0UL } == true
                if (shouldResume) onPlay?.invoke()
            }
        }?.let { notificationTokens += it }
    }

    private fun registerRemoteCommands() {
        fun register(command: MPRemoteCommand, handler: (platform.MediaPlayer.MPRemoteCommandEvent?) -> platform.MediaPlayer.MPRemoteCommandHandlerStatus) {
            command.addTargetWithHandler(handler)?.let {
                remoteCommandTokens += command to it
            }
        }

        register(remoteCommandCenter.playCommand) {
            onPlay?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.pauseCommand) {
            onPause?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.changePlaybackPositionCommand) { event ->
            val position = (event as? MPChangePlaybackPositionCommandEvent)?.positionTime
            if (position != null && position.isFinite() && position >= 0) {
                onSeek?.invoke(position)
                MPRemoteCommandHandlerStatusSuccess
            } else {
                MPRemoteCommandHandlerStatusCommandFailed
            }
        }
        register(remoteCommandCenter.nextTrackCommand) {
            onNext?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
        register(remoteCommandCenter.previousTrackCommand) {
            onPrevious?.invoke()
            MPRemoteCommandHandlerStatusSuccess
        }
    }
}
