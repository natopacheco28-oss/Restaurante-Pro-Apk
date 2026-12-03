package com.restaurantpro

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.restaurantpro.network.DeviceConfig
import com.restaurantpro.network.WifiDiscovery
import com.restaurantpro.ui.PosViewModel
import com.restaurantpro.ui.RemoteLogin
import org.junit.Rule
import org.junit.Test

class AutomaticDiscoveryTest {
    @get:Rule val compose = createComposeRule()
    @Test fun openingRemoteLoginStartsDiscoveryAndUniqueResultFillsEndpoint() {
        val app = ApplicationProvider.getApplicationContext<RestaurantApp>()
        val store = ViewModelStore()
        val vm = ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory(app))[PosViewModel::class.java]
        try {
            compose.setContent { MaterialTheme { RemoteLogin(vm, DeviceConfig(mode = "mesero")) } }
            // No click on the search button: entering the screen initiates the search.
            compose.waitUntil(5000) { vm.discoveryMessage.value.isNotBlank() }
            // Controlled DNS-SD result tests UI selection, not a claim of multicast hardware validation.
            compose.runOnIdle {
                vm.discoveredPrincipals.value = listOf(WifiDiscovery.Principal("Principal prueba", "192.168.77.9", 5514))
            }
            compose.waitUntil(5000) {
                compose.onAllNodesWithText("192.168.77.9").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("5514").assertExists()
        } finally { compose.runOnIdle { store.clear() } }
    }
}
