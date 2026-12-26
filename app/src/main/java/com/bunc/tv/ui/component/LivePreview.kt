package com.bunc.tv.ui.component

import android.content.Context
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.ui.PlayerView
import com.bunc.tv.data.PlaybackQueue
import com.bunc.tv.data.ServiceLocator
import com.bunc.tv.data.model.Program
import com.bunc.tv.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Holds the small preview player of the Live TV screen. Created lazily (only when a
 * channel is previewed) and released when the screen goes away. [stop] is called right
 * before opening the full-screen player, so a weak TV box never decodes two streams at once.
 */
@OptIn(UnstableApi::class)
class PreviewController(private val context: Context) {
    var player: ExoPlayer? by mutableStateOf(null)
        private set
    var playing: PlaybackQueue.Item? by mutableStateOf(null)
        private set
    var buffering by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            buffering = state == Player.STATE_BUFFERING
            if (state == Player.STATE_READY) failed = false
        }
        override fun onPlayerError(error: PlaybackException) {
            failed = true; buffering = false
        }
    }

    private fun create(): ExoPlayer {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(com.bunc.tv.data.remote.ApiClient.currentUserAgent())
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(10_000)
        val extractors = DefaultExtractorsFactory().setTsExtractorFlags(
            DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
                DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
        )
        // Small buffers: start fast, use little memory next to the menus.
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(4_000, 10_000, 1_000, 2_000)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        return ExoPlayer.Builder(context, DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http), extractors))
            .setLoadControl(load)
            .build()
            .also { it.addListener(listener) }
    }

    fun play(item: PlaybackQueue.Item) {
        if (item.url.isBlank()) return
        if (playing?.url == item.url && !failed) return
        val p = player ?: create().also { player = it }
        playing = item
        failed = false
        buffering = true
        p.setMediaItem(MediaItem.fromUri(item.url))
        p.prepare()
        p.playWhenReady = true
    }

    /** Stop and free the decoder (keeps nothing playing in the background). */
    fun stop() {
        player?.let { it.removeListener(listener); it.release() }
        player = null
        playing = null
        buffering = false
        failed = false
    }
}

@Composable
fun rememberPreviewController(): PreviewController {
    val context = LocalContext.current
    val c = remember { PreviewController(context.applicationContext) }
    DisposableEffect(Unit) { onDispose { c.stop() } }
    return c
}

/**
 * Right-hand panel: name and now/next of the highlighted channel, and the channel
 * playing in a small window at the bottom right.
 */
@Composable
fun PreviewPanel(
    controller: PreviewController,
    item: PlaybackQueue.Item?,
    modifier: Modifier = Modifier
) {
    // Wait until the user stops moving for a moment, so scrolling doesn't open a stream per tile.
    LaunchedEffect(item?.url) {
        if (item == null) return@LaunchedEffect
        delay(700)
        controller.play(item)
    }
    // One automatic retry if the preview fails.
    LaunchedEffect(controller.failed) {
        if (controller.failed) {
            delay(3_000)
            controller.playing?.let { p -> controller.stop(); controller.play(p) }
        }
    }

    var epg by remember { mutableStateOf<List<Program>>(emptyList()) }
    LaunchedEffect(item?.streamId) {
        epg = emptyList()
        val id = item?.streamId ?: return@LaunchedEffect
        if (!ServiceLocator.repo.hasEpg) return@LaunchedEffect
        epg = runCatching { ServiceLocator.repo.nowNext(id) }.getOrDefault(emptyList())
    }
    val now = System.currentTimeMillis()
    val current = epg.firstOrNull { it.isOn(now) }
    val next = epg.firstOrNull { it.start >= (current?.end ?: now) }
    val fmt = remember { java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()) }

    Column(
        modifier = modifier.background(BuncNavy).padding(12.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        if (item == null) {
            Text(
                "Move to a channel to preview it here.\nPress OK to watch full screen.",
                color = BuncTextDim, fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        } else {
            Text(item.title, color = BuncText, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (current != null) {
                Spacer(Modifier.height(8.dp))
                Text("NOW  ${fmt.format(current.start)}–${fmt.format(current.end)}", color = BuncGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(current.title, color = BuncText, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x33FFFFFF))) {
                    Box(Modifier.fillMaxWidth(current.progress(now)).fillMaxHeight().background(BuncGold))
                }
            }
            if (next != null) {
                Spacer(Modifier.height(6.dp))
                Text("NEXT  ${fmt.format(next.start)}", color = BuncTextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(next.title, color = BuncTextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            Text("OK = full screen", color = BuncTextDim, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black)
                .border(2.dp, BuncGold, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            val p = controller.player
            if (p != null && controller.playing != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize().padding(2.dp),
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            isFocusable = false
                            isFocusableInTouchMode = false
                            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { it.player = p },
                    onRelease = { it.player = null }
                )
            }
            when {
                controller.failed -> Text("Preview not available", color = BuncTextDim, fontSize = 12.sp)
                item != null && (controller.buffering || controller.playing?.url != item.url) ->
                    CircularProgressIndicator(color = BuncGold, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                item == null -> Text("▶", color = BuncTextDim, fontSize = 28.sp)
            }
        }
    }
}
