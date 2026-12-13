package com.example.ui.devices

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repo.WriteResult
import com.example.ui.components.JejakBackButton
import com.example.ui.components.JejakCard
import com.example.ui.components.JejakLoadingSkeleton
import com.example.util.IdNumber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceFormScreen(
    viewModel: DeviceFormViewModel,
    onBack: () -> Unit,
    onSavedWithMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val categories = stringArrayResource(R.array.device_categories)
    var categoryExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.writeResult) {
        when (val res = state.writeResult) {
            is WriteResult.Success -> {
                viewModel.clearWriteResult()
                onSavedWithMessage(context.getString(R.string.msg_saved))
            }
            is WriteResult.Queued -> {
                viewModel.clearWriteResult()
                onSavedWithMessage(context.getString(R.string.msg_saved_offline))
            }
            is WriteResult.Failure -> {
                val msg = context.getString(res.messageRes)
                viewModel.clearWriteResult()
                snackbarHostState.showSnackbar(msg)
            }
            null -> Unit
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JejakBackButton(onClick = onBack)
                    Text(
                        text = stringResource(
                            if (state.isEditMode) R.string.form_edit_title else R.string.form_add_title
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (state.isLoadingInitial) {
                    JejakLoadingSkeleton(cardCount = 2)
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        JejakCard {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = state.name,
                                    onValueChange = viewModel::onNameChanged,
                                    label = { Text(stringResource(R.string.form_name_label)) },
                                    placeholder = { Text(stringResource(R.string.form_name_hint)) },
                                    singleLine = true,
                                    isError = state.nameError != null,
                                    supportingText = state.nameError?.let { err ->
                                        { Text(stringResource(err)) }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("device_name_input")
                                )

                                ExposedDropdownMenuBox(
                                    expanded = categoryExpanded,
                                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = state.category,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text(stringResource(R.string.form_category_label)) },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(
                                                expanded = categoryExpanded
                                            )
                                        },
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("device_category_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = categoryExpanded,
                                        onDismissRequest = { categoryExpanded = false }
                                    ) {
                                        categories.forEach { cat ->
                                            DropdownMenuItem(
                                                text = { Text(cat) },
                                                onClick = {
                                                    viewModel.onCategoryChanged(cat)
                                                    categoryExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.wattText,
                                        onValueChange = viewModel::onWattChanged,
                                        label = { Text(stringResource(R.string.form_watt_label)) },
                                        placeholder = { Text(stringResource(R.string.form_watt_hint)) },
                                        suffix = { Text(stringResource(R.string.form_watt_suffix)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        isError = state.wattError != null,
                                        supportingText = state.wattError?.let { err ->
                                            { Text(stringResource(err)) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("device_watt_input")
                                    )

                                    OutlinedTextField(
                                        value = state.quantityText,
                                        onValueChange = viewModel::onQuantityChanged,
                                        label = { Text(stringResource(R.string.form_quantity_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        isError = state.quantityError != null,
                                        supportingText = state.quantityError?.let { err ->
                                            { Text(stringResource(err)) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("device_quantity_input")
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedTextField(
                                        value = state.hoursText,
                                        onValueChange = viewModel::onHoursChanged,
                                        label = { Text(stringResource(R.string.form_hours_label)) },
                                        placeholder = { Text(stringResource(R.string.form_hours_hint)) },
                                        suffix = { Text(stringResource(R.string.form_hours_suffix)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        isError = state.hoursError != null,
                                        supportingText = {
                                            val err = state.hoursError
                                            Text(
                                                text = if (err != null) {
                                                    stringResource(err)
                                                } else {
                                                    stringResource(R.string.form_hours_helper)
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("device_hours_input")
                                    )

                                    Text(
                                        text = stringResource(
                                            R.string.form_hours_slider_label,
                                            IdNumber.formatDecimal(state.hoursSlider.toDouble())
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = state.hoursSlider,
                                        onValueChange = viewModel::onHoursSliderChanged,
                                        valueRange = 0f..24f,
                                        steps = 47,
                                        colors = SliderDefaults.colors(
                                            thumbColor = MaterialTheme.colorScheme.primary,
                                            activeTrackColor = MaterialTheme.colorScheme.primary,
                                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainer
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("device_hours_slider")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.daysText,
                                        onValueChange = viewModel::onDaysChanged,
                                        label = { Text(stringResource(R.string.form_days_label)) },
                                        suffix = { Text(stringResource(R.string.form_days_suffix)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        isError = state.daysError != null,
                                        supportingText = state.daysError?.let { err ->
                                            { Text(stringResource(err)) }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("device_days_input")
                                    )

                                    OutlinedTextField(
                                        value = state.standbyText,
                                        onValueChange = viewModel::onStandbyChanged,
                                        label = { Text(stringResource(R.string.form_standby_label)) },
                                        suffix = { Text(stringResource(R.string.form_watt_suffix)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        isError = state.standbyError != null,
                                        supportingText = {
                                            val err = state.standbyError
                                            Text(
                                                text = if (err != null) {
                                                    stringResource(err)
                                                } else {
                                                    stringResource(R.string.form_standby_helper)
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("device_standby_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = state.notes,
                                    onValueChange = viewModel::onNotesChanged,
                                    label = { Text(stringResource(R.string.form_notes_label)) },
                                    placeholder = { Text(stringResource(R.string.form_notes_hint)) },
                                    minLines = 2,
                                    maxLines = 3,
                                    isError = state.notesError != null,
                                    supportingText = {
                                        val err = state.notesError
                                        Text(
                                            text = if (err != null) {
                                                stringResource(err)
                                            } else {
                                                stringResource(
                                                    R.string.form_notes_counter,
                                                    state.notes.length
                                                )
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("device_notes_input")
                                )
                            }
                        }

                        // Light green 3-metric preview card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Eco,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = stringResource(
                                        R.string.form_preview_3,
                                        IdNumber.formatDecimal(state.previewKwh),
                                        IdNumber.formatRupiah(state.previewCost),
                                        IdNumber.formatDecimal(state.previewCo2)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.testTag("device_preview_text")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Button(
                        onClick = viewModel::save,
                        enabled = !state.saving,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                            .height(50.dp)
                            .testTag("save_device_button")
                    ) {
                        if (state.saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.form_save),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
