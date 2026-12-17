package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Cómo jugar Damas Arcanas",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RuleRow(
                    icon = Icons.Rounded.EmojiEvents,
                    title = "Objetivo",
                    body = "Sé el primero en cruzar el tablero y llevar tus 10 canicas hasta la punta opuesta de la estrella."
                )
                RuleRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "Movimientos y saltos en cadena",
                    body = "En tu turno puedes mover una canica 1 casilla adyacente libre, o saltar sobre cualquier canica (propia o rival) encadenando tantos saltos seguidos como puedas en un mismo turno. Las canicas nunca se comen."
                )
                RuleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Modo Batalla Arcano (12 Poderes)",
                    body = "Aparecen 5 runas mágicas en el hexágono central con un anillo de 4 arcos (duran 4 rondas antes de reubicarse). Termina tu turno encima de una runa para guardar hasta 2 poderes tácticos: Salto Fantasma, Paso Doble, Imán de Meta, Intercambio Cruzado, Congelar, Retroceso (1 casilla), Muro Arcano, Turno Robado, Ficha Señuelo, Escudo Mágico, Salto con Empuje y Robo de Poder. Además, puedes activar un temporizador opcional de 1 minuto por turno en Clásico o Arcano."
                )
                RuleRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Modo Relámpago (Blitz)",
                    body = "Cada jugador tiene un reloj global a elegir entre 10, 20 o 30 segundos que solo corre durante su turno. Cada salto que acerque tu ficha hacia tu triángulo meta suma +5s (hasta +15s por turno). Si llegas a 00:00 en 1 vs 1 pierdes al instante; en 3+ jugadores quedas eliminado, tus fichas en triángulos exteriores desaparecen y tus fichas en el hexágono central se convierten en piedras grises neutras que sirven de puente."
                )
                RuleRow(
                    icon = Icons.Rounded.Public,
                    title = "Multijugador Online (otra red)",
                    body = "Inicia sesión con Google, crea una sala online y comparte el código de 6 caracteres. Hasta 6 amigos pueden jugar en tiempo real desde cualquier Wi-Fi o datos móviles."
                )
                RuleRow(
                    icon = Icons.Rounded.Hub,
                    title = "Servidor en tu celular (Wi-Fi / Zona Wi-Fi)",
                    body = "Un jugador toca 'Iniciar servidor aquí'. Los demás se unen con 1 toque desde la lista automática o ingresando la IP. Sin router, usa Zona Wi-Fi (Hotspot)."
                )
                RuleRow(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Multijugador Bluetooth",
                    body = "Ideal para jugar sin Wi-Fi. El anfitrión crea la sala y toca 'Hacer visible'; el invitado selecciona el dispositivo y se une al instante."
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("rules_close_button")
            ) {
                Text("Entendido", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
private fun RuleRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
