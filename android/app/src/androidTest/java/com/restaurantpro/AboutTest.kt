package com.restaurantpro

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.restaurantpro.ui.AboutButton
import org.junit.Rule
import org.junit.Test

class AboutTest {
    @get:Rule val compose = createComposeRule()
    @Test fun creditsContainVersionAuthorAndContact() {
        compose.setContent { MaterialTheme { AboutButton() } }
        compose.onNodeWithText("Créditos y versión").performClick()
        compose.onNodeWithText("Versión v${BuildConfig.VERSION_NAME}").assertIsDisplayed()
        compose.onNodeWithText("Creada por nathanael Pacheco").assertIsDisplayed()
        compose.onNodeWithText("Contacto: 986 110 7921").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Contacto: 986 110 7921").assertDoesNotExist()
    }
    @Test fun compactCreditsButtonIsAccessible() {
        compose.setContent { MaterialTheme { AboutButton(compact = true) } }
        compose.onNodeWithContentDescription("Créditos y versión").performClick()
        compose.onNodeWithText("Creada por nathanael Pacheco").assertIsDisplayed()
    }
}
