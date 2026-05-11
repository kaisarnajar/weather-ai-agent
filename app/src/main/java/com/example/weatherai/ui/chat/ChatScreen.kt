package com.example.weatherai.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.weatherai.data.model.ChatMessage
import com.example.weatherai.data.model.ChatRole
import com.example.weatherai.ui.shared.SharedWeatherViewModel

@Composable
fun ChatRoute(
    sharedVm: SharedWeatherViewModel,
    chatVm: ChatViewModel,
) {
    val forecast by sharedVm.forecast.collectAsState()
    val messages by chatVm.messages.collectAsState()
    val input by chatVm.input.collectAsState()
    val busy by chatVm.busy.collectAsState()

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, messages.lastOrNull()?.body) {
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp)
                .imePadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AssistChip(
                onClick = { chatVm.send(forecast, "Should I carry an umbrella tomorrow?") },
                label = { Text("Umbrella tomorrow?") },
            )
            AssistChip(
                onClick = { chatVm.send(forecast, "Best day for a hike in the next week?") },
                label = { Text("Best hike day") },
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { chatVm.clearChat() }) {
                Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear chat")
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Ask anything about the loaded forecast for your selected location.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                ChatBubble(msg)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = chatVm::onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Weather AI…") },
                enabled = !busy,
                maxLines = 4,
            )
            IconButton(
                onClick = { chatVm.send(forecast) },
                enabled = !busy && input.isNotBlank(),
            ) {
                Icon(Icons.Outlined.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == ChatRole.User
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            colors =
                CardDefaults.cardColors(
                    containerColor =
                        if (isUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                text = message.body.ifBlank { if (message.isStreaming) "…" else "" },
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
