package com.restaurantpro

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.restaurantpro.network.DeviceConfig
import com.restaurantpro.network.DeviceStore
import com.restaurantpro.ui.PosViewModel
import com.restaurantpro.ui.RemoteLogin
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class RemoteSignInTest {
    @get:Rule val compose = createComposeRule()
    @Test fun configuredTabletOpensLoginAllowsBothRolesAndKeepsNetworkBehindExplicitButton() {
        val app = ApplicationProvider.getApplicationContext<RestaurantApp>()
        val owner = ViewModelStore()
        val vm = ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory(app))[PosViewModel::class.java]
        val config = DeviceConfig(mode = "mesero", host = "192.168.44.8", token = "test-only-network", user = "Ana")
        try {
            compose.setContent { MaterialTheme { RemoteLogin(vm, config) } }
            compose.onNodeWithText("Usuario de mesero").assertExists()
            compose.onNodeWithText("IP de la tableta principal").assertDoesNotExist()
            compose.onNodeWithText("Token de red").assertDoesNotExist()
            compose.onNodeWithText("Buscar principal por Wi-Fi").assertDoesNotExist()
            compose.onNodeWithText("Ana").assertDoesNotExist() // old last user is not a device identity
            compose.runOnIdle { assertTrue(vm.discoveryMessage.value.isBlank()); assertNull(vm.actor.value) }
            compose.onNodeWithText("Cocina").performClick()
            compose.onNodeWithText("Usuario de cocina").assertExists()
            compose.onNodeWithText("Cambiar principal / conexión").performScrollTo().performClick()
            compose.onNodeWithText("IP de la tableta principal").assertExists()
            compose.onNodeWithText("Volver al inicio de sesión").performScrollTo().performClick()
            compose.onNodeWithText("IP de la tableta principal").assertDoesNotExist()
            compose.onNodeWithText("Usuario de mesero").assertExists()
        } finally { compose.runOnIdle { owner.clear() } }
    }
    @Test fun persistedOldConnectionIsRecognizedWithoutNewSetupOrStoredSession() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<RestaurantApp>()
        val store = DeviceStore(app)
        val prior = store.read()
        val configured = DeviceConfig(mode = "cocina", host = "192.168.44.9", token = "test-token", user = "Luis", pending = "test-pending-do-not-clear")
        try {
            assertFalse(DeviceConfig(mode = "mesero").hasRemoteConnection)
            assertFalse(configured.copy(port = 0).hasRemoteConnection)
            store.save(configured)
            val reopened = DeviceStore(app).read()
            assertTrue(reopened.hasRemoteConnection)
            assertEquals(configured, reopened)
            val owner = ViewModelStore()
            try {
                val vm = ViewModelProvider(owner, ViewModelProvider.AndroidViewModelFactory(app))[PosViewModel::class.java]
                assertNull(vm.actor.value)
                assertTrue(vm.remote.sessionToken.isBlank())
            } finally { owner.clear() }
        } finally { store.save(prior) }
    }
}
