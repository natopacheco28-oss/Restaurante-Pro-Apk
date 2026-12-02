package com.restaurantpro

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.restaurantpro.ui.PasswordField
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PasswordFieldTest {
    @get:Rule val compose = createComposeRule()
    private val hidden = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)

    @Test fun eyeShowsAndHidesWithoutChangingPassword() {
        var value by mutableStateOf("")
        compose.setContent { MaterialTheme { PasswordField(value, { value = it }, "Clave local") } }
        val field = compose.onNode(hasSetTextAction())
        field.assert(hidden).performTextInput("Clave de prueba 123")
        compose.onNodeWithContentDescription("Mostrar contraseña: Clave local").performClick()
        field.assert(hidden.not())
        compose.runOnIdle { assertEquals("Clave de prueba 123", value) }
        compose.onNodeWithContentDescription("Ocultar contraseña: Clave local").performClick()
        field.assert(hidden)
        compose.runOnIdle { assertEquals("Clave de prueba 123", value) }
    }

    @Test fun confirmationAndTokenHaveIndependentVisibility() {
        compose.setContent {
            MaterialTheme {
                Column {
                    PasswordField("clave", {}, "Clave")
                    PasswordField("clave", {}, "Confirmar clave")
                    PasswordField("token1234", {}, "Token de red")
                }
            }
        }
        compose.onAllNodes(hidden).assertCountEquals(3)
        compose.onNodeWithContentDescription("Mostrar contraseña: Confirmar clave").performClick()
        compose.onAllNodes(hidden).assertCountEquals(2)
        compose.onNodeWithContentDescription("Mostrar contraseña: Token de red").performClick()
        compose.onAllNodes(hidden).assertCountEquals(1)
        compose.onNodeWithContentDescription("Mostrar contraseña: Clave").assertIsDisplayed()
    }

    @Test fun leavingFieldHidesItWhenOpenedAgain() {
        var show by mutableStateOf(true)
        compose.setContent { MaterialTheme { if (show) PasswordField("clave", {}, "PIN") } }
        compose.onNodeWithContentDescription("Mostrar contraseña: PIN").performClick()
        compose.onNode(hasSetTextAction()).assert(hidden.not())
        compose.runOnIdle { show = false }
        compose.waitForIdle()
        compose.runOnIdle { show = true }
        compose.onNode(hasSetTextAction()).assert(hidden)
    }
}
