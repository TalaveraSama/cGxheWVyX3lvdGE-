package com.nova.iptv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.nova.iptv.ui.navigation.Routes
import com.nova.iptv.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(navController: NavHostController) {
    val vm: SettingsViewModel = viewModel()
    val playlists by vm.playlists.collectAsState()
    val activeId by vm.activeId.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineMedium)

        Button(onClick = { navController.navigate(Routes.LOGIN) }) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(" Agregar otra lista")
        }

        Text("Listas guardadas", style = MaterialTheme.typography.titleMedium)
        if (playlists.isEmpty()) {
            Text("Aún no hay listas.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            playlists.forEach { pl ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${pl.type.label}${if (pl.id == activeId) " · activa" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (pl.id != activeId) {
                            OutlinedButton(onClick = { vm.usePlaylist(pl) }) { Text("Usar") }
                        } else {
                            Icon(Icons.Filled.Check, contentDescription = "Activa", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { vm.delete(pl.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            }
        }

        Text("Acerca de", style = MaterialTheme.typography.titleMedium)
        Text(
            "NovaTV — reproductor IPTV para Android. Compatible con Xtream Codes / XUI, listas M3U y portales Stalker / MAG.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
