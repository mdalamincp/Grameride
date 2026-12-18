package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AirlineSeatReclineNormal
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvailabilityStatus
import com.example.data.DriverListing
import com.example.data.VehicleType
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberOnContainer
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.AvailableGreen
import com.example.ui.theme.AvailableGreenBg
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.OfflineGray
import com.example.ui.theme.OfflineGrayBg
import com.example.ui.theme.OnTripAmber
import com.example.ui.theme.OnTripAmberBg
import com.example.ui.theme.SlateBlueContainer
import com.example.ui.theme.SlateBlueOnContainer
import com.example.ui.theme.SlateBlueTertiary
import kotlin.math.roundToInt

fun dialDriverNumber(
    context: Context,
    phoneNumber: String,
    onDialerUnavailable: () -> Unit,
) {
    val sanitized = phoneNumber.filter { it.isDigit() || it == '+' }
    if (sanitized.isBlank()) {
        onDialerUnavailable()
        return
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onDialerUnavailable()
    }
}

fun copyPhoneToClipboard(context: Context, phoneNumber: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Driver Phone", phoneNumber))
}

fun shareDriverContact(context: Context, driver: DriverListing) {
    val text = "${driver.driverName} (${vehicleDisplayName(context, driver.parsedVehicleType)}) - ${driver.standName}. Call: ${driver.standPhone}"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        type = "text/plain"
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, driver.driverName))
    } catch (_: ActivityNotFoundException) {
        // Ignore if no share target
    }
}

fun vehicleDisplayName(context: Context, type: VehicleType): String = when (type) {
    VehicleType.RICKSHAW -> context.getString(R.string.vehicle_rickshaw)
    VehicleType.CNG -> context.getString(R.string.vehicle_cng)
    VehicleType.PRIVATE_CAR -> context.getString(R.string.vehicle_private_car)
}

@Composable
fun vehicleLabelRes(type: VehicleType): String = when (type) {
    VehicleType.RICKSHAW -> stringResource(R.string.vehicle_rickshaw)
    VehicleType.CNG -> stringResource(R.string.vehicle_cng)
    VehicleType.PRIVATE_CAR -> stringResource(R.string.vehicle_private_car)
}

fun vehicleIcon(type: VehicleType): ImageVector = when (type) {
    VehicleType.RICKSHAW -> Icons.Rounded.PedalBike
    VehicleType.CNG -> Icons.Rounded.ElectricRickshaw
    VehicleType.PRIVATE_CAR -> Icons.Rounded.DirectionsCar
}

data class VehicleVisualStyle(
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color,
)

fun vehicleVisualStyle(type: VehicleType): VehicleVisualStyle = when (type) {
    VehicleType.RICKSHAW -> VehicleVisualStyle(
        containerColor = AmberContainer,
        contentColor = AmberOnContainer,
        accentColor = AmberSecondary,
    )
    VehicleType.CNG -> VehicleVisualStyle(
        containerColor = EmeraldContainer,
        contentColor = EmeraldOnContainer,
        accentColor = EmeraldPrimary,
    )
    VehicleType.PRIVATE_CAR -> VehicleVisualStyle(
        containerColor = SlateBlueContainer,
        contentColor = SlateBlueOnContainer,
        accentColor = SlateBlueTertiary,
    )
}

