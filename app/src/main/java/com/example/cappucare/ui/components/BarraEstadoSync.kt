package com.example.cappucare.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

    val esExito = estadoSincronizacion.startsWith("Éxito") || estadoSincronizacion == "Listo"
    val esError = estadoSincronizacion.startsWith("Sin conexión") || estadoSincronizacion.startsWith("Error")
    val esSincronizando = estadoSincronizacion.startsWith("Sincronizando")

    val (bgColor, textColor) = when {
        esSincronizando -> Pair(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        esError -> Pair(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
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
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = estadoSincronizacion,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )

                if (cantidadPendientes > 0) {
                    Text(
                        text = "Pendientes: $cantidadPendientes",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }
    }
}
