package org.spotube.spotube.core.jam

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.get
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import org.spotube.spotube.core.network.HttpClientFactory
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val CONNECT_TIMEOUT_MS = 12_000L

/**
 * Rivo Socket.IO v4 WebSocket client for real-time Jam rooms on `rivo-m.duckdns.org`.
 * Preserves the [JamRoomEvent] contract expected by [JamRoomService] while speaking
 * Rivo's `jam:create_room`, `jam:join_room`, `jam:sync_play_state`, `jam:set_control_mode`,
 * `jam:kick_member`, and `jam:leave_room` events directly.
 */
@OptIn(ExperimentalTime::class)
class JamRoomClient(httpClientFactory: HttpClientFactory) {
    private val log = Logger.withTag("JamRoomClient")
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO +
            CoroutineExceptionHandler { _, e -> log.w(e) { "Unexpected jam socket failure" } },
    )
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val http: HttpClient = httpClientFactory.create {
        install(WebSockets)
        install(HttpTimeout) { connectTimeoutMillis = CONNECT_TIMEOUT_MS }
    }
    private val plainHttp: HttpClient = httpClientFactory.create {
        install(HttpTimeout) { requestTimeoutMillis = CONNECT_TIMEOUT_MS }
    }

    val clock = JamClock()

    private var session: DefaultClientWebSocketSession? = null
    private var readerJob: Job? = null
    private var activeCode: String? = null
    private var selfSocketId: String? = null
    private var latestQueue: JamQueue? = null
    private var lastIsPlaying: Boolean = false
    private var lastPositionSec: Double = 0.0

    var selfId: String? = null
        private set

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _connectionError = MutableStateFlow<String?>(null)
    val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

    private val _hostOnlyControl = MutableStateFlow(false)
    val hostOnlyControl: StateFlow<Boolean> = _hostOnlyControl.asStateFlow()

    private val _events = MutableSharedFlow<JamRoomEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<JamRoomEvent> = _events.asSharedFlow()

    suspend fun testConnection(serverUrl: String): Result<String> = runCatching {
        val started = kotlin.time.TimeSource.Monotonic.markNow()
        val base = serverUrl.trim().trimEnd('/')
        val res = plainHttp.get("$base/socket.io/?EIO=4&transport=polling")
        if (!res.status.isSuccess()) error("Server unreachable (${res.status.value})")
        "Connected (${started.elapsedNow().inWholeMilliseconds} ms)"
    }

    suspend fun connect(
        serverUrl: String,
        code: String,
        clientKey: String,
        displayName: String,
        create: Boolean,
        deviceDigest: String? = null,
        authToken: String? = null,
    ): Result<JamRoomEvent.Welcome> {
        disconnect()
        clock.reset()
        activeCode = code
        selfId = clientKey
        _connectionError.value = null

        return runCatching {
            val wsUrl = buildSocketIoWsUrl(serverUrl, authToken)
            val ws = http.webSocketSession(wsUrl)
            session = ws

            val handshakeReady = CompletableDeferred<Unit>()
            val welcomeReady = CompletableDeferred<JamRoomEvent.Welcome>()

            readerJob = scope.launch {
                try {
                    for (frame in ws.incoming) {
                        if (frame !is Frame.Text) continue
                        val text = frame.readText()
                        when {
                            text == "2" -> {
                                // Engine.IO ping -> respond with pong
                                runCatching { ws.send(Frame.Text("3")) }
                            }
                            text.startsWith("0") -> {
                                // Engine.IO open -> send Socket.IO connect
                                val connectPacket = if (!authToken.isNullOrBlank()) {
                                    "40" + buildJsonObject { put("token", authToken) }.toString()
                                } else {
                                    "40"
                                }
                                runCatching { ws.send(Frame.Text(connectPacket)) }
                            }
                            text.startsWith("40") -> {
                                val sid = runCatching {
                                    json.parseToJsonElement(text.removePrefix("40"))
                                        .jsonObject["sid"]?.jsonPrimitive?.content
                                }.getOrNull()
                                if (!sid.isNullOrBlank()) selfSocketId = sid
                                _isConnected.value = true
                                handshakeReady.complete(Unit)
                            }
                            text.startsWith("42") -> {
                                handleSocketIoEvent(
                                    raw = text.removePrefix("42"),
                                    clientKey = clientKey,
                                    welcomeReady = welcomeReady,
                                )
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (!welcomeReady.isCompleted) welcomeReady.completeExceptionally(e)
                    _connectionError.value = e.message ?: "Connection lost"
                } finally {
                    _isConnected.value = false
                }
            }

            withTimeout(CONNECT_TIMEOUT_MS) { handshakeReady.await() }

            val userObj = buildJsonObject {
                put("id", clientKey)
                put("_id", clientKey)
                put("name", displayName.ifBlank { "Listener" })
                put("avatar", "")
            }
            val payload = buildJsonObject {
                put("roomCode", code)
                put("user", userObj)
                put("isPlaying", lastIsPlaying)
                put("currentTime", lastPositionSec)
            }
            if (create) {
                emit("jam:create_room", payload)
            }
            emit("jam:join_room", payload)

            withTimeout(CONNECT_TIMEOUT_MS) { welcomeReady.await() }
        }.onFailure { err ->
            _connectionError.value = err.message ?: "Failed to connect to Jam"
            runCatching { disconnect() }
        }
    }

    fun sendQueue(queue: JamQueue) {
        latestQueue = queue
        val code = activeCode ?: return
        val current = queue.items.firstOrNull() ?: return
        val sourceUrl = current.url
        val trackJson = buildJsonObject {
            put("id", current.trackId.ifBlank { current.url })
            put("trackId", current.trackId)
            put("url", sourceUrl)
            put("streamUrl", sourceUrl)
            put("title", current.title)
            put("artist", current.artist)
            put("cover", current.coverUrl)
            put("duration", current.durationMs / 1000.0)
        }
        emit(
            "jam:sync_play_state",
            buildJsonObject {
                put("roomCode", code)
                put("isPlaying", lastIsPlaying)
                put("currentTime", lastPositionSec)
                put("currentTrack", trackJson)
            },
        )
    }

    fun sendAnchor(anchor: JamAnchor) {
        val code = activeCode ?: return
        lastIsPlaying = anchor.playing
        lastPositionSec = anchor.positionMs / 1000.0
        val current = latestQueue?.items?.getOrNull(anchor.index)
        val sourceUrl = anchor.source?.source?.externalUri ?: current?.url.orEmpty()
        emit(
            "jam:sync_play_state",
            buildJsonObject {
                put("roomCode", code)
                put("isPlaying", anchor.playing)
                put("currentTime", anchor.positionMs / 1000.0)
                if (current != null) {
                    put(
                        "currentTrack",
                        buildJsonObject {
                            put("id", current.trackId.ifBlank { current.url })
                            put("trackId", current.trackId)
                            put("url", sourceUrl)
                            put("streamUrl", sourceUrl)
                            put("title", current.title)
                            put("artist", current.artist)
                            put("cover", current.coverUrl)
                            put("duration", current.durationMs / 1000.0)
                        },
                    )
                }
            },
        )
    }

    fun sendCommand(command: JamCommand) {
        val code = activeCode ?: return
        when (command) {
            is JamCommand.SetPlaying -> {
                lastIsPlaying = command.playing
                emit(
                    "jam:sync_play_state",
                    buildJsonObject {
                        put("roomCode", code)
                        put("isPlaying", command.playing)
                        put("currentTime", lastPositionSec)
                        put("userAction", "toggle_play")
                    },
                )
            }
            is JamCommand.SeekTo -> {
                lastPositionSec = command.positionMs / 1000.0
                emit(
                    "jam:sync_play_state",
                    buildJsonObject {
                        put("roomCode", code)
                        put("isPlaying", lastIsPlaying)
                        put("currentTime", lastPositionSec)
                        put("isSeek", true)
                    },
                )
            }
            is JamCommand.JumpTo -> {
                emit(
                    "jam:sync_play_state",
                    buildJsonObject {
                        put("roomCode", code)
                        put("isPlaying", lastIsPlaying)
                        put("currentTime", 0.0)
                        put("userAction", "jump")
                    },
                )
            }
            else -> Unit
        }
    }

    fun kick(participantId: String, ban: Boolean) {
        val code = activeCode ?: return
        emit(
            "jam:kick_member",
            buildJsonObject {
                put("roomCode", code)
                put("memberId", participantId)
                put("memberSocketId", participantId)
            },
        )
    }

    fun setControlMode(hostOnly: Boolean) {
        val code = activeCode ?: return
        _hostOnlyControl.value = hostOnly
        emit(
            "jam:set_control_mode",
            buildJsonObject {
                put("roomCode", code)
                put("hostOnlyControl", hostOnly)
            },
        )
    }

    fun requestSync() {
        val code = activeCode ?: return
        emit(
            "jam:request_sync",
            buildJsonObject {
                put("roomCode", code)
            },
        )
    }

    suspend fun disconnect() {
        val code = activeCode
        if (!code.isNullOrBlank()) {
            val ws = session
            if (ws != null) {
                runCatching {
                    val frame = "42" + JsonArray(
                        listOf(
                            JsonPrimitive("jam:leave_room"),
                            buildJsonObject { put("roomCode", code) },
                        )
                    ).toString()
                    ws.send(Frame.Text(frame))
                }
            }
        }
        activeCode = null
        latestQueue = null
        _isConnected.value = false
        _hostOnlyControl.value = false
        readerJob?.cancel()
        readerJob = null
        runCatching { session?.close() }
        session = null
    }

    private fun emit(event: String, payload: JsonObject) {
        val ws = session ?: return
        val packet = "42" + JsonArray(listOf(JsonPrimitive(event), payload)).toString()
        scope.launch {
            runCatching { ws.send(Frame.Text(packet)) }
        }
    }

    private suspend fun handleSocketIoEvent(
        raw: String,
        clientKey: String,
        welcomeReady: CompletableDeferred<JamRoomEvent.Welcome>,
    ) {
        val arr = runCatching { json.parseToJsonElement(raw).jsonArray }.getOrNull() ?: return
        val eventName = arr.getOrNull(0)?.jsonPrimitive?.content ?: return
        val data = arr.getOrNull(1) as? JsonObject ?: JsonObject(emptyMap())

        when (eventName) {
            "jam:room_created", "jam:room_updated", "jam_updated" -> {
                val hostOnly = data["hostOnlyControl"]?.jsonPrimitive?.booleanOrNull ?: false
                _hostOnlyControl.value = hostOnly
                val members = data["members"]?.jsonArray.orEmpty().mapNotNull { el ->
                    val obj = el as? JsonObject ?: return@mapNotNull null
                    val id = obj["id"]?.jsonPrimitive?.content
                        ?: obj["_id"]?.jsonPrimitive?.content
                        ?: obj["socketId"]?.jsonPrimitive?.content
                        ?: return@mapNotNull null
                    val name = obj["name"]?.jsonPrimitive?.content ?: "Listener"
                    val isHost = obj["isHost"]?.jsonPrimitive?.booleanOrNull ?: false
                    JamParticipant(id = id, displayName = name, isHost = isHost)
                }
                val hostId = members.firstOrNull { it.isHost }?.id
                    ?: data["hostUserId"]?.jsonPrimitive?.content
                    ?: data["hostId"]?.jsonPrimitive?.content
                    ?: clientKey
                val isPlaying = data["isPlaying"]?.jsonPrimitive?.booleanOrNull ?: false
                val currentTimeMs = ((data["currentTime"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong()
                val updatedAt = data["updatedAt"]?.jsonPrimitive?.longOrNull ?: Clock.System.now().toEpochMilliseconds()
                lastIsPlaying = isPlaying
                lastPositionSec = currentTimeMs / 1000.0

                val queue = (data["currentTrack"] as? JsonObject)
                    ?.let(::parseTrackToJamItem)
                    ?.let { JamQueue(items = listOf(it)) }
                    ?: latestQueue
                    ?: JamQueue(items = emptyList())
                latestQueue = queue
                val currentKey = queue.items.firstOrNull()?.let { it.trackId.ifBlank { it.url } }.orEmpty()
                val anchor = JamAnchor(
                    trackKey = currentKey,
                    index = 0,
                    positionMs = currentTimeMs,
                    serverTimeMs = updatedAt,
                    playing = isPlaying,
                )
                if (!welcomeReady.isCompleted) {
                    welcomeReady.complete(
                        JamRoomEvent.Welcome(
                            you = clientKey,
                            host = hostId,
                            participants = members,
                            queue = queue,
                            anchor = anchor,
                        )
                    )
                } else {
                    _events.emit(JamRoomEvent.Presence(host = hostId, participants = members))
                }
            }
            "jam:sync_play_state" -> {
                val initiator = data["initiatorId"]?.jsonPrimitive?.content
                if (initiator != null && initiator == selfSocketId) return
                val isPlaying = data["isPlaying"]?.jsonPrimitive?.booleanOrNull ?: false
                val currentTimeMs = ((data["currentTime"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong()
                val serverMs = data["serverTime"]?.jsonPrimitive?.longOrNull
                    ?: data["updatedAt"]?.jsonPrimitive?.longOrNull
                    ?: Clock.System.now().toEpochMilliseconds()
                lastIsPlaying = isPlaying
                lastPositionSec = currentTimeMs / 1000.0

                val trackObj = data["currentTrack"] as? JsonObject
                if (trackObj != null) {
                    val item = parseTrackToJamItem(trackObj)
                    if (item != null) {
                        val currentItem = latestQueue?.items?.firstOrNull()
                        if (currentItem == null || currentItem.trackId != item.trackId || currentItem.url != item.url || currentItem.title != item.title) {
                            val nextQueue = JamQueue(items = listOf(item))
                            latestQueue = nextQueue
                            _events.emit(JamRoomEvent.Queue(nextQueue))
                        }
                    }
                }

                val currentKey = latestQueue?.items?.firstOrNull()?.let { it.trackId.ifBlank { it.url } }.orEmpty()
                _events.emit(
                    JamRoomEvent.Anchor(
                        JamAnchor(
                            trackKey = currentKey,
                            index = 0,
                            positionMs = currentTimeMs,
                            serverTimeMs = serverMs,
                            playing = isPlaying,
                        )
                    )
                )
            }
            "jam:control_mode_changed" -> {
                _hostOnlyControl.value = data["hostOnlyControl"]?.jsonPrimitive?.booleanOrNull ?: false
            }
            "jam:kicked" -> {
                val reason = data["reason"]?.jsonPrimitive?.content ?: "Removed from Jam room"
                _events.emit(JamRoomEvent.Closed("kicked", reason))
            }
        }
    }

    private fun parseTrackToJamItem(obj: JsonObject): JamMediaItem? {
        val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
        val url = obj["streamUrl"]?.jsonPrimitive?.content
            ?: obj["url"]?.jsonPrimitive?.content
            ?: ""
        val trackId = obj["trackId"]?.jsonPrimitive?.content
            ?: obj["id"]?.jsonPrimitive?.content
            ?: ""
        if (title.isBlank() && url.isBlank() && trackId.isBlank()) return null
        val artist = obj["artist"]?.jsonPrimitive?.content.orEmpty()
        val cover = obj["cover"]?.jsonPrimitive?.content.orEmpty()
        val durationMs = ((obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
        return JamMediaItem(
            url = url,
            trackId = trackId,
            title = title.ifBlank { "Jam Track" },
            artist = artist,
            album = "",
            durationMs = durationMs,
            coverUrl = cover,
            protocol = "PROGRESSIVE",
        )
    }

    private fun buildSocketIoWsUrl(serverUrl: String, authToken: String?): String {
        val clean = serverUrl.trim().trimEnd('/').removeSuffix("/api")
        val wsBase = when {
            clean.startsWith("https://", ignoreCase = true) -> "wss://" + clean.drop(8)
            clean.startsWith("http://", ignoreCase = true) -> "ws://" + clean.drop(7)
            clean.startsWith("wss://", ignoreCase = true) || clean.startsWith("ws://", ignoreCase = true) -> clean
            else -> "wss://$clean"
        }
        val tokenQuery = if (!authToken.isNullOrBlank()) "&token=${authToken.encodeURLParameter()}" else ""
        return "$wsBase/socket.io/?EIO=4&transport=websocket$tokenQuery"
    }
}

sealed interface JamRoomEvent {
    data class Welcome(
        val you: String,
        val host: String?,
        val participants: List<JamParticipant>,
        val queue: JamQueue,
        val anchor: JamAnchor?,
    ) : JamRoomEvent

    data class Presence(val host: String?, val participants: List<JamParticipant>) : JamRoomEvent
    data class Queue(val queue: JamQueue) : JamRoomEvent
    data class Anchor(val anchor: JamAnchor) : JamRoomEvent
    data class Command(val from: String, val command: JamCommand) : JamRoomEvent
    data class Closed(val code: String, val message: String) : JamRoomEvent
}

class JamRoomException(val code: String, message: String) : Exception(message)
