package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.*
import com.epopeya.padel.ui.theme.*

@Composable
fun JornadasScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onGoToConvocatoria: () -> Unit,
    onActualizarVisitantes: (partidoId: String, v1: String, v2: String) -> Unit,
    onRegistrarResultado: (partidoId: String, resultado: String, ganado: Boolean) -> Unit,
    onMarcarNoPresentado: (partidoId: String) -> Unit,
    onEliminarJornada: (jornadaId: String, numero: Int) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN
    val mapaJugadores = remember(snapshot.jugadores) {
        snapshot.jugadores.associateBy { it.id }
    }

    var jornadaSeleccionadaId by remember(snapshot.jornadas) {
        mutableStateOf(snapshot.jornadas.firstOrNull()?.id)
    }
    var partidoEditVisitantes by remember { mutableStateOf<PartidoDto?>(null) }
    var partidoEditResultado by remember { mutableStateOf<PartidoDto?>(null) }
    var jornadaConfirmDelete by remember { mutableStateOf<JornadaDto?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Jornadas de Liga",
            subtitulo = "${snapshot.jornadas.size} jornada(s) registrada(s)",
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingCount = pendingCount,
            onBack = onBack,
            onSyncClick = onSyncClick
        )

        if (snapshot.jornadas.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                GoldParchmentCard(modifier = Modifier.widthIn(max = 440.dp)) {
                    Text(
                        text = "Aún no hay jornadas creadas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = EpopeyaBronzeText
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (esCapitan) "Puedes crear una nueva jornada con sus 3 partidos desde la sección de Convocatoria."
                        else "Cuando el capitán publique la primera jornada aparecerá aquí.",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText
                    )
                    if (esCapitan) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onGoToConvocatoria,
                            colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                        ) {
                            Text("Ir a Convocatoria")
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                val esTablet = maxWidth >= 760.dp

                if (esTablet) {
                    // Diseño Maestro-Detalle en Tablet / iPad
                    Row(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(0.38f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(snapshot.jornadas, key = { it.id }) { jornada ->
                                val seleccionada = jornada.id == jornadaSeleccionadaId
                                Card(
                                    onClick = { jornadaSeleccionadaId = jornada.id },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (seleccionada) EpopeyaParchment else EpopeyaParchment.copy(alpha = 0.82f)
                                    ),
                                    border = BorderStroke(if (seleccionada) 2.5.dp else 1.dp, EpopeyaGold)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Jornada ${jornada.numero}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = EpopeyaBronzeText
                                            )
                                            JornadaEstadoChip(jornada.estado)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "vs ${jornada.rival} (${if (jornada.esLocal) "Local" else "Visitante"})",
                                            fontSize = 13.sp,
                                            color = EpopeyaBronzeText
                                        )
                                        Text(
                                            text = formatearFechaHoraLegible(jornada.fechaHoraElegida),
                                            fontSize = 12.sp,
                                            color = EpopeyaMutedText
                                        )
                                    }
                                }
                            }
                        }

                        val detalle = snapshot.jornadas.firstOrNull { it.id == jornadaSeleccionadaId }
                            ?: snapshot.jornadas.first()

                        LazyColumn(
                            modifier = Modifier.weight(0.62f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                JornadaDetalleCard(
                                    jornada = detalle,
                                    esCapitan = esCapitan,
                                    mapaJugadores = mapaJugadores,
                                    onEditVisitantes = { partidoEditVisitantes = it },
                                    onEditResultado = { partidoEditResultado = it },
                                    onMarcarNP = onMarcarNoPresentado,
                                    onDeleteJornada = { jornadaConfirmDelete = detalle }
                                )
                            }
                        }
                    }
                } else {
                    // Diseño móvil desplegable
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(snapshot.jornadas, key = { it.id }) { jornada ->
                            val abierta = jornada.id == jornadaSeleccionadaId
                            if (abierta) {
                                JornadaDetalleCard(
                                    jornada = jornada,
                                    esCapitan = esCapitan,
                                    mapaJugadores = mapaJugadores,
                                    onHeaderClick = { jornadaSeleccionadaId = null },
                                    onEditVisitantes = { partidoEditVisitantes = it },
                                    onEditResultado = { partidoEditResultado = it },
                                    onMarcarNP = onMarcarNoPresentado,
                                    onDeleteJornada = { jornadaConfirmDelete = jornada }
                                )
                            } else {
                                GoldParchmentCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { jornadaSeleccionadaId = jornada.id }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Jornada ${jornada.numero} · vs ${jornada.rival}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = EpopeyaBronzeText
                                            )
                                            Text(
                                                text = "${if (jornada.esLocal) "En casa" else "Visitante"} · ${formatearFechaHoraLegible(jornada.fechaHoraElegida)}",
                                                fontSize = 12.sp,
                                                color = EpopeyaMutedText
                                            )
                                        }
                                        JornadaEstadoChip(jornada.estado)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Toca para ver los 3 partidos ▾",
                                        fontSize = 12.sp,
                                        color = EpopeyaGoldDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    partidoEditVisitantes?.let { partido ->
        var v1 by remember { mutableStateOf(partido.parejaVisitante1 ?: "") }
        var v2 by remember { mutableStateOf(partido.parejaVisitante2 ?: "") }
        AlertDialog(
            onDismissRequest = { partidoEditVisitantes = null },
            containerColor = EpopeyaParchment,
            title = { Text("Pareja rival · Partido ${partido.numeroPartido}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = v1,
                        onValueChange = { v1 = it },
                        label = { Text("Jugador visitante 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = v2,
                        onValueChange = { v2 = it },
                        label = { Text("Jugador visitante 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onActualizarVisitantes(partido.id, v1, v2)
                        partidoEditVisitantes = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { partidoEditVisitantes = null }) { Text("Cancelar") }
            }
        )
    }

    partidoEditResultado?.let { partido ->
        var resultadoTxt by remember { mutableStateOf(partido.resultado ?: "6-3 6-4") }
        var ganado by remember { mutableStateOf(partido.ganado ?: true) }
        AlertDialog(
            onDismissRequest = { partidoEditResultado = null },
            containerColor = EpopeyaParchment,
            title = { Text("Resultado · Partido ${partido.numeroPartido}", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = resultadoTxt,
                        onValueChange = { resultadoTxt = it },
                        label = { Text("Marcador por sets (ej: 6-3 6-4)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Formato 'juegos nuestros - juegos rival' por set para sumar sets y juegos a estadísticas.",
                        fontSize = 11.sp,
                        color = EpopeyaMutedText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = ganado,
                            onClick = { ganado = true },
                            label = { Text("Partido Ganado") }
                        )
                        FilterChip(
                            selected = !ganado,
                            onClick = { ganado = false },
                            label = { Text("Partido Perdido") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRegistrarResultado(partido.id, resultadoTxt, ganado)
                        partidoEditResultado = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGreenSuccess)
                ) { Text("Guardar resultado") }
            },
            dismissButton = {
                TextButton(onClick = { partidoEditResultado = null }) { Text("Cancelar") }
            }
        )
    }

    jornadaConfirmDelete?.let { j ->
        AlertDialog(
            onDismissRequest = { jornadaConfirmDelete = null },
            containerColor = EpopeyaParchment,
            title = { Text("Eliminar Jornada ${j.numero}", fontWeight = FontWeight.Bold) },
            text = { Text("Se eliminarán la jornada, sus 3 partidos, convocatorias y encuestas asociadas.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarJornada(j.id, j.numero)
                        jornadaConfirmDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaRedDanger)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { jornadaConfirmDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun JornadaDetalleCard(
    jornada: JornadaDto,
    esCapitan: Boolean,
    mapaJugadores: Map<String, JugadorDto>,
    onHeaderClick: (() -> Unit)? = null,
    onEditVisitantes: (PartidoDto) -> Unit,
    onEditResultado: (PartidoDto) -> Unit,
    onMarcarNP: (String) -> Unit,
    onDeleteJornada: () -> Unit
) {
    GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Jornada ${jornada.numero} · ${jornada.equipoLocal} vs ${jornada.rival}",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp,
                    color = EpopeyaBronzeText
                )
                Text(
                    text = "${if (jornada.esLocal) "En casa" else "Visitante"} · ${formatearFechaHoraLegible(jornada.fechaHoraElegida)}",
                    fontSize = 12.sp,
                    color = EpopeyaMutedText
                )
            }
            JornadaEstadoChip(jornada.estado)
        }

        if (onHeaderClick != null) {
            TextButton(onClick = onHeaderClick, contentPadding = PaddingValues(0.dp)) {
                Text("Contraer ▴", fontSize = 12.sp, color = EpopeyaGoldDark)
            }
        }

        Spacer(Modifier.height(10.dp))

        jornada.partidos.sortedBy { it.numeroPartido }.forEach { partido ->
            val local1 = partido.jugadorLocal1Id?.let { mapaJugadores[it]?.nombreCompleto } ?: "Sin confirmar"
            val local2 = partido.jugadorLocal2Id?.let { mapaJugadores[it]?.nombreCompleto } ?: "Sin confirmar"
            val visit1 = partido.parejaVisitante1 ?: "—"
            val visit2 = partido.parejaVisitante2 ?: "—"

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EpopeyaParchmentMuted,
                border = BorderStroke(1.dp, EpopeyaGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Partido ${partido.numeroPartido}" +
                                    (partido.lugar?.let { " · $it" } ?: ""),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = EpopeyaBronzeText
                        )
                        PartidoEstadoChip(partido.estado)
                    }
                    if (!partido.fechaHora.isNullOrBlank()) {
                        Text(
                            text = formatearFechaHoraLegible(partido.fechaHora),
                            fontSize = 11.sp,
                            color = EpopeyaMutedText
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Nuestra pareja (confirmada): $local1 / $local2",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EpopeyaBronzeText
                    )
                    Text(
                        text = "Pareja rival: $visit1 / $visit2",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText
                    )
                    Spacer(Modifier.height(4.dp))
                    val resColor = when (partido.ganado) {
                        true -> EpopeyaGreenSuccess
                        false -> EpopeyaRedDanger
                        null -> EpopeyaMutedText
                    }
                    Text(
                        text = if (!partido.resultado.isNullOrBlank()) {
                            val sufijo = when (partido.ganado) {
                                true -> " (Ganado)"
                                false -> " (Perdido)"
                                null -> ""
                            }
                            "Resultado: ${partido.resultado}$sufijo"
                        } else "Sin resultado registrado",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = resColor
                    )

                    if (esCapitan) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { onEditVisitantes(partido) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Rivales", fontSize = 11.sp)
                            }
                            Button(
                                onClick = { onEditResultado(partido) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EpopeyaGold,
                                    contentColor = EpopeyaObsidian
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Resultado", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onMarcarNP(partido.id) },
                                border = BorderStroke(1.dp, EpopeyaRedDanger),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("N.P.", fontSize = 11.sp, color = EpopeyaRedDanger)
                            }
                        }
                    }
                }
            }
        }

        if (esCapitan) {
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onDeleteJornada,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Eliminar jornada completa", color = EpopeyaRedDanger, fontSize = 12.sp)
            }
        }
    }
}
