package com.restaurantpro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.restaurantpro.BuildConfig
import com.restaurantpro.R

@Composable fun AboutButton(compact: Boolean = false) {
    var show by remember { mutableStateOf(false) }
    if (compact) IconButton(onClick = { show = true }) {
        Icon(Icons.Outlined.Info, contentDescription = "Créditos y versión")
    } else TextButton(onClick = { show = true }) { Text("Créditos y versión") }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Versión v${BuildConfig.VERSION_NAME}")
                    Text(stringResource(R.string.app_creator))
                    Text(stringResource(R.string.app_contact))
                    if (BuildConfig.DEBUG) Text("Edición de evaluación", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(onClick = { show = false }) { Text("Cerrar") } }
    )
}
