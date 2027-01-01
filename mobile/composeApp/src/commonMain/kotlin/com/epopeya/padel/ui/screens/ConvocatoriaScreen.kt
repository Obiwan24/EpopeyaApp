package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

private data class SlotEditTarget(
    val partidoId: String,
    val convocatoriaId: String?,
    val numeroPartido: Int,
    val slot: Int,
    val actualJugadorId: String?
)

@Composable
fun ConvocatoriaScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onCrearJornadaCompleta: (
        numero: Int,
        equipoLocal: String,
        rival: String,
        esLocal: Boolean,
        partidos: List<PartidoCreatePayload>
    ) -> Unit,
    onAsignarConvocado: (partidoId: String, convocatoriaId: String?, slot: Int, jugadorId: String?) -> Unit,
    onConfirmarOCancelar: (partidoId: String, slot: Int, confirmado: Boolean) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN
    val miId = snapshot.jugadorActual.id
    val mapaJugadores = remember(snapshot.jugadores) { snapshot.jugadores.associateBy { it.id } }

    var mostrarModalNuevaJornada by remember { mutableStateOf(false) }
    var slotEditTarget by remember { mutableStateOf<SlotEditTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Convocatorias",
            subtitulo = "Al confirmar pasas automáticamente al acta de Jornadas",
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingCount = pendingCount,
            onBack = onBack,
            onSyncClick = onSyncClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            if (esCapitan) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { mostrarModalNuevaJornada = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EpopeyaGold,
                            contentColor = EpopeyaObsidian
                        )
                    ) {
                        Text("+ Nueva Jornada y Convocatoria", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (snapshot.jornadas.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GoldParchmentCard(modifier = Modifier.widthIn(max = 440.dp)) {
                        Text(
                            text = "No hay convocatorias publicadas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (esCapitan) "Pulsa '+ Nueva Jornada y Convocatoria' para crear los 3 partidos y convocar parejas."
                            else "Aquí podrás confirmar o cancelar tu asistencia en cuanto el capitán publique la convocatoria.",
                            fontSize = 13.sp,
                            color = EpopeyaMutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(snapshot.jornadas, key = { it.id }) { jornada ->
                        GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Jornada ${jornada.numero} · ${jornada.equipoLocal} vs ${jornada.rival}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = EpopeyaBronzeText,
                                    modifier = Modifier.weight(1f)
                                )
                                JornadaEstadoChip(jornada.estado)
                            }
                            Spacer(Modifier.height(10.dp))

                            jornada.partidos.sortedBy { it.numeroPartido }.forEach { partido ->
                                val conv = partido.convocatoria
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EpopeyaParchmentMuted,
                                    border = BorderStroke(1.dp, EpopeyaGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Partido ${partido.numeroPartido} · ${formatearFechaHoraLegible(partido.fechaHora)}" +
                                                    (partido.lugar?.let { " ($it)" } ?: ""),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = EpopeyaBronzeText
                                        )
                                        Spacer(Modifier.height(8.dp))

                                        ConvocadoSlotRow(
                                            slotNumero = 1,
                                            jugador = conv?.jugador1Id?.let { mapaJugadores[it] },
                                            confirmado = conv?.confirmadoJugador1 == true,
                                            miId = miId,
                                            esCapitan = esCapitan,
                                            onToggleConfirmacion = { nuevoEstado ->
                                                onConfirmarOCancelar(partido.id, 1, nuevoEstado)
                                            },
                                            onEditarSlot = {
                                                slotEditTarget = SlotEditTarget(
                                                    partidoId = partido.id,
                                                    convocatoriaId = conv?.id,
                                                    numeroPartido = partido.numeroPartido,
                                                    slot = 1,
                                                    actualJugadorId = conv?.jugador1Id
                                                )
                                            }
                                        )

                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            color = EpopeyaGold.copy(alpha = 0.3f)
                                        )

                                        ConvocadoSlotRow(
                                            slotNumero = 2,
                                            jugador = conv?.jugador2Id?.let { mapaJugadores[it] },
                                            confirmado = conv?.confirmadoJugador2 == true,
                                            miId = miId,
                                            esCapitan = esCapitan,
                                            onToggleConfirmacion = { nuevoEstado ->
                                                onConfirmarOCancelar(partido.id, 2, nuevoEstado)
                                            },
                                            onEditarSlot = {
                                                slotEditTarget = SlotEditTarget(
                                                    partidoId = partido.id,
                                                    convocatoriaId = conv?.id,
                                                    numeroPartido = partido.numeroPartido,
                                                    slot = 2,
                                                    actualJugadorId = conv?.jugador2Id
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    slotEditTarget?.let { target ->
        SeleccionarConvocadoDialog(
            jugadores = snapshot.jugadores,
            numeroPartido = target.numeroPartido,
            slot = target.slot,
            actualJugadorId = target.actualJugadorId,
            onDismiss = { slotEditTarget = null },
            onSelect = { nuevoJugadorId ->
                onAsignarConvocado(target.partidoId, target.convocatoriaId, target.slot, nuevoJugadorId)
                slotEditTarget = null
            }
        )
    }

    if (mostrarModalNuevaJornada) {
        val siguienteNumero = (snapshot.jornadas.maxOfOrNull { it.numero } ?: 0) + 1
        NuevaJornadaConvocatoriaDialog(
            numeroSugerido = siguienteNumero,
            nombreEquipo = snapshot.equipo.nombre,
            onDismiss = { mostrarModalNuevaJornada = false },
            onConfirm = { num, local, rival, esLocal, partidos ->
                onCrearJornadaCompleta(num, local, rival, esLocal, partidos)
                mostrarModalNuevaJornada = false
            }
        )
    }
}

@Composable
private fun ConvocadoSlotRow(
    slotNumero: Int,
    jugador: JugadorDto?,
    confirmado: Boolean,
    miId: String,
    esCapitan: Boolean,
    onToggleConfirmacion: (Boolean) -> Unit,
    onEditarSlot: () -> Unit
) {
    val soyYo = jugador?.id == miId
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = jugador?.let { "${it.nombreCompleto} (${it.posicion.etiqueta})" } ?: "Jugador $slotNumero: Sin asignar",
                fontWeight = if (jugador != null) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 14.sp,
                color = if (jugador != null) EpopeyaBronzeText else EpopeyaMutedText
            )
            if (jugador != null) {
                Text(
                    text = if (confirmado) "✓ Asistencia confirmada" else "⏳ Pendiente de confirmar",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (confirmado) EpopeyaGreenSuccess else EpopeyaAmberWarning
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (jugador != null && (soyYo || esCapitan)) {
                if (!confirmado) {
                    Button(
                        onClick = { onToggleConfirmacion(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGreenSuccess),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(if (soyYo) "Confirmar" else "Confirmar", fontSize = 11.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onToggleConfirmacion(false) },
                        border = BorderStroke(1.dp, EpopeyaRedDanger),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(if (soyYo) "Borrarme" else "Anular", fontSize = 11.sp, color = EpopeyaRedDanger)
                    }
                }
            }

            if (esCapitan) {
                OutlinedButton(
                    onClick = onEditarSlot,
                    border = BorderStroke(1.dp, EpopeyaGoldDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (jugador == null) "Convocar" else "Cambiar", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SeleccionarConvocadoDialog(
    jugadores: List<JugadorDto>,
    numeroPartido: Int,
    slot: Int,
    actualJugadorId: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        title = {
            Text(
                text = "Partido $numeroPartido · Jugador $slot",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (actualJugadorId != null) {
                    OutlinedButton(
                        onClick = { onSelect(null) },
                        border = BorderStroke(1.dp, EpopeyaRedDanger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Desconvocar puesto actual", color = EpopeyaRedDanger)
                    }
                    Spacer(Modifier.height(4.dp))
                }
                jugadores.forEach { j ->
                    val seleccionado = j.id == actualJugadorId
                    Button(
                        onClick = { onSelect(j.id) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (seleccionado) EpopeyaGoldDark else EpopeyaParchmentMuted,
                            contentColor = if (seleccionado) Color.White else EpopeyaBronzeText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${j.nombreCompleto} · ${j.posicion.etiqueta} (${j.edadCalculada} años)")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun NuevaJornadaConvocatoriaDialog(
    numeroSugerido: Int,
    nombreEquipo: String,
    onDismiss: () -> Unit,
    onConfirm: (
        numero: Int,
        equipoLocal: String,
        rival: String,
        esLocal: Boolean,
        partidos: List<PartidoCreatePayload>
    ) -> Unit
) {
    var numeroTxt by remember { mutableStateOf(numeroSugerido.toString()) }
    var rival by remember { mutableStateOf("") }
    var esLocal by remember { mutableStateOf(true) }
    var lugarGeneral by remember { mutableStateOf("Club Pádel") }
    var fechaHoraBase by remember { mutableStateOf("2027-01-20T19:30") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        title = { Text("Nueva Jornada", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (errorMsg != null) {
                    Text(errorMsg!!, color = EpopeyaRedDanger, fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = numeroTxt,
                    onValueChange = { numeroTxt = it },
                    label = { Text("Número de jornada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rival,
                    onValueChange = { rival = it },
                    label = { Text("Equipo rival") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = esLocal,
                        onClick = { esLocal = true },
                        label = { Text("Jugamos en casa") }
                    )
                    FilterChip(
                        selected = !esLocal,
                        onClick = { esLocal = false },
                        label = { Text("Visitante") }
                    )
                }
                OutlinedTextField(
                    value = lugarGeneral,
                    onValueChange = { lugarGeneral = it },
                    label = { Text("Lugar / Club") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fechaHoraBase,
                    onValueChange = { fechaHoraBase = it },
                    label = { Text("Fecha y hora (AAAA-MM-DDTHH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Se crearán los 3 partidos de la jornada para que asignes los convocados en cada uno.",
                    fontSize = 11.sp,
                    color = EpopeyaMutedText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = numeroTxt.trim().toIntOrNull()
                    if (num == null || rival.isBlank()) {
                        errorMsg = "Indica un número válido y el nombre del rival."
                        return@Button
                    }
                    val partidos = (1..3).map { n ->
                        PartidoCreatePayload(
                            id = generarUuidV4(),
                            convocatoriaId = generarUuidV4(),
                            numeroPartido = n,
                            lugar = lugarGeneral.trim().ifBlank { null },
                            fechaHora = fechaHoraBase.trim().ifBlank { null }
                        )
                    }
                    onConfirm(
                        num,
                        if (esLocal) nombreEquipo else rival.trim(),
                        rival.trim(),
                        esLocal,
                        partidos
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
            ) { Text("Crear jornada") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
