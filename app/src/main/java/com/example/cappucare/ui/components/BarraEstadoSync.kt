package com.example.cappucare.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cappucare.ui.utils.FeatureFlags

@Composable
fun BarraEstadoSync(
    estadoSincronizacion: String,
    cantidadPendientes: Int,
    modifier: Modifier = Modifier
) {
    if (!FeatureFlags.MOSTRAR_BARRA_ESTADO_SYNC) return

    val esSinConexion = estadoSincronizacion.contains("SIN CONEXIÓN") ||
            estadoSincronizacion.startsWith("Sin conexión") ||
            estadoSincronizacion.startsWith("Error")
    val esSincronizando = estadoSincronizacion.startsWith("Sincronizando")
    val esExito = estadoSincronizacion == "Sincronizado exitoso" ||
            estadoSincronizacion.startsWith("Éxito") ||
            estadoSincronizacion == "Listo"

    val (bgColor, textColor) = when {
        esSinConexion -> Pair(Color(0xFFD32F2F), Color.White)
        esSincronizando -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        esExito && cantidadPendientes > 0 -> Pair(Color(0xFFFFF3CD), Color(0xFF856404))
        else -> Pair(Color(0xFFE8F5E9), Color(0xFF1B5E20))
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = bgColor,
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = 14.dp,
                    vertical = if (esSinConexion) 10.dp else 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (esSinConexion) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Sin conexión",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    } else if (esSincronizando) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = "Sincronizando",
                            tint = textColor,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (esExito && cantidadPendientes == 0) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Sincronizado exitoso",
                            tint = textColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = estadoSincronizacion,
                        fontSize = if (esSinConexion) 13.sp else 11.sp,
                        fontWeight = if (esSinConexion) FontWeight.ExtraBold else FontWeight.Medium,
                        color = textColor
                    )
                }

                if (cantidadPendientes > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Pendientes: $cantidadPendientes",
                        fontSize = if (esSinConexion) 12.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }
    }
}
