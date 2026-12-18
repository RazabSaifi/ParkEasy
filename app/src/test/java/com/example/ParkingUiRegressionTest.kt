package com.example

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.model.ParkingSpace
import com.example.data.model.Vehicle
import com.example.ui.FilterState
import com.example.ui.components.FilterSheet
import com.example.ui.screens.BookingFlowScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ParkingUiRegressionTest {
    @get:Rule val compose = createComposeRule()

    private val car = Vehicle(id = 1, type = "Car", registrationNumber = "KA01AA1234", model = "City", isDefault = true)
    private val bike = Vehicle(id = 2, type = "Bike", registrationNumber = "KA02BB1234", model = "Ather")
    private val spot = ParkingSpace(
        title = "Fixture", description = "", address = "", area = "", city = "", pincode = "",
        latitude = 0.0, longitude = 0.0, parkingType = "Open Plot", hourlyPrice = 40.0,
        dailyPrice = 100.0, monthlyPrice = 900.0, parkingPhoto = "file:///android_asset/fixture.png"
    )
    private var submitted: Pair<String, String>? = null

    private fun showBooking(vehicles: List<Vehicle>) {
        compose.setContent {
            MyApplicationTheme {
                BookingFlowScreen(
                    space = spot,
                    savedVehicles = vehicles,
                    onAddVehicle = { _, _, _, _ -> },
                    onBack = {},
                    onCompleteBooking = { _, type, registration, _, _, _, _, _, _, _, _, _ ->
                        submitted = type to registration
                    },
                    onViewPass = {}
                )
            }
        }
    }

    @Test fun emptyGarageOffersAddWithoutConfirmation() {
        showBooking(emptyList())
        compose.onNodeWithTag("pay_and_confirm_button").assertIsNotEnabled()
        compose.onNodeWithTag("booking_add_vehicle").performScrollTo().performClick()
        compose.onNodeWithText("Add").assertIsNotEnabled()
    }

    @Test fun singleBikeUsesSavedRegistration() {
        showBooking(listOf(bike))
        compose.onNodeWithTag("booking_vehicle_2").assertIsSelected()
        compose.onNodeWithTag("pay_and_confirm_button").assertIsEnabled().performClick()
        assertEquals(bike.type to bike.registrationNumber, submitted)
    }

    @Test fun canSwitchFromDefaultCarToBike() {
        showBooking(listOf(bike, car))
        compose.onNodeWithTag("booking_vehicle_1").assertIsSelected()
        compose.onNodeWithTag("booking_vehicle_2").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithTag("pay_and_confirm_button").performClick()
        assertEquals(bike.type to bike.registrationNumber, submitted)
    }

    @Test fun missingRegistrationBlocksConfirmation() {
        showBooking(listOf(car.copy(registrationNumber = " ")))
        compose.onNodeWithTag("pay_and_confirm_button").assertIsNotEnabled()
    }

    @Test fun resetInDarkMode() = checkReset(true)
    @Test fun resetInLightMode() = checkReset(false)

    private fun checkReset(dark: Boolean) {
        val filters = mutableStateOf(FilterState(searchQuery = "Park"))
        val showFilters = mutableStateOf(false)
        val reset = { filters.value = FilterState() }
        compose.setContent {
            MyApplicationTheme(darkTheme = dark) {
                HomeScreen(
                    user = null,
                    spaces = emptyList(),
                    filterState = filters.value,
                    onSearch = {},
                    onQuickFilter = { filters.value = filters.value.withQuickFilter(it) },
                    onOpenFilterSheet = { showFilters.value = true },
                    onClearFilters = reset,
                    onViewDetails = {}, onBookNow = {}, onExploreAll = {}, onListSpace = {}
                )
                if (showFilters.value) {
                    FilterSheet(
                        filterState = filters.value,
                        onVehicleSelect = {}, onParkingTypeSelect = {}, onPriceTierSelect = {},
                        onSortSelect = {}, onToggleFeature = {},
                        onDismiss = { showFilters.value = false },
                        onReset = reset
                    )
                }
            }
        }

        val ev = compose.onNodeWithTag("home_filter_pill_EV Charging")
        ev.performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Filters").performClick()
        compose.onNodeWithText("Filter Parking").assertIsDisplayed()
        compose.onNode(hasText("EV Charging") and hasAnyAncestor(hasTestTag("filter_dialog")))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("filter_reset_button").performScrollTo().performClick()
        compose.onNodeWithTag("filter_apply_button").performScrollTo().performClick()
        compose.onNodeWithTag("home_filter_pill_All").assertIsSelected()
        ev.assertIsNotSelected()
        compose.runOnIdle {
            assertTrue(filters.value.isQuickFilterSelected("All"))
            assertEquals(FilterState(), filters.value)
        }
    }
}
