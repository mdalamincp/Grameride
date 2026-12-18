package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvailabilityStatus
import com.example.data.DriverListing
import com.example.data.GramRideRepository
import com.example.data.UiState
import com.example.data.VehicleType
import com.example.ui.components.AvailabilityBadge
import com.example.ui.components.vehicleIcon
import com.example.ui.components.vehicleLabelRes
import com.example.ui.components.vehicleVisualStyle

@Composable
fun DriverHubScreen(
    myDriversUiState: UiState<List<DriverListing>>,
    isSaving: Boolean,
    openEditorTrigger: Int,
    onSaveDriver: (
        existingId: String?,
        driverName: String,
        standPhone: String,
        vehicleType: VehicleType,
        standName: String,
        vehicleLabel: String,
        seatCount: Long,
        fareNote: String,
        routeNote: String,
        availability: AvailabilityStatus,
        published: Boolean,
        onComplete: () -> Unit,
    ) -> Unit,
    onUpdateAvailability: (String, AvailabilityStatus, Boolean) -> Unit,
    onDeleteDriver: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingDriver by remember { mutableStateOf<DriverListing?>(null) }
    var showEditor by remember(openEditorTrigger) {
        mutableStateOf(openEditorTrigger > 0)
    }
    var driverToDelete by remember { mutableStateOf<DriverListing?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.driver_hub_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = stringResource(R.string.driver_hub_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Button(
                            onClick = {
                                editingDriver = null
                                showEditor = true
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_driver_vehicle_button"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.add_vehicle_cta))
                        }
                    }
                }
            }

            when (myDriversUiState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = myDriversUiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (myDriversUiState.data.isEmpty()) {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.empty_my_vehicles_title),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = stringResource(R.string.empty_my_vehicles_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = myDriversUiState.data,
                            key = { it.id },
                        ) { driver ->
                            MyDriverManageCard(
                                driver = driver,
                                onStatusSelect = { status ->
                                    onUpdateAvailability(driver.id, status, driver.published)
                                },
                                onVisibilityToggle = { published ->
                                    onUpdateAvailability(driver.id, driver.parsedAvailability, published)
                                },
                                onEdit = {
                                    editingDriver = driver
                                    showEditor = true
                                },
                                onDelete = { driverToDelete = driver },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showEditor) {
        DriverEditorSheet(
            initial = editingDriver,
            isSaving = isSaving,
            onDismiss = { showEditor = false },
            onSave = { name, phone, type, stand, label, seats, fare, route, availability, published ->
                onSaveDriver(
                    editingDriver?.id,
                    name,
                    phone,
                    type,
                    stand,
                    label,
                    seats,
                    fare,
                    route,
                    availability,
                    published,
                ) {
                    showEditor = false
                }
            },
        )
    }

    val pendingDelete = driverToDelete
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { driverToDelete = null },
            title = { Text(stringResource(R.string.confirm_delete_title)) },
            text = { Text(stringResource(R.string.confirm_delete_body, pendingDelete.driverName)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDriver(pendingDelete.id)
                        driverToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { driverToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun MyDriverManageCard(
    driver: DriverListing,
    onStatusSelect: (AvailabilityStatus) -> Unit,
    onVisibilityToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val style = vehicleVisualStyle(driver.parsedVehicleType)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = style.containerColor,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = vehicleIcon(driver.parsedVehicleType),
                                contentDescription = null,
                                tint = style.contentColor,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            text = driver.driverName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${vehicleLabelRes(driver.parsedVehicleType)} • ${driver.standPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AvailabilityBadge(status = driver.parsedAvailability)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = driver.standName,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AvailabilityStatus.entries.forEach { status ->
                    val selected = driver.parsedAvailability == status
                    val label = when (status) {
                        AvailabilityStatus.AVAILABLE -> stringResource(R.string.status_available)
                        AvailabilityStatus.ON_TRIP -> stringResource(R.string.status_on_trip)
                        AvailabilityStatus.OFFLINE -> stringResource(R.string.status_offline)
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { onStatusSelect(status) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (driver.published) {
                            stringResource(R.string.listed_in_directory)
                        } else {
                            stringResource(R.string.hidden_from_directory)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Switch(
                    checked = driver.published,
                    onCheckedChange = onVisibilityToggle,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.edit))
                }
                FilledTonalButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.delete))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DriverEditorSheet(
    initial: DriverListing?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        driverName: String,
        standPhone: String,
        vehicleType: VehicleType,
        standName: String,
        vehicleLabel: String,
        seatCount: Long,
        fareNote: String,
        routeNote: String,
        availability: AvailabilityStatus,
        published: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var driverName by remember(initial) { mutableStateOf(initial?.driverName ?: "") }
    var standPhone by remember(initial) { mutableStateOf(initial?.standPhone ?: "") }
    var vehicleType by remember(initial) { mutableStateOf(initial?.parsedVehicleType ?: VehicleType.CNG) }
    var standName by remember(initial) { mutableStateOf(initial?.standName ?: "") }
    var vehicleLabel by remember(initial) { mutableStateOf(initial?.vehicleLabel ?: "") }
    var seatCount by remember(initial) { mutableLongStateOf(initial?.seatCount ?: 3L) }
    var fareNote by remember(initial) { mutableStateOf(initial?.fareNote ?: "") }
    var routeNote by remember(initial) { mutableStateOf(initial?.routeNote ?: "") }
    var availability by remember(initial) {
        mutableStateOf(initial?.parsedAvailability ?: AvailabilityStatus.AVAILABLE)
    }
    var published by remember(initial) { mutableStateOf(initial?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val errName = stringResource(R.string.validation_name)
    val errPhone = stringResource(R.string.validation_phone)
    val errStand = stringResource(R.string.validation_stand)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (initial == null) {
                    stringResource(R.string.new_vehicle_title)
                } else {
                    stringResource(R.string.edit_vehicle_title)
                },
                style = MaterialTheme.typography.headlineSmall,
            )

            Text(
                text = stringResource(R.string.field_vehicle_type),
                style = MaterialTheme.typography.labelLarge,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VehicleType.entries.forEach { type ->
                    val selected = vehicleType == type
                    FilledTonalButton(
                        onClick = {
                            vehicleType = type
                            if (initial == null) {
                                seatCount = when (type) {
                                    VehicleType.RICKSHAW -> 2L
                                    VehicleType.CNG -> 3L
                                    VehicleType.PRIVATE_CAR -> 4L
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("editor_vehicle_${type.name.lowercase()}"),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        ),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = vehicleIcon(type),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = vehicleLabelRes(type),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = driverName,
                onValueChange = { if (it.length <= 60) driverName = it },
                label = { Text(stringResource(R.string.field_driver_name)) },
                placeholder = { Text(stringResource(R.string.field_driver_name_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_driver_name"),
            )

            OutlinedTextField(
                value = standPhone,
                onValueChange = { if (it.length <= 20) standPhone = it },
                label = { Text(stringResource(R.string.field_phone)) },
                placeholder = { Text(stringResource(R.string.field_phone_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_driver_phone"),
            )

            OutlinedTextField(
                value = standName,
                onValueChange = { if (it.length <= 80) standName = it },
                label = { Text(stringResource(R.string.field_stand_name)) },
                placeholder = { Text(stringResource(R.string.field_stand_name_hint)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_stand_name"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.field_seats),
                    style = MaterialTheme.typography.titleSmall,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { if (seatCount > 1L) seatCount -= 1L },
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease seats")
                    }
                    Text(
                        text = seatCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = { if (seatCount < 12L) seatCount += 1L },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase seats")
                    }
                }
            }

            OutlinedTextField(
                value = vehicleLabel,
                onValueChange = { if (it.length <= 40) vehicleLabel = it },
                label = { Text(stringResource(R.string.field_vehicle_label)) },
                placeholder = { Text(stringResource(R.string.field_vehicle_label_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = fareNote,
                onValueChange = { if (it.length <= 60) fareNote = it },
                label = { Text(stringResource(R.string.field_fare_note)) },
                placeholder = { Text(stringResource(R.string.field_fare_note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = routeNote,
                onValueChange = { if (it.length <= 120) routeNote = it },
                label = { Text(stringResource(R.string.field_route_note)) },
                placeholder = { Text(stringResource(R.string.field_route_note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Button(
                onClick = {
                    val cleanName = driverName.trim()
                    val cleanPhone = standPhone.trim()
                    val cleanStand = standName.trim()
                    when {
                        cleanName.length !in 2..60 -> validationError = errName
                        cleanPhone.length !in 6..20 || !GramRideRepository.PHONE_REGEX.matches(cleanPhone) ->
                            validationError = errPhone
                        cleanStand.length !in 2..80 -> validationError = errStand
                        else -> {
                            validationError = null
                            onSave(
                                cleanName,
                                cleanPhone,
                                vehicleType,
                                cleanStand,
                                vehicleLabel.trim(),
                                seatCount,
                                fareNote.trim(),
                                routeNote.trim(),
                                availability,
                                published,
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_driver_listing_button"),
                shape = MaterialTheme.shapes.large,
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.save_listing))
                }
            }
        }
    }
}