@Composable
fun AvailabilityBadge(status: AvailabilityStatus, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when (status) {
        AvailabilityStatus.AVAILABLE -> Triple(
            AvailableGreenBg,
            AvailableGreen,
            stringResource(R.string.status_available)
        )
        AvailabilityStatus.ON_TRIP -> Triple(
            OnTripAmberBg,
            OnTripAmber,
            stringResource(R.string.status_on_trip)
        )
        AvailabilityStatus.OFFLINE -> Triple(
            OfflineGrayBg,
            OfflineGray,
            stringResource(R.string.status_offline)
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun DriverDirectoryCard(
    driver: DriverListing,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onCallClick: () -> Unit,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = vehicleVisualStyle(driver.parsedVehicleType)
    val isAvailable = driver.parsedAvailability == AvailabilityStatus.AVAILABLE

    Card(
        onClick = onCardClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("driver_card_${driver.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isAvailable) {
                style.accentColor.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = vehicleIcon(driver.parsedVehicleType),
                                contentDescription = vehicleLabelRes(driver.parsedVehicleType),
                                tint = style.contentColor,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = driver.driverName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = style.containerColor.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = vehicleLabelRes(driver.parsedVehicleType),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.contentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (driver.vehicleLabel.isNotBlank()) {
                                Text(
                                    text = driver.vehicleLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("favorite_button_${driver.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = driver.standName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                AvailabilityBadge(status = driver.parsedAvailability)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${stringResource(R.string.seats_label, driver.seatCount.toInt())}  •  ${driver.fareNote.ifBlank { stringResource(R.string.fare_negotiable) }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = driver.standPhone,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Button(
                    onClick = onCallClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("call_driver_button_${driver.id}"),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.call_driver),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriverDetailSheet(
    driver: DriverListing,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onCallWithNote: (String) -> Unit,
    onToggleFavorite: () -> Unit,
    onCopyPhone: () -> Unit,
    onShareContact: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickupNote by remember(driver.id) { mutableStateOf("") }
    val style = vehicleVisualStyle(driver.parsedVehicleType)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = style.containerColor,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = vehicleIcon(driver.parsedVehicleType),
                                contentDescription = null,
                                tint = style.contentColor,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = driver.driverName,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = vehicleLabelRes(driver.parsedVehicleType),
                                style = MaterialTheme.typography.labelLarge,
                                color = style.accentColor,
                            )
                            AvailabilityBadge(status = driver.parsedAvailability)
                        }
                    }
                }

                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_favorite_toggle),
                        tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailInfoRow(
                    icon = Icons.Rounded.LocationOn,
                    label = "Stand / Village",
                    value = driver.standName,
                )
                DetailInfoRow(
                    icon = Icons.Rounded.Call,
                    label = "Phone Number",
                    value = driver.standPhone,
                )
                DetailInfoRow(
                    icon = Icons.Rounded.AirlineSeatReclineNormal,
                    label = "Capacity",
                    value = stringResource(R.string.seats_label, driver.seatCount.toInt()) +
                        if (driver.vehicleLabel.isNotBlank()) " • ${driver.vehicleLabel}" else "",
                )
                DetailInfoRow(
                    icon = Icons.Rounded.Payments,
                    label = "Fare Guidance",
                    value = driver.fareNote.ifBlank { stringResource(R.string.fare_negotiable) },
                )
                if (driver.routeNote.isNotBlank()) {
                    DetailInfoRow(
                        icon = Icons.Rounded.Route,
                        label = "Routes & Hours",
                        value = driver.routeNote,
                    )
                }
            }

            OutlinedTextField(
                value = pickupNote,
                onValueChange = { if (it.length <= 120) pickupNote = it },
                label = { Text(stringResource(R.string.pickup_note_label)) },
                placeholder = { Text(stringResource(R.string.pickup_note_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyPhone,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_phone))
                }
                FilledTonalButton(
                    onClick = onShareContact,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.share_contact))
                }
            }

            Button(
                onClick = { onCallWithNote(pickupNote) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("sheet_call_now_button"),
                shape = MaterialTheme.shapes.large,
            ) {
                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.call_now),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun FareEstimatorDialog(onDismiss: () -> Unit) {
    var selectedType by remember { mutableStateOf(VehicleType.CNG) }
    var distanceKm by remember { mutableFloatStateOf(4f) }

    val km = distanceKm.roundToInt().coerceAtLeast(1)
    val (minFare, maxFare) = when (selectedType) {
        VehicleType.RICKSHAW -> (15 + km * 15) to (20 + km * 22)
        VehicleType.CNG -> (30 + km * 20) to (40 + km * 30)
        VehicleType.PRIVATE_CAR -> (120 + km * 45) to (180 + km * 65)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.fare_guide_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.fare_guide_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VehicleType.entries.forEach { type ->
                        val selected = selectedType == type
                        FilledTonalButton(
                            onClick = { selectedType = type },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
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
                            Text(
                                text = vehicleLabelRes(type),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = stringResource(R.string.fare_distance_label, km),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Slider(
                        value = distanceKm,
                        onValueChange = { distanceKm = it },
                        valueRange = 1f..25f,
                        steps = 23,
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.fare_estimate_range, minFare, maxFare),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
