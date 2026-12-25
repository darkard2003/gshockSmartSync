package org.avmedia.gshockGoogleSync.ui.others

import AppTextExtraLarge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.avmedia.gshockGoogleSync.R
import org.avmedia.gshockGoogleSync.ui.common.AppCard
import org.avmedia.gshockGoogleSync.ui.common.PreviewContainer
import org.avmedia.gshockGoogleSync.ui.common.ThemePreviews

import org.avmedia.gshockapi.EventAction
import org.avmedia.gshockapi.ProgressEvents

object ActionNameHandler {
    private val actionNames = mutableStateListOf<String>()
    var actionNamesText = mutableStateOf("")

    init {
        val format: (String) -> String = { input ->
            input.replace("\\s+".toRegex(), " ").trim()
        }

        val eventActions = arrayOf(
            EventAction("ActionNames") {
                val actionNamesResult = ProgressEvents.getPayload("ActionNames") as ArrayList<*>
                val cleanedNames = actionNamesResult.map { "\u2192 " + format(it as String) }
                actionNames.clear()
                actionNames.addAll(cleanedNames)
                actionNamesText.value = actionNames.joinToString(separator = "\n")
            }
        )

        ProgressEvents.subscribe(eventActions)
    }
}

@Composable
fun RunActionsScreen() {
    val derivedActionNamesText by remember {
        derivedStateOf { ActionNameHandler.actionNamesText.value }
    }
    RunActionsContent(actionNamesText = derivedActionNamesText)
}

@Composable
internal fun RunActionsContent(actionNamesText: String) {
    val scrollState = rememberScrollState()

    LaunchedEffect(actionNamesText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AppTextExtraLarge(
                text = stringResource(
                    id = R.string.running_actions
                ),
                fontWeight = FontWeight.Bold
            )

            AppCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
            ) {
                Text(
                    text = actionNamesText,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
fun RunFindPhoneScreen() {
    val title = stringResource(R.string.find_phone)
    val instruction = stringResource(R.string.when_found_lift_phone_to_stop_ringing)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = instruction,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@ThemePreviews
@Composable
private fun RunActionsScreenPreview() {
    PreviewContainer {
        RunActionsContent(
            actionNamesText = "\u2192 Set Time\n\u2192 Set Reminders\n\u2192 Toggle Flashlight"
        )
    }
}

@ThemePreviews
@Composable
private fun RunFindPhoneScreenPreview() {
    PreviewContainer {
        RunFindPhoneScreen()
    }
}