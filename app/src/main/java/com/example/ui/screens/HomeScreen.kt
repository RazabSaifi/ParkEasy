package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ParkingSpace
import com.example.data.model.User
import com.example.data.util.IndianLocations
import com.example.data.util.LocationUtils
import com.example.data.util.UserLocation
import com.example.ui.components.LocationSelectorTriggerButton
import com.example.ui.components.SearchableLocationSelectorModal
import com.example.ui.components.ParkingCard
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.Slate600

@Composable
fun HomeScreen(
    user: User?,
    spaces: List<ParkingSpace>,
    onSearch: (String) -> Unit,
    query: String,
    onClearFilters: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onViewDetails: (Long) -> Unit,
    onBookNow: (Long) -> Unit,
    onExploreAll: () -> Unit,
    onListSpace: () -> Unit,
    modifier: Modifier = Modifier,
    userLocation: UserLocation? = null,
    onNearMeClick: (Double?) -> Unit = {},
    onChangeLocation: (UserLocation) -> Unit = {},
    onRequestGpsLocation: () -> Unit = {},
    isLocating: Boolean = false,
    getDistanceString: ((ParkingSpace) -> String)? = null,
    getWalkingTimeString: ((ParkingSpace) -> String)? = null
) {
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val strings = LocalStrings.current
    var showLocationDialog by remember { mutableStateOf(false) }
    var selectedCategory by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("All") }

    var homeState by remember { mutableStateOf(IndianLocations.findStateForCity(userLocation?.city ?: "Bengaluru") ?: "Karnataka") }
    var homeCity by remember { mutableStateOf(userLocation?.city ?: "Bengaluru") }
    var showHomeStatePicker by remember { mutableStateOf(false) }
    var showHomeCityPicker by remember { mutableStateOf(false) }

    val filterPills = remember(strings) {
        listOf(
            "All" to strings.categoryAll,
            "Covered" to strings.categoryCovered,
            "EV Charging" to strings.categoryEvCharging,
            "Under ₹50" to strings.categoryUnder50,
            "24/7 Access" to strings.category24x7
        )
    }

    if (showLocationDialog) {
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = PrimaryBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Select Location", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            },
            text = {
                Column {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onRequestGpsLocation()
                                showLocationDialog = false
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NearMe,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Use Exact GPS Location",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = PrimaryBlue
                                )
                                Text(
                                    text = "Detect State, City & Area instantly",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Location Hierarchy (State → City):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Dependent State & City Selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LocationSelectorTriggerButton(
                            label = "State",
                            selectedValue = homeState,
                            placeholder = "Select State",
                            onClick = { showHomeStatePicker = true },
                            modifier = Modifier.weight(1f)
                        )

                        LocationSelectorTriggerButton(
                            label = "City",
                            selectedValue = homeCity,
                            placeholder = "Select City",
                            onClick = { showHomeCityPicker = true },
                            enabled = homeState.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Or choose a popular city/area:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LocationUtils.popularLocations.forEach { loc ->
                        val isCurrent = loc.id == userLocation?.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    homeCity = loc.city
                                    homeState = IndianLocations.findStateForCity(loc.city) ?: "Karnataka"
                                    onChangeLocation(loc)
                                    showLocationDialog = false
                                }
                                .padding(vertical = 6.dp)
                        ) {
                            RadioButton(
                                selected = isCurrent,
                                onClick = {
                                    homeCity = loc.city
                                    homeState = IndianLocations.findStateForCity(loc.city) ?: "Karnataka"
                                    onChangeLocation(loc)
                                    showLocationDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = loc.name,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = if (isCurrent) PrimaryBlue else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${loc.locality}, ${loc.city}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showHomeStatePicker) {
        SearchableLocationSelectorModal(
            title = "Select State",
            subtitle = "Country: India (🇮🇳)",
            items = IndianLocations.getAllStates(),
            selectedItem = homeState,
            onItemSelected = { selectedState ->
                homeState = selectedState
                val cities = IndianLocations.getCitiesForState(selectedState)
                if (!IndianLocations.isValidCityForState(selectedState, homeCity)) {
                    homeCity = cities.firstOrNull() ?: ""
                }
            },
            onDismiss = { showHomeStatePicker = false },
            placeholderSearch = "Search state..."
        )
    }

    if (showHomeCityPicker) {
        val citiesInSelectedState = remember(homeState) {
            IndianLocations.getCitiesForState(homeState)
        }
        SearchableLocationSelectorModal(
            title = "Select City in $homeState",
            subtitle = "Showing cities belonging to $homeState",
            items = citiesInSelectedState,
            selectedItem = homeCity,
            onItemSelected = { selectedCity ->
                homeCity = selectedCity
                val newLoc = UserLocation(
                    id = "custom_${selectedCity.lowercase()}",
                    name = selectedCity,
                    locality = selectedCity,
                    city = selectedCity,
                    latitude = if (selectedCity == "Noida" || selectedCity == "Ghaziabad") 28.6738 else 12.9716,
                    longitude = if (selectedCity == "Noida" || selectedCity == "Ghaziabad") 77.4912 else 77.5946
                )
                onChangeLocation(newLoc)
            },
            onDismiss = { showHomeCityPicker = false },
            placeholderSearch = "Search city in $homeState..."
        )
    }

    val filteredSpaces = remember(spaces, selectedCategory) {
        when (selectedCategory) {
            "Covered" -> spaces.filter { it.isCovered }
            "EV Charging" -> spaces.filter { it.hasEvCharging }
            "Under ₹50" -> spaces.filter { it.hourlyPrice <= 50.0 }
            "24/7 Access" -> spaces.filter { it.has24x7Access }
            else -> spaces
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(bottom = 16.dp)
            .testTag("home_screen")
    ) {
        // Top Search Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Location Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { showLocationDialog = true }
                        .testTag("home_location_selector")
                ) {
                    Icon(
                        imageVector = Icons.Default.GpsFixed,
                        contentDescription = "Location",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = userLocation?.locality ?: "Indiranagar, Bengaluru",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Title: Where do you want to park?
                Text(
                    text = strings.whereToPark,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                        lineHeight = 32.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Search Bar with Filter Icon
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_bar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (query.isBlank()) searchFocus.requestFocus()
                                else focusManager.clearFocus()
                            },
                            modifier = Modifier.testTag("home_search_btn")
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryBlue)
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = onSearch,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Done
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onDone = { focusManager.clearFocus() },
                                onSearch = { focusManager.clearFocus() }
                            ),
                            placeholder = {
                                Text(
                                    strings.searchPlaceholder,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocus)
                                .testTag("home_search_input")
                        )
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onSearch("")
                                },
                                modifier = Modifier.size(48.dp).testTag("home_search_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onOpenFilterSheet()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = "Filters",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Category Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterPills.forEach { (categoryKey, categoryLabel) ->
                        val isSelected = selectedCategory == categoryKey
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .clickable {
                                    selectedCategory = categoryKey
                                }
                                .testTag("home_filter_pill_$categoryKey")
                        ) {
                            Text(
                                text = categoryLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section Title: Featured spots / See all
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "${strings.popularParkingSpots} (${filteredSpaces.size})",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.viewAll,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onExploreAll)
                        .padding(vertical = 16.dp, horizontal = 8.dp)
                        .testTag("home_see_all")
                )
            }
        }

        if (filteredSpaces.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp).testTag("home_empty"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No matching parking spaces", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        selectedCategory = "All"
                        onClearFilters()
                    }) { Text(strings.clearFilters) }
                }
            }
        }

        items(filteredSpaces, key = { space -> space.id }) { space ->
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                ParkingCard(
                    space = space,
                    onViewDetails = { onViewDetails(space.id) },
                    onBookNow = { onBookNow(space.id) },
                    distanceText = getDistanceString?.invoke(space),
                    walkTimeText = getWalkingTimeString?.invoke(space)
                )
            }
        }

        // Host Earn Promo
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .clickable(onClick = onListSpace)
                    .testTag("home_host_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "List your parking spot",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Turn your unused garage or driveway into passive income.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onListSpace,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("home_list_space_button")
                    ) {
                        Text("List Spot", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}
