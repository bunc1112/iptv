package com.bunc.tv.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bunc.tv.ui.theme.BuncGold
import com.bunc.tv.ui.theme.BuncNavy
import com.bunc.tv.ui.theme.BuncTextDim

/**
 * A focusable poster/channel tile. Scales up and shows a gold border when focused,
 * so the cursor is always obvious on a TV remote.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContentCard(
    title: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    posterAspect: Float = 2f / 3f,
    fitImage: Boolean = false,
    subtitle: String? = null,
    /** Hold OK / press Menu on a remote, or long-press on a touch screen. */
    onLongClick: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    /** Called when the tile becomes the highlighted one (remote / keyboard focus). */
    onFocused: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    // Remote OK is handled here so "hold OK" is reliable on every TV box:
    // a short press plays, holding it (key repeat) triggers onLongClick once.
    var okDown by remember { mutableStateOf(false) }
    var longFired by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f, label = "cardScale")

    Column(
        modifier = modifier
            .padding(8.dp)
            .scale(scale)
            // Before the clickable, so it observes the tile's own focus.
            .onFocusChangedCompat { focused = it; if (it) onFocused?.invoke() }
            .onPreviewKeyEvent { e ->
                val ok = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter
                when {
                    e.key == Key.Menu && onLongClick != null -> {
                        if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) onLongClick()
                        true
                    }
                    !ok -> false
                    e.type == KeyEventType.KeyDown -> {
                        if (e.nativeKeyEvent.repeatCount == 0) { okDown = true; longFired = false }
                        else if (okDown && !longFired && onLongClick != null) { longFired = true; onLongClick() }
                        true
                    }
                    e.type == KeyEventType.KeyUp -> {
                        if (okDown && !longFired) onClick()
                        okDown = false; longFired = false
                        true
                    }
                    else -> false
                }
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(posterAspect)
                .clip(RoundedCornerShape(12.dp))
                .background(BuncNavy)
                .border(
                    BorderStroke(if (focused) 3.dp else 1.dp, if (focused) BuncGold else Color(0x22FFFFFF)),
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = title,
                    contentScale = if (fitImage) ContentScale.Fit else ContentScale.Crop,
                    modifier = if (fitImage) Modifier.fillMaxSize().padding(10.dp) else Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = title.take(2).uppercase(),
                    color = BuncGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center
                )
            }
            if (isFavorite) {
                Text(
                    text = "★",
                    color = BuncGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .background(Color(0xAA000000), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
        Text(
            text = title,
            color = if (focused) MaterialTheme.colorScheme.onBackground else BuncTextDim,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Start,
            fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = BuncGold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}
