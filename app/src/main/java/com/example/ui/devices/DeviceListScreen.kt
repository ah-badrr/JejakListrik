package com.example.ui.devices

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Device
import com.example.ui.components.CategoryPill
import com.example.ui.components.JejakCard
import com.example.ui.components.JejakEmptyDevicesCard
import com.example.ui.components.JejakErrorCard
import com.example.ui.components.JejakLoadingSkeleton
import com.example.ui.components.categoryVisual
import com.example.util.IdNumber
import com.example.util.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceListScreen(
    viewModel: DeviceListViewModel,
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onDeviceClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val event by viewModel.event.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteDevice by remember { mutableStateOf<Device?>(null) }

    LaunchedEffect(event) {
        when (val ev = event) {
            is DeviceListEvent.Deleted -> {
                viewModel.consumeEvent()
                val res = snackbarHostState.showSnackbar(
                    message = context.getString(R.string.msg_deleted),
                    actionLabel = context.getString(R.string.action_undo),
                    duration = SnackbarDuration.Short
                )
                if (res == SnackbarResult.ActionPerformed) {
                    viewModel.undoDelete()
                }
            }
            is DeviceListEvent.Restored -> {
                viewModel.consumeEvent()
                snackbarHostState.showSnackbar(
                    message = context.getString(
                        if (ev.queued) R.string.msg_saved_offline else R.string.msg_restored
                    )
                )
            }
            is DeviceListEvent.Error -> {
                viewModel.consumeEvent()
                snackbarHostState.showSnackbar(context.getString(ev.messageRes))
            }
            null -> Unit
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Scaffold(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0.dp),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (uiState !is UiState.Empty) {
                    ExtendedFloatingActionButton(
                        onClick = onAddClick,
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null
                            )
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.devices_add_fab),
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("add_device_fab")
                    )
                }
            },
            bottomBar = {
                val successData = (uiState as? UiState.Success)?.data
                if (successData != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 0.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.devices_total_bar_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(
                                        R.string.devices_total_bar_value,
                                        IdNumber.formatDecimal(successData.totalKwh),
                                        IdNumber.formatRupiah(successData.totalCost)
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("devices_total_bar_value")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.devices_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val subtitleText = when (val s = uiState) {
                        is UiState.Success -> stringResource(
                            R.string.devices_summary,
                            s.data.rows.size,
                            IdNumber.formatDecimal(s.data.totalKwh)
                        )
                        is UiState.Empty -> stringResource(
                            R.string.devices_summary,
                            0,
                            IdNumber.formatDecimal(0.0)
                        )
                        else -> ""
                    }
                    if (subtitleText.isNotEmpty()) {
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (val current = uiState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            JejakLoadingSkeleton(cardCount = 3)
                        }
                    }

                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            JejakErrorCard(
                                message = stringResource(current.messageRes),
                                onRetry = viewModel::retry
                            )
                        }
                    }

                    is UiState.Empty -> {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            JejakEmptyDevicesCard(
                                message = stringResource(R.string.devices_empty_message),
                                onAddClick = onAddClick
                            )
                        }
                    }

                    is UiState.Success -> {
                        val data = current.data
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = data.searchQuery,
                                onValueChange = viewModel::setSearchQuery,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.devices_search_placeholder),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    if (data.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { viewModel.setSearchQuery("") },
                                            modifier = Modifier.testTag("devices_search_clear")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Clear,
                                                contentDescription = stringResource(R.string.devices_search_clear)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("devices_search_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SortChip(
                                    label = stringResource(R.string.devices_sort_most_wasteful),
                                    selected = data.sortMode == SortMode.MOST_WASTEFUL,
                                    onClick = { viewModel.setSortMode(SortMode.MOST_WASTEFUL) },
                                    modifier = Modifier.testTag("sort_most_wasteful")
                                )
                                SortChip(
                                    label = stringResource(R.string.devices_sort_name),
                                    selected = data.sortMode == SortMode.NAME,
                                    onClick = { viewModel.setSortMode(SortMode.NAME) },
                                    modifier = Modifier.testTag("sort_name")
                                )
                                SortChip(
                                    label = stringResource(R.string.devices_sort_newest),
                                    selected = data.sortMode == SortMode.NEWEST,
                                    onClick = { viewModel.setSortMode(SortMode.NEWEST) },
                                    modifier = Modifier.testTag("sort_newest")
                                )
                            }
                        }

                        if (data.rows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                JejakCard {
                                    Text(
                                        text = stringResource(R.string.devices_no_match),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 88.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = data.rows,
                                    key = { it.device.id }
                                ) { row ->
                                    DeviceRowCard(
                                        row = row,
                                        onClick = { onDeviceClick(row.device.id) },
                                        onEditClick = { onEditClick(row.device.id) },
                                        onDeleteClick = { pendingDeleteDevice = row.device }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val toDelete = pendingDeleteDevice
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteDevice = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_message, toDelete.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteDevice = null },
                    modifier = Modifier.testTag("list_cancel_delete_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteDevice = null
                        viewModel.deleteDevice(toDelete)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("list_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            }
        )
    }
}

@Composable
private fun SortChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceRowCard(
    row: DeviceRow,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val d = row.device
    val visual = categoryVisual(d.category)
    var menuExpanded by remember { mutableStateOf(false) }

    JejakCard(
        onClick = onClick,
        modifier = Modifier.testTag("device_card_${d.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(visual.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = visual.contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = d.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CategoryPill(category = d.category)
                }
                Text(
                    text = stringResource(
                        R.string.device_spec_full,
                        d.watt,
                        d.quantity,
                        IdNumber.formatDecimal(d.hoursPerDay),
                        d.daysPerMonth
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (d.standbyWatt > 0.0) {
                    Text(
                        text = stringResource(
                            R.string.device_standby_badge,
                            IdNumber.formatDecimal(d.standbyWatt)
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(
                        R.string.device_kwh_short,
                        IdNumber.formatDecimal(row.monthlyKwh)
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = IdNumber.formatRupiah(row.monthlyCost),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("device_menu_${d.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.devices_more_actions),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.action_edit)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onEditClick()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    }
}
