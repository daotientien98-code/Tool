package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.RoadSide
import com.example.ui.MainUiState
import com.example.ui.components.BeadDotRow
import com.example.ui.components.SignalPill
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.LocalTsgColors
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabSettingsScreen(
    state: MainUiState,
    onOpenLogin: () -> Unit,
    onSaveConnection: (apiUrl: String, token: String) -> Unit,
    onClearAuth: () -> Unit,
    onPollIntervalChange: (Int) -> Unit,
    onLabBase64Change: (String) -> Unit,
    onLabKeyChange: (String) -> Unit,
    onLoadSample: () -> Unit,
    onLabJsonChange: (String) -> Unit,
    onImportJson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTsgColors.current
    var apiUrlDraft by rememberSaveable { mutableStateOf(state.apiUrl) }
    var tokenDraft by rememberSaveable { mutableStateOf(state.bearerToken) }
    var showToken by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.apiUrl, state.bearerToken) {
        if (apiUrlDraft != state.apiUrl) apiUrlDraft = state.apiUrl
        if (tokenDraft != state.bearerToken) tokenDraft = state.bearerToken
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = colors.textMuted,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedContainerColor = MaterialTheme.colorScheme.background,
        unfocusedContainerColor = MaterialTheme.colorScheme.background
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Công cụ & Kết nối",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 1) Standalone XOR Decoder Card
            item {
                TelemetryCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Science,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.lab_decoder_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.labBase64,
                            onValueChange = onLabBase64Change,
                            label = { Text(stringResource(R.string.lab_b64_hint)) },
                            modifier = Modifier
                                .weight(2.2f)
                                .testTag("lab_base64_input"),
                            colors = fieldColors,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelMedium
                        )
                        OutlinedTextField(
                            value = state.labKey,
                            onValueChange = onLabKeyChange,
                            label = { Text("Key") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lab_key_input"),
                            colors = fieldColors,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.labelMedium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onLoadSample,
                            border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("lab_load_sample_button")
                        ) {
                            Icon(
                                Icons.Rounded.Code,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_load_sample), color = colors.gold)
                        }
                        if (state.labBase64.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onLabBase64Change("") },
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(stringResource(R.string.action_clear), color = colors.textSecondary)
                            }
                        }
                    }

                    if (state.labDecodedRoad.isNotEmpty()) {
                        val pred = state.labPrediction
                        val pColor = when (pred.predict) {
                            RoadSide.BANKER -> colors.bankerText
                            RoadSide.PLAYER -> colors.playerText
                            else -> colors.textMuted
                        }
                        val pBg = when (pred.predict) {
                            RoadSide.BANKER -> colors.bankerBg
                            RoadSide.PLAYER -> colors.playerBg
                            else -> colors.elevatedBg
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Đã giải mã ${state.labDecodedRoad.size} ván",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.winText
                            )
                            if (pred.predict != null) {
                                SignalPill(
                                    text = "${if (pred.predict == RoadSide.BANKER) "BANKER" else "PLAYER"} ${pred.confidence}%",
                                    textColor = pColor,
                                    bgColor = pBg
                                )
                            }
                        }
                        BeadDotRow(road = state.labDecodedRoad, maxVisible = 36)
                        if (pred.reasons.isNotEmpty()) {
                            Text(
                                text = pred.reasons.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = "Raw: ${state.labDecodedRaw}",
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                            color = colors.textMuted
                        )
                    }
                }
            }

            // 2) Manual JSON import card
            item {
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.lab_import_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedTextField(
                        value = state.labJsonInput,
                        onValueChange = onLabJsonChange,
                        placeholder = { Text(stringResource(R.string.lab_import_hint), style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lab_json_input"),
                        minLines = 3,
                        maxLines = 5,
                        colors = fieldColors,
                        textStyle = MaterialTheme.typography.labelMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onImportJson(state.labJsonInput) },
                            enabled = state.labJsonInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("lab_import_json_button")
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_import_json))
                        }
                        if (state.labJsonInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onLabJsonChange("") },
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(stringResource(R.string.action_clear), color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // 3) ToolSaiGon Connection & Auth Settings
            item {
                TelemetryCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Key,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.lab_auth_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    SignalPill(
                        text = if (state.hasCookie) stringResource(R.string.lab_cookie_active)
                        else stringResource(R.string.lab_cookie_empty),
                        textColor = if (state.hasCookie) colors.winText else colors.textMuted,
                        bgColor = if (state.hasCookie) colors.winBg else colors.elevatedBg
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onOpenLogin,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_login_button")
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_login_sync))
                        }
                        if (state.hasCookie || state.bearerToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = onClearAuth,
                                border = BorderStroke(1.dp, colors.lossText.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_clear),
                                    tint = colors.lossText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = apiUrlDraft,
                        onValueChange = { apiUrlDraft = it },
                        label = { Text(stringResource(R.string.lab_api_url_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_url_input"),
                        singleLine = true,
                        colors = fieldColors,
                        textStyle = MaterialTheme.typography.labelMedium
                    )

                    OutlinedTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it },
                        label = { Text(stringResource(R.string.lab_token_hint)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_token_input"),
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_visibility),
                                    tint = colors.textMuted
                                )
                            }
                        },
                        colors = fieldColors,
                        textStyle = MaterialTheme.typography.labelMedium
                    )

                    Button(
                        onClick = { onSaveConnection(apiUrlDraft, tokenDraft) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.elevatedBg,
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("settings_save_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save))
                    }
                }
            }

            // 4) Polling Interval Card
            item {
                TelemetryCard {
                    Text(
                        text = stringResource(R.string.lab_interval_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3, 5, 10).forEach { sec ->
                            val selected = state.pollIntervalSec == sec
                            FilterChip(
                                selected = selected,
                                onClick = { onPollIntervalChange(sec) },
                                label = {
                                    Text(
                                        text = "${sec}s",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
