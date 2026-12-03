package com.restaurantpro.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.restaurantpro.network.CredentialVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

/** Password stays in memory on an unsuccessful submission, never in rememberSaveable. */
@Composable fun LoginFields(
    mode: String, host: String = "", port: Int = 5510, initialUser: String = "",
    busy: Boolean, load: suspend () -> CredentialVault.Login?, forget: suspend () -> Unit,
    error: (String) -> Unit, submit: (String, String, Boolean) -> Unit,
    submitLabel: String? = null
) {
    var user by remember(mode, host, port) { mutableStateOf(initialUser) }
    var password by remember(mode, host, port) { mutableStateOf("") }
    var rememberLogin by remember(mode, host, port) { mutableStateOf(false) }
    var loading by remember(mode, host, port) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(mode, host, port) {
        try {
            val saved = withContext(Dispatchers.IO) { load() }
            if (saved != null) { user = saved.user; password = saved.password; rememberLogin = true }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error("No se pudo leer el acceso recordado. Desmarca Recordar para olvidarlo y vuelve a ingresar."); rememberLogin = true }
        finally { loading = false }
    }
    OutlinedTextField(user, {
        if (user != it) password = "" // Never pair a different user with somebody else's remembered PIN.
        user = it
    }, enabled = !busy && !loading,
        label = { Text(if (mode == "principal") "Administrador" else "Usuario de $mode") }, modifier = Modifier.fillMaxWidth())
    key(mode, host, port) {
        PasswordField(password, {password = it}, if (mode == "principal") "Clave local" else "PIN de usuario",
            modifier = Modifier.fillMaxWidth(), enabled = !busy && !loading)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(rememberLogin, enabled = !busy && !loading, onCheckedChange = { checked ->
            if (checked) rememberLogin = true
            else {
                loading = true
                scope.launch {
                try { withContext(Dispatchers.IO) { forget() }; rememberLogin = false }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { error("No se pudo olvidar el acceso. Inténtalo de nuevo.") }
                finally { loading = false }
                }
            }
        })
        Text("Recordar usuario y contraseña")
    }
    Text("Opcional: se guardan cifrados solo en este dispositivo después de un acceso válido. Quien use este equipo podrá entrar con ellos.", style = MaterialTheme.typography.bodySmall)
    Button(enabled = !busy && !loading && user.isNotBlank() && (mode != "principal" || password.isNotBlank()),
        onClick = { submit(user, password, rememberLogin) }, modifier = Modifier.fillMaxWidth()) {
        Text(if (busy) "Conectando…" else submitLabel ?: if (mode == "principal") "Entrar a mi restaurante" else "Conectar e iniciar sesión")
    }
}
