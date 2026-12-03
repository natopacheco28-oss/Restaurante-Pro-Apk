package com.restaurantpro

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.restaurantpro.network.CredentialVault
import com.restaurantpro.ui.LoginFields
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class LoginFieldsTest {
    @get:Rule val compose = createComposeRule()
    @Test fun failedSubmissionKeepsPinAndRememberIsOptIn() {
        val submissions = mutableListOf<Triple<String, String, Boolean>>()
        compose.setContent { MaterialTheme { Column {
            LoginFields("mesero", initialUser = "Ana", busy = false, load = {null}, forget = {}, error = {},
                submit = {u, p, r -> submissions.add(Triple(u, p, r))})
        } } }
        compose.onNodeWithText("PIN de usuario").performTextInput("1234")
        compose.onNodeWithText("Conectar e iniciar sesión").performClick()
        compose.onNodeWithText("Conectar e iniciar sesión").performClick()
        compose.runOnIdle {
            assertEquals(2, submissions.size)
            assertEquals(Triple("Ana", "1234", false), submissions[1])
        }
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Conectar e iniciar sesión").performClick()
        compose.runOnIdle { assertTrue(submissions.last().third) }
    }
    @Test fun principalLoadsRememberedLoginAndUncheckForgets() {
        var forgotten = false
        var submitted: Triple<String, String, Boolean>? = null
        compose.setContent { MaterialTheme { Column {
            LoginFields("principal", busy = false, load = {CredentialVault.Login("jefe", "clave-recordada")},
                forget = {forgotten = true}, error = {}, submit = {u, p, r -> submitted = Triple(u, p, r)})
        } } }
        compose.waitUntil(5000) { compose.onAllNodesWithText("jefe").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Entrar a mi restaurante").performClick()
        compose.runOnIdle { assertEquals(Triple("jefe", "clave-recordada", true), submitted) }
        compose.onNode(isToggleable()).performClick()
        compose.waitUntil(5000) { forgotten }
        compose.onNodeWithText("Entrar a mi restaurante").performClick()
        compose.runOnIdle { assertEquals(Triple("jefe", "clave-recordada", false), submitted) }
    }
    @Test fun anotherUserDoesNotInheritRememberedPin() {
        var submitted: Triple<String, String, Boolean>? = null
        compose.setContent { MaterialTheme { Column {
            LoginFields("cocina", busy = false, load = {CredentialVault.Login("Luis", "4321")},
                forget = {}, error = {}, submit = {u, p, r -> submitted = Triple(u, p, r)})
        } } }
        compose.waitUntil(5000) { compose.onAllNodesWithText("Luis").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Usuario de cocina").performTextReplacement("Pablo")
        compose.onNodeWithText("PIN de usuario").performTextInput("5678")
        compose.onNodeWithText("Conectar e iniciar sesión").performClick()
        compose.runOnIdle { assertEquals(Triple("Pablo", "5678", true), submitted) }
    }

}
