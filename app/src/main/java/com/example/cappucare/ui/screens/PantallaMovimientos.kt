package com.example.cappucare.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cappucare.data.model.Movimiento
import com.example.cappucare.data.model.TipoMovimiento
import com.example.cappucare.data.model.Usuario
import com.example.cappucare.ui.viewmodel.CappucareViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PantallaMovimientos(
    viewModel: CappucareViewModel
) {
    val todosLosMovimientos by viewModel.todosLosMovimientos.collectAsState()
    val usuarioActual by viewModel.usuarioActual.collectAsState()
    val esAdmin by viewModel.esAdmin.collectAsState()

    val movimientosVisibles = remember(todosLosMovimientos, usuarioActual, esAdmin) {
        filtrarMovimientosVisibles(todosLosMovimientos, usuarioActual, esAdmin)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = if (esAdmin) "Historial Completo de Movimientos" else "Mi Historial de Movimientos",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (esAdmin) "Registro global de ingresos y salidas" else "Movimientos registrados bajo tu perfil (${usuarioActual?.nombreCompleto ?: ""})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (movimientosVisibles.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aún no has registrado movimientos.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(movimientosVisibles, key = { it.id }) { movement ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        TarjetaMovimiento(movement = movement)
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaMovimiento(movement: Movimiento) {
    val isIngreso = movement.tipo == TipoMovimiento.INGRESO
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val formattedDate = remember(movement.fechaHora) { dateFormat.format(Date(movement.fechaHora)) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isIngreso) Color(0xFF4CAF50).copy(alpha = 0.15f) else Color(0xFFF44336).copy(alpha = 0.15f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isIngreso) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        tint = if (isIngreso) Color(0xFF2E7D32) else Color(0xFFC62828)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = movement.productoNombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = movement.motivo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Responsable: ${movement.usuarioResponsable}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
                if (movement.rechazado || !movement.sincronizado) {
                    Text(
                        text = if (movement.rechazado) "Rechazado por el servidor" else "Pendiente de envío",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${if (isIngreso) "+" else "-"}${movement.cantidad}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isIngreso) Color(0xFF2E7D32) else Color(0xFFC62828)
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

internal fun filtrarMovimientosVisibles(
    movimientos: List<Movimiento>,
    usuario: Usuario?,
    esAdmin: Boolean
): List<Movimiento> {
    if (esAdmin) return movimientos
    if (usuario == null) return emptyList()

    val identidades = listOf(
        usuario.username,
        usuario.nombreCompleto,
        usuario.nombreCompleto.substringBefore("(")
    ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    return movimientos.filter { m ->
        identidades.any { m.usuarioResponsable.contains(it, ignoreCase = true) }
    }
}