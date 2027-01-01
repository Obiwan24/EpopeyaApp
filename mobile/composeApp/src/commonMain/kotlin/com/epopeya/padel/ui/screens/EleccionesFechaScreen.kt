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
fun EleccionesFechaScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onCrearEleccion: (numeroJornada: Int, contrincante: String, fechas: List<String>) -> Unit,
    onVotarFecha: (opcionId: String, votado: Boolean) -> Unit,
    onCerrarEleccion: (eleccionId: String) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN
    val miId = snapshot.jugadorActual.id
    val mapaJugadores = remember(snapshot.jugadores) { snapshot.jugadores.associateBy { it.id } }

    var mostrarModalNueva by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Votos de Fecha (Visitante)",
            subtitulo = "Vota las fechas propuestas por el rival que mejor te vengan",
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
                        onClick = { mostrarModalNueva = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EpopeyaGold,
                            contentColor = EpopeyaObsidian
                        )
                    ) {
                        Text("+ Nueva votación de fecha", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (snapshot.eleccionesFecha.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GoldParchmentCard(modifier = Modifier.widthIn(max = 440.dp)) {
                        Text(
                            text = "No hay votaciones de fecha creadas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (esCapitan) "Cuando juguéis fuera y el rival proponga varias fechas, créalas aquí para que el equipo vote."
                            else "Aquí aparecerán las opciones de fecha cuando os toque jugar como visitantes.",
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
                    items(snapshot.eleccionesFecha, key = { it.id }) { eleccion ->
                        GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Jornada ${eleccion.numeroJornada} · en pista de ${eleccion.contrincante}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = EpopeyaBronzeText
                                    )
                                    Text(
                                        text = if (eleccion.cerrada) "Votación cerrada · Fecha fijada en Jornadas"
                                        else "Puedes votar todas las opciones a las que puedas asistir",
                                        fontSize = 12.sp,
                                        color = EpopeyaMutedText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (eleccion.cerrada) Color(0xFF6B7280) else EpopeyaGreenSuccess
                                ) {
                                    Text(
                                        text = if (eleccion.cerrada) "CERRADA" else "EN VOTACIÓN",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            val maxVotos = (eleccion.opciones.maxOfOrNull { it.votantesIds.size } ?: 0).coerceAtLeast(1)

                            eleccion.opciones.forEach { opcion ->
                                val yoVote = miId in opcion.votantesIds
                                val nombresVotantes = opcion.votantesIds.mapNotNull { mapaJugadores[it]?.nombre }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (yoVote) Color(0xFFE9F7EF) else EpopeyaParchmentMuted,
                                    border = BorderStroke(
                                        width = if (yoVote) 1.5.dp else 1.dp,
                                        color = if (yoVote) EpopeyaGreenSuccess else EpopeyaGold.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formatearFechaHoraLegible(opcion.fechaHora),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = EpopeyaBronzeText
                                            )
                                            Text(
                                                text = "${opcion.votantesIds.size} voto(s)" +
                                                        if (nombresVotantes.isNotEmpty()) " · ${nombresVotantes.joinToString(", ")}" else "",
                                                fontSize = 12.sp,
                                                color = EpopeyaMutedText
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            LinearProgressIndicator(
                                                progress = { opcion.votantesIds.size.toFloat() / maxVotos.toFloat() },
                                                color = EpopeyaGoldDark,
                                                trackColor = EpopeyaGold.copy(alpha = 0.2f),
                                                modifier = Modifier.fillMaxWidth(0.85f).height(6.dp)
                                            )
                                        }

                                        if (!eleccion.cerrada) {
                                            if (yoVote) {
                                                OutlinedButton(
                                                    onClick = { onVotarFecha(opcion.id, false) },
                                                    border = BorderStroke(1.dp, EpopeyaRedDanger)
                                                ) {
                                                    Text("Quitar voto", fontSize = 12.sp, color = EpopeyaRedDanger)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onVotarFecha(opcion.id, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGreenSuccess)
                                                ) {
                                                    Text("Votar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (esCapitan && !eleccion.cerrada) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onCerrarEleccion(eleccion.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Cerrar votación y fijar fecha ganadora", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarModalNueva) {
        val siguienteNumero = (snapshot.jornadas.maxOfOrNull { it.numero } ?: 0) + 1
        var numTxt by remember { mutableStateOf(siguienteNumero.toString()) }
        var contrincante by remember { mutableStateOf("") }
        var opcionesDraft by remember {
            mutableStateOf(listOf("2027-01-24T10:30", "2027-01-24T17:00"))
        }
        var nuevaFechaTxt by remember { mutableStateOf("2027-01-25T19:00") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { mostrarModalNueva = false },
            containerColor = EpopeyaParchment,
            title = { Text("Nueva votación de fecha", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (errorMsg != null) {
                        Text(errorMsg!!, color = EpopeyaRedDanger, fontSize = 12.sp)
                    }
                    OutlinedTextField(
                        value = numTxt,
                        onValueChange = { numTxt = it },
                        label = { Text("Número de jornada") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contrincante,
                        onValueChange = { contrincante = it },
                        label = { Text("Club / Equipo rival") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Fechas propuestas (AAAA-MM-DDTHH:mm):", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    opcionesDraft.forEachIndexed { index, f ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("• ${formatearFechaHoraLegible(f)}", fontSize = 13.sp)
                            if (opcionesDraft.size > 1) {
                                TextButton(
                                    onClick = {
                                        opcionesDraft = opcionesDraft.filterIndexed { i, _ -> i != index }
                                    }
                                ) {
                                    Text("Quitar", color = EpopeyaRedDanger, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = nuevaFechaTxt,
                            onValueChange = { nuevaFechaTxt = it },
                            label = { Text("Añadir fecha") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (nuevaFechaTxt.isNotBlank()) {
                                    opcionesDraft = opcionesDraft + nuevaFechaTxt.trim()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGold, contentColor = EpopeyaObsidian)
                        ) {
                            Text("+")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = numTxt.trim().toIntOrNull()
                        if (n == null || contrincante.isBlank() || opcionesDraft.isEmpty()) {
                            errorMsg = "Indica número de jornada, rival y al menos una fecha."
                            return@Button
                        }
                        onCrearEleccion(n, contrincante.trim(), opcionesDraft)
                        mostrarModalNueva = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                ) { Text("Abrir votación") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarModalNueva = false }) { Text("Cancelar") }
            }
        )
    }
}
