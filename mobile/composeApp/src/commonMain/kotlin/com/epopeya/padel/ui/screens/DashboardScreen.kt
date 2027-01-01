package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.Rol
import com.epopeya.padel.model.TeamSnapshotResponse
import com.epopeya.padel.ui.theme.*
import epopeyamobile.composeapp.generated.resources.Res
import epopeyamobile.composeapp.generated.resources.fondo
import org.jetbrains.compose.resources.painterResource

enum class AppSection(val titulo: String, val iconoTexto: String, val descripcion: String) {
    CALENDARIO("CALENDARIO", "🗓️", "Temporada, fechas e incidencias"),
    JORNADAS("JORNADAS", "📅", "Partidos, rivales y resultados"),
    CONVOCATORIA("CONVOCATORIA", "📋", "Parejas y confirmación"),
    DISPONIBILIDAD("DISPONIBILIDAD", "✅", "Encuestas previas"),
    VOTOS_FECHA("VOTOS FECHA", "🗳️", "Fechas como visitante"),
    JUGADORES("JUGADORES", "👥", "Plantilla, edades y códigos"),
    ESTADISTICAS("ESTADÍSTICAS", "📊", "Rendimiento del equipo"),
    CLASIFICACION("CLASIFICACIÓN", "🏆", "Enlace a liga oficial"),
    PERFIL("MI PERFIL", "👤", "Mi código y dispositivo")
}

@Composable
fun DashboardScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onNavigate: (AppSection) -> Unit,
    onOpenClasificacion: () -> Unit,
    onSyncClick: () -> Unit
) {
    val jugador = snapshot.jugadorActual
    val convocatoriasSinConfirmar = snapshot.jornadas.sumOf { j ->
        j.partidos.count { p ->
            val c = p.convocatoria
            (c?.jugador1Id == jugador.id && !c.confirmadoJugador1) ||
                    (c?.jugador2Id == jugador.id && !c.confirmadoJugador2)
        }
    }
    val eleccionesAbiertas = snapshot.eleccionesFecha.count { !it.cerrada }
    val jornadasConIncidencia = snapshot.jornadas.count { it.tieneIncidenciaPendiente }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        Image(
            painter = painterResource(Res.drawable.fondo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.25f,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            EpopeyaTopBar(
                titulo = snapshot.equipo.nombre.uppercase(),
                subtitulo = "${jugador.nombreCompleto} · ${if (jugador.rol == Rol.CAPITAN) "Capitán" else "Jugador"} (${jugador.edadCalculada} años)",
                isOnline = isOnline,
                isSyncing = isSyncing,
                pendingCount = pendingCount,
                onSyncClick = onSyncClick,
                onProfileClick = { onNavigate(AppSection.PERFIL) }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                val esTablet = maxWidth >= 680.dp
                val numColumnas = when {
                    maxWidth >= 960.dp -> 4
                    esTablet -> 3
                    else -> 2
                }

                val secciones = AppSection.entries

                LazyVerticalGrid(
                    columns = GridCells.Fixed(numColumnas),
                    contentPadding = PaddingValues(
                        horizontal = if (esTablet) 32.dp else 16.dp,
                        vertical = 18.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (convocatoriasSinConfirmar > 0 || eleccionesAbiertas > 0 || jornadasConIncidencia > 0) {
                        item(span = { GridItemSpan(numColumnas) }) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF332717),
                                border = BorderStroke(1.dp, EpopeyaGold)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (jornadasConIncidencia > 0) {
                                        Text(
                                            text = "⚠️ Hay $jornadasConIncidencia jornada(s) pendiente(s) con incidencia (lluvia/aplazamiento).",
                                            color = Color(0xFFFFB74D),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable { onNavigate(AppSection.CALENDARIO) }
                                        )
                                    }
                                    if (convocatoriasSinConfirmar > 0) {
                                        Text(
                                            text = "📋 Tienes $convocatoriasSinConfirmar convocatoria(s) pendiente(s) de confirmar.",
                                            color = EpopeyaGoldBright,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable { onNavigate(AppSection.CONVOCATORIA) }
                                        )
                                    }
                                    if (eleccionesAbiertas > 0) {
                                        Text(
                                            text = "🗳️ Hay $eleccionesAbiertas votación(es) de fecha abierta(s) para jugar fuera.",
                                            color = EpopeyaParchment,
                                            fontSize = 13.sp,
                                            modifier = Modifier.clickable { onNavigate(AppSection.VOTOS_FECHA) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(secciones) { seccion ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EpopeyaParchment.copy(alpha = 0.95f)),
                            border = BorderStroke(2.dp, EpopeyaGold),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (esTablet) 156.dp else 142.dp)
                                .clickable {
                                    if (seccion == AppSection.CLASIFICACION) {
                                        onOpenClasificacion()
                                    } else {
                                        onNavigate(seccion)
                                    }
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = seccion.iconoTexto,
                                    fontSize = 32.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = seccion.titulo,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    color = EpopeyaBronzeText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = seccion.descripcion,
                                    fontSize = 11.sp,
                                    color = EpopeyaMutedText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
