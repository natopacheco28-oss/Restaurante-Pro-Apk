package com.restaurantpro.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val Corporate = Color(0xFF2563EB)
val Navy = Color(0xFF102542)
val Green = Color(0xFF168564)
val Orange = Color(0xFFE39131)

@Composable fun ProTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) darkColorScheme(primary = Color(0xFF82AEFF), secondary = Color(0xFF67DAB4), background = Color(0xFF101B2A), surface = Color(0xFF192639))
        else lightColorScheme(primary = Corporate, secondary = Green, background = Color(0xFFF3F6FA), surface = Color.White, surfaceVariant = Color(0xFFE9EFF8))
    MaterialTheme(colorScheme = colors, shapes = Shapes(medium = RoundedCornerShape(14.dp), large = RoundedCornerShape(20.dp)), content = content)
}

/** Visibility is local UI state: hidden again when this field leaves composition. */
@Composable fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        enabled = enabled,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(enabled = enabled, onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "${if (visible) "Ocultar" else "Mostrar"} contraseña: $label"
                )
            }
        }
    )
}

data class FormField(val key: String, val label: String, val initial: String = "", val secret: Boolean = false,
                     val options: List<Pair<String,String>> = emptyList())
data class ActionForm(val title: String, val fields: List<FormField>, val description: String = "",
                      val action: suspend (Map<String,String>) -> Unit)
fun Map<String,String>.v(key: String): String = get(key).orEmpty()

@Composable fun FormHost(form: ActionForm?, vm: PosViewModel, close: () -> Unit) {
    if (form == null) return
    val values = remember(form) { mutableStateMapOf<String,String>().apply { form.fields.forEach { put(it.key,it.initial) } } }
    val busy by vm.busy.collectAsState()
    AlertDialog(onDismissRequest = { if (!busy) close() }, title = { Text(form.title) }, text = {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (form.description.isNotBlank()) Text(form.description, style = MaterialTheme.typography.bodySmall)
            form.fields.forEach { field ->
                if (field.options.isNotEmpty()) Choice(field.label, values[field.key].orEmpty(), field.options) { values[field.key] = it }
                else if (field.secret) key(form, field.key) {
                    PasswordField(values[field.key].orEmpty(), { values[field.key] = it }, field.label,
                        modifier = Modifier.fillMaxWidth())
                }
                else OutlinedTextField(values[field.key].orEmpty(), { values[field.key] = it }, label = { Text(field.label) },
                    modifier = Modifier.fillMaxWidth(), singleLine = field.key !in setOf("note", "notes", "reason", "recipe"))
            }
        }
    }, confirmButton = { Button(enabled = !busy, onClick = {
        val submitted = values.toMap()
        vm.perform { form.action(submitted); withContext(Dispatchers.Main) { close() } }
    }) { Text(if (busy) "Guardando…" else "Guardar") } }, dismissButton = { TextButton(onClick = close, enabled = !busy) { Text("Cancelar") } })
}
@Composable fun Choice(label: String, value: String, options: List<Pair<String,String>>, onValue: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(options.find { it.first == value }?.second ?: "Seleccionar") }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) { options.forEach { (key,text) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { onValue(key); expanded = false })
            } }
        }
    }
}
@Composable fun PageTitle(title: String, subtitle: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold, fontSize = 26.sp); Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}
@Composable fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
@Composable fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Panel(modifier) { Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
}
@Composable fun EmptyMessage(text: String) { Panel(Modifier.fillMaxWidth()) { Text(text, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable fun RecordRow(title: String, detail: String, trailing: String = "", onClick: (() -> Unit)? = null) {
    Surface(Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (trailing.isNotEmpty()) Text(trailing, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
val yesNo = listOf("true" to "Sí", "false" to "No")
