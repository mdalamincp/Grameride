package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvailabilityStatus
import com.example.data.DriverListing
import com.example.data.UiState
import com.example.data.VehicleType
import com.example.ui.RideFilterState
import com.example.ui.components.DriverDetailSheet
import com.example.ui.components.DriverDirectoryCard
import com.example.ui.components.FareEstimatorDialog
import com.example.ui.components.copyPhoneToClipboard
import com.example.ui.components.dialDriverNumber
import com.example.ui.components.shareDriverContact
import com.example.ui.components.vehicleIcon
import com.example.ui.components.vehicleLabelRes

@Composable
fun FindRideScreen(
    driversUiState: UiState<List<DriverListing>>,
    filteredDrivers: List<DriverListing>,
    availableStands: List<String>,
    favoriteIds: Set<String>,
    filterState: RideFilterState,
    onSearchChange: (String) -> Unit,
    onSelectVehicleType: (VehicleType?) -> Unit,
    onSelectStand: (String?) -> Unit,
    onToggleAvailableOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onCallDriver: (DriverListing, String) -> Unit,
    onToggleFavorite: (DriverListing, Boolean) -> Unit,
    onGoToDriverHub: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedDriver by remember { mutableStateOf<DriverListing?>(null) }
    var showFareGuide by remember { mutableStateOf(false) }

    val allDrivers = (driversUiState as? UiState.Success)?.data ?: emptyList()
    val availableCount = remember(allDrivers) {
        allDrivers.count { it.parsedAvailability == AvailabilityStatus.AVAILABLE }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val columns = if (maxWidth >= 680.dp) 2 else 1

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .widthIn(max = 980.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                VillageHeroCard(
                    availableCount = availableCount,
                    rickshawCount = allDrivers.count { it.parsedVehicleType == VehicleType.RICKSHAW },
                    cngCount = allDrivers.count { it.parsedVehicleType == VehicleType.CNG },
                    carCount = allDrivers.count { it.parsedVehicleType == VehicleType.PRIVATE_CAR },
                    onOpenFareGuide = { showFareGuide = true },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = filterState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(stringResource(R.string.search_drivers_hint)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_drivers_input"),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = filterState.selectedVehicleType == null,
                                onClick = { onSelectVehicleType(null) },
                                label = { Text(stringResource(R.string.vehicle_all)) },
                                modifier = Modifier.testTag("filter_chip_all"),
                            )
                        }
                        items(VehicleType.entries) { type ->
                            val selected = filterState.selectedVehicleType == type
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onSelectVehicleType(if (selected) null else type)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = vehicleIcon(type),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(vehicleLabelRes(type)) },
                                modifier = Modifier.testTag("filter_chip_${type.name.lowercase()}"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = filterState.availableOnly,
                                onClick = onToggleAvailableOnly,
                                leadingIcon = if (filterState.availableOnly) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else null,
                                label = { Text(stringResource(R.string.filter_available_only)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.testTag("filter_chip_available_only"),
                            )
                        }
                    }

                    if (availableStands.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = filterState.selectedStand == null,
                                    onClick = { onSelectStand(null) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text(stringResource(R.string.stand_all)) },
                                )
                            }
                            items(availableStands) { stand ->
                                val selected = filterState.selectedStand.equals(stand, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectStand(if (selected) null else stand) },
                                    label = { Text(stand) },
                                )
                            }
                        }
                    }
                }
            }

            when (driversUiState) {
                is UiState.Loading -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.loading_directory),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = driversUiState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (allDrivers.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyDirectoryCard(
                                title = stringResource(R.string.empty_rides_title),
                                subtitle = stringResource(R.string.empty_rides_subtitle),
                                actionLabel = stringResource(R.string.register_first_driver),
                                isFilterReset = false,
                                onAction = onGoToDriverHub,
                            )
                        }
                    } else if (filteredDrivers.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyDirectoryCard(
                                title = stringResource(R.string.empty_filter_title),
                                subtitle = stringResource(R.string.empty_filter_subtitle),
                                actionLabel = stringResource(R.string.clear_filters),
                                isFilterReset = true,
                                onAction = onClearFilters,
                            )
                        }
                    } else {
                        items(
                            items = filteredDrivers,
                            key = { it.id },
                        ) { driver ->
                            val isFav = favoriteIds.contains(driver.id)
                            DriverDirectoryCard(
                                driver = driver,
                                isFavorite = isFav,
                                onToggleFavorite = { onToggleFavorite(driver, isFav) },
                                onCallClick = {
                                    onCallDriver(driver, "")
                                    dialDriverNumber(context, driver.standPhone) {
                                        onShowMessage(context.getString(R.string.dialer_unavailable))
                                    }
                                },
                                onCardClick = { selectedDriver = driver },
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val activeDriver = selectedDriver
    if (activeDriver != null) {
        val isFav = favoriteIds.contains(activeDriver.id)
        DriverDetailSheet(
            driver = activeDriver,
            isFavorite = isFav,
            onDismiss = { selectedDriver = null },
            onCallWithNote = { note ->
                onCallDriver(activeDriver, note)
                selectedDriver = null
                dialDriverNumber(context, activeDriver.standPhone) {
                    onShowMessage(context.getString(R.string.dialer_unavailable))
                }
            },
            onToggleFavorite = { onToggleFavorite(activeDriver, isFav) },
            onCopyPhone = {
                copyPhoneToClipboard(context, activeDriver.standPhone)
                onShowMessage(context.getString(R.string.phone_copied))
            },
            onShareContact = { shareDriverContact(context, activeDriver) },
        )
    }

    if (showFareGuide) {
        FareEstimatorDialog(onDismiss = { showFareGuide = false })
    }
}

@Composable
private fun VillageHeroCard(
    availableCount: Int,
    rickshawCount: Int,
    cngCount: Int,
    carCount: Int,
    onOpenFareGuide: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_village_hero),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.12f),
                                Color.Black.copy(alpha = 0.72f),
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.hero_available_count, availableCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                    Text(
                        text = "Rickshaw: $rickshawCount  •  CNG: $cngCount  •  Car: $carCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }

                Surface(
                    onClick = onOpenFareGuide,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("hero_fare_guide_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.fare_guide_button),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDirectoryCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    isFilterReset: Boolean,
    onAction: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_stand),
                contentDescription = stringResource(R.string.cd_empty_stand),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(MaterialTheme.shapes.large),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (isFilterReset) {
                OutlinedButton(
                    onClick = onAction,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(actionLabel)
                }
            } else {
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_register_driver_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}
