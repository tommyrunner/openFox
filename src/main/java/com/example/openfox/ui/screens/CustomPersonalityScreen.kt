package com.example.openfox.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openfox.config.PersonalityConfig
import com.example.openfox.manager.AIService

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPersonalityScreen(
    context: Context,
    onNavigateBack: () -> Unit
) {
    val initialPrompt = remember {
        if (PersonalityConfig.isCustomSelected()) {
            PersonalityConfig.getCustomPrompt().ifEmpty { PersonalityConfig.getDefaultDajiPrompt() }
        } else {
            PersonalityConfig.getDefaultDajiPrompt()
        }
    }

    var promptText by remember { mutableStateOf(initialPrompt) }
    var hasChanges by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("自定义人格") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (hasChanges) {
                            PersonalityConfig.saveCustomPrompt(context, promptText)
                            PersonalityConfig.saveSelectedPersonality(context, PersonalityConfig.CUSTOM_PERSONALITY_ID)
                            AIService.reloadSystemPrompt(context)
                        }
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = "编辑人格提示词",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "参考默认模板修改角色配置",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = promptText,
                onValueChange = {
                    promptText = it
                    hasChanges = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = {
                    Text("在此输入人格配置...")
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    PersonalityConfig.saveCustomPrompt(context, promptText)
                    PersonalityConfig.saveSelectedPersonality(context, PersonalityConfig.CUSTOM_PERSONALITY_ID)
                    AIService.reloadSystemPrompt(context)
                    hasChanges = false
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("保存并使用")
            }
        }
    }
}
