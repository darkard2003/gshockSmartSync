package org.avmedia.gshockGoogleSync.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.uicommon.R

/**
 * Non-intrusive fixed-height linear progress bar reserved under screen headers
 * so async/BLE activity never causes layout shift.
 */
@Composable
fun SyncProgressBar(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(150)),
            exit = fadeOut(animationSpec = tween(250)),
        ) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }
    }
}

/**
 * Softly dims and intercepts pointer input on screen controls while a watch
 * read/write operation is in progress, without covering the UI with a modal.
 */
@Composable
fun BusyLockContainer(
    locked: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val contentAlpha by animateFloatAsState(
        targetValue = if (locked) 0.5f else 1f,
        animationSpec = tween(180),
        label = "busyLockAlpha",
    )

    val focusManager = LocalFocusManager.current
    val busyDescription = stringResource(id = R.string.syncing_with_watch)

    LaunchedEffect(locked) {
        if (locked) {
            focusManager.clearFocus(force = true)
        }
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .alpha(contentAlpha)
                .focusGroup()
                .focusProperties { canFocus = !locked }
                .then(
                    if (locked) {
                        Modifier.clearAndSetSemantics {
                            disabled()
                            contentDescription = busyDescription
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
        }
        if (locked) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                    .changes
                                    .forEach { it.consume() }
                            }
                        }
                    }
            )
        }
    }
}
