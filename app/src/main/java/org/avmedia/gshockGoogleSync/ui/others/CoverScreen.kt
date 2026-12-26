package org.avmedia.gshockGoogleSync.ui.others

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.theme.GShockTheme
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews

@Composable
private fun LongPressHandler(
    onPressed: (Boolean) -> Unit,
    onLongPress: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown()
                    onPressed(true)
                    val longPress = awaitLongPressOrCancellation(down.id)
                    onPressed(false)
                    if (longPress != null) {
                        onLongPress()
                    }
                }
            }
        }
    ) {
        content()
    }
}

@Composable
private fun UnlockText() {
    Text(
        text = stringResource(R.string.cover_hold_to_unlock),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

private class UnlockTonePlayer {
    private val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
    fun play() {
        toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
    }
    fun release() {
        toneGen.release()
    }
}

@Composable
fun CoverScreen(
    onUnlock: () -> Unit,
    isConnected: Boolean = true
) {
    val isPreview = LocalInspectionMode.current
    val tonePlayer = remember(isPreview) {
        if (isPreview) null else UnlockTonePlayer()
    }

    DisposableEffect(tonePlayer) {
        onDispose {
            tonePlayer?.release()
        }
    }

    CoverContent(
        onUnlock = {
            tonePlayer?.play()
            onUnlock()
        },
        isConnected = isConnected,
    )
}

@Composable
internal fun CoverContent(
    onUnlock: () -> Unit,
    isConnected: Boolean = true,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            LongPressHandler(
                onPressed = { },
                onLongPress = onUnlock,
            ) {
                UnlockText()
            }

            if (isConnected) {
                AppCard(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GShockTheme.semanticColors.connectedDot)
                        )
                        Text(
                            text = stringResource(R.string.cover_connected),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun CoverScreenPreview() {
    PreviewContainer {
        CoverContent(
            onUnlock = {},
            isConnected = true,
        )
    }
}
