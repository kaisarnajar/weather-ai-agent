package com.example.weatherai.ui.chat

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.ui.search.splitPlaceName
import com.example.weatherai.ui.shared.SharedWeatherViewModel

private val suggestions =
    listOf(
        "Do I need an umbrella today?",
        "What should I wear tomorrow?",
        "Best day for a hike this week?",
        "When is it warmest this week?",
    )

@Composable
fun ChatRoute(
    sharedVm: SharedWeatherViewModel,
    chatVm: ChatViewModel,
    onOpenSettings: () -> Unit,
) {
    val forecast by sharedVm.forecast.collectAsStateWithLifecycle()
    val place by sharedVm.place.collectAsStateWithLifecycle()
    val messages by chatVm.messages.collectAsStateWithLifecycle()
    val input by chatVm.input.collectAsStateWithLifecycle()
    val busy by chatVm.busy.collectAsStateWithLifecycle()
    val needsApiKey by chatVm.needsApiKey.collectAsStateWithLifecycle()
    val city = place?.name?.let { splitPlaceName(it).first }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.body) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ChatHeader(city = city, canClear = messages.isNotEmpty() && !busy, onClear = chatVm::clearChat)

        Box(modifier = Modifier.weight(1f)) {
            when {
                needsApiKey -> ConnectGeminiCard(onOpenSettings = onOpenSettings)
                messages.isEmpty() -> EmptyChat(city = city, onSuggestion = { chatVm.send(forecast, it) })
                else ->
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            ChatBubble(message = msg, onRetry = { chatVm.retry(forecast) })
                        }
                    }
            }
        }

        ChatInput(
            value = input,
            onValueChange = chatVm::onInputChange,
            enabled = !needsApiKey,
            canSend = !busy && input.isNotBlank() && !needsApiKey,
            onSend = { chatVm.send(forecast) },
        )
    }
}

@Composable
private fun ChatHeader(city: String?, canClear: Boolean, onClear: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = if (city != null) "Answers use the forecast for $city" else "Pick a location for forecast-aware answers",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onClear, enabled = canClear) {
            Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear chat")
        }
    }
}

@Composable
private fun ConnectGeminiCard(onOpenSettings: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        ElevatedCard {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                Text("Connect Gemini to chat", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Add your free Google Gemini API key in Settings. It's stored encrypted on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onOpenSettings) { Text("Add API key") }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyChat(city: String?, onSuggestion: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(72.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(36.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (city != null) "Ask me about the weather in $city" else "Ask me about the weather",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Plans, clothing, umbrellas — I use the latest 16-day forecast.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            suggestions.forEach { text ->
                SuggestionChip(onClick = { onSuggestion(text) }, label = { Text(text) })
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage, onRetry: () -> Unit) {
    val isUser = message.role == ChatRole.User
    val container = when {
        isUser -> MaterialTheme.colorScheme.primary
        message.isError -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val content = when {
        isUser -> MaterialTheme.colorScheme.onPrimary
        message.isError -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val shape = if (isUser) {
        RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp)
    } else {
        RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        Surface(color = container, contentColor = content, shape = shape, modifier = Modifier.widthIn(max = 320.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                when {
                    message.isStreaming && message.body.isBlank() -> TypingIndicator()
                    message.isError -> {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(message.body, style = MaterialTheme.typography.bodyMedium)
                        }
                        TextButton(onClick = onRetry, modifier = Modifier.align(Alignment.End)) { Text("Retry") }
                    }
                    isUser -> Text(message.body, style = MaterialTheme.typography.bodyLarge)
                    else -> Text(simpleMarkdown(message.body), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 6.dp)) {
        repeat(3) { i ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(600, delayMillis = i * 150), RepeatMode.Reverse),
                label = "dot$i",
            )
            Box(
                Modifier
                    .size(8.dp)
                    .alpha(alpha)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
            )
        }
    }
}

@Composable
private fun ChatInput(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ask about the weather…") },
            enabled = enabled,
            maxLines = 4,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        )
        FilledIconButton(onClick = onSend, enabled = canSend, modifier = Modifier.size(56.dp)) {
            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send")
        }
    }
}

/** Minimal Markdown for model replies: **bold** and "* " / "- " bullet lines. */
internal fun simpleMarkdown(text: String): AnnotatedString =
    buildAnnotatedString {
        text.lines().forEachIndexed { index, rawLine ->
            if (index > 0) append('\n')
            val bullet = rawLine.trimStart().let { it.startsWith("* ") || it.startsWith("- ") }
            val line = if (bullet) "•  " + rawLine.trimStart().drop(2) else rawLine
            val parts = line.split("**")
            parts.forEachIndexed { i, part ->
                if (i % 2 == 1 && i < parts.lastIndex) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) }
                } else {
                    if (i % 2 == 1) append("**")
                    append(part)
                }
            }
        }
    }
