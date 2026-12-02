package com.restaurantpro

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class FirstLaunchTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun welcomeIsVisibleOnCleanInstall() {
        compose.waitUntil(timeoutMillis=10000) { compose.onAllNodesWithText("Bienvenido a Restaurant Pro").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Continuar").assertIsDisplayed().performClick()
        compose.onNodeWithText("Tu restaurante").assertIsDisplayed()
    }
}
