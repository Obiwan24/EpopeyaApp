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
fun DisponibilidadScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onCrearEncuestaDisponibilidad: (numero: Int, rival: String, esLocal: Boolean, fechaLimite: String) -> Unit,
    onResponder: (jornadaId: String, jugadorId: String, disponible: Boolean) -> Unit,
    onBloquear: (jornadaId: String, bloqueada: Boolean) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN
    val miId = snapshot.jugadorActual.id
    var mostrarModalNueva by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Disponibilidad",
            subtitulo = "Indica con antelación si puedes jugar cada jornada",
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
                        Text("+ Lanzar encuesta disponibilidad", fontWeight = FontWeight.Bold)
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
                            text = "No hay encuestas de disponibilidad activas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (esCapitan) "Pulsa '+ Lanzar encuesta disponibilidad' para abrir una consulta a la plantilla."
                            else "Cuando el capitán lance una consulta de disponibilidad aparecerá aquí.",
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
                        val respuestasJornada = snapshot.disponibilidades
                            .filter { it.jornadaId == jornada.id }
                            .associateBy { it.jugadorId }

                        val cerrada = respuestasJornada.values.any { it.bloqueada }
                        val miRespuesta = respuestasJornada[miId]
                        val disponiblesCount = respuestasJornada.values.count { it.disponible }

                        GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Jornada ${jornada.numero} · vs ${jornada.rival}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = EpopeyaBronzeText
                                    )
                                    val limiteTxt = jornada.fechaLimiteEncuesta?.let {
                                        "Límite encuesta: ${formatearFechaHoraLegible(it)}"
                                    } ?: "Encuesta abierta a la plantilla"
                                    Text(
                                        text = "$limiteTxt · $disponiblesCount disponible(s)",
                                        fontSize = 12.sp,
                                        color = EpopeyaMutedText
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (cerrada) EpopeyaRedDanger else EpopeyaGreenSuccess
                                ) {
                                    Text(
                                        text = if (cerrada) "CERRADA" else "ABIERTA",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            // Botonera rápida personal
                            if (!cerrada || esCapitan) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = EpopeyaParchmentMuted,
                                    border = BorderStroke(1.dp, EpopeyaGold)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Mi disponibilidad:",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = EpopeyaBronzeText
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onResponder(jornada.id, miId, true) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (miRespuesta?.disponible == true) EpopeyaGreenSuccess else Color(0xFF9CA3AF)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                            ) {
                                                Text("Sí puedo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { onResponder(jornada.id, miId, false) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (miRespuesta?.disponible == false) EpopeyaRedDanger else Color(0xFF9CA3AF)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                                            ) {
                                                Text("No puedo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Listado de toda la plantilla
                            snapshot.jugadores.forEach { jug ->
                                val resp = respuestasJornada[jug.id]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${jug.nombreCompleto} (${jug.posicion.etiqueta})",
                                        fontSize = 13.sp,
                                        color = EpopeyaBronzeText,
                                        modifier = Modifier.weight(1f)
                                    )

                                    val (txtEstado, colorEstado) = when (resp?.disponible) {
                                        true -> "✓ Disponible" to EpopeyaGreenSuccess
                                        false -> "✕ No disponible" to EpopeyaRedDanger
                                        null -> "Sin responder" to EpopeyaMutedText
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = txtEstado,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorEstado
                                        )
                                        if (esCapitan && jug.id != miId) {
                                            TextButton(
                                                onClick = {
                                                    onResponder(jornada.id, jug.id, resp?.disponible != true)
                                                },
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                            ) {
                                                Text("Cambiar", fontSize = 11.sp, color = EpopeyaGoldDark)
                                            }
                                        }
                                    }
                                }
                            }

                            if (esCapitan) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onBloquear(jornada.id, !cerrada) },
                                    border = BorderStroke(1.dp, EpopeyaGoldDark),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(
                                        text = if (cerrada) "Reabrir encuesta" else "Cerrar encuesta",
                                        fontSize = 12.sp
                                    )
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
        var rival by remember { mutableStateOf("") }
        var esLocal by remember { mutableStateOf(true) }
        var limite by remember { mutableStateOf("2027-01-18T22:00") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { mostrarModalNueva = false },
            containerColor = EpopeyaParchment,
            title = { Text("Nueva encuesta de disponibilidad", fontWeight = FontWeight.Bold) },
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
                        value = rival,
                        onValueChange = { rival = it },
                        label = { Text("Equipo rival") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = esLocal, onClick = { esLocal = true }, label = { Text("Local") })
                        FilterChip(selected = !esLocal, onClick = { esLocal = false }, label = { Text("Visitante") })
                    }
                    OutlinedTextField(
                        value = limite,
                        onValueChange = { limite = it },
                        label = { Text("Fecha límite (AAAA-MM-DDTHH:mm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = numTxt.trim().toIntOrNull()
                        if (n == null || rival.isBlank()) {
                            errorMsg = "Indica número de jornada y rival."
                            return@Button
                        }
                        onCrearEncuestaDisponibilidad(n, rival.trim(), esLocal, limite.trim())
                        mostrarModalNueva = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                ) { Text("Publicar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarModalNueva = false }) { Text("Cancelar") }
            }
        )
    }
}
