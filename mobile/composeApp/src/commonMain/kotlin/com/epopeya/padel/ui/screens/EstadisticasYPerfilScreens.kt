package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.*
import com.epopeya.padel.platform.copyTextToClipboard
import com.epopeya.padel.ui.theme.*

@Composable
fun EstadisticasScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit
) {
    val ranking = remember(snapshot.jugadores) {
        snapshot.jugadores.sortedWith(
            compareByDescending<JugadorDto> { it.estadistica.partidosGanados }
                .thenByDescending { it.estadistica.setGanados }
                .thenByDescending { it.estadistica.juegosGanados }
                .thenByDescending { it.estadistica.vecesConvocado }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Estadísticas del Equipo",
            subtitulo = "Calculadas automáticamente según jornadas, convocatorias y resultados",
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingCount = pendingCount,
            onBack = onBack,
            onSyncClick = onSyncClick
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            itemsIndexed(ranking, key = { _, j -> j.id }) { index, jugador ->
                val est = jugador.estadistica
                val jugados = est.partidosGanados + est.partidosPerdidos
                val efectividad = if (jugados > 0) (est.partidosGanados * 100) / jugados else 0

                GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (index == 0) EpopeyaGold else EpopeyaObsidian
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    color = if (index == 0) EpopeyaObsidian else EpopeyaGoldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = jugador.nombreCompleto,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = EpopeyaBronzeText
                                )
                                Text(
                                    text = "${jugador.edadCalculada} años · ${jugador.posicion.etiqueta}",
                                    fontSize = 12.sp,
                                    color = EpopeyaMutedText
                                )
                            }
                        }

                        Text(
                            text = "$efectividad% victorias",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = EpopeyaGreenSuccess
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatMetricBox("Disp.", est.vecesDisponible.toString(), Modifier.weight(1f))
                        StatMetricBox("Conv.", est.vecesConvocado.toString(), Modifier.weight(1f))
                        StatMetricBox("Ganados", est.partidosGanados.toString(), Modifier.weight(1f), EpopeyaGreenSuccess)
                        StatMetricBox("Perdidos", est.partidosPerdidos.toString(), Modifier.weight(1f), EpopeyaRedDanger)
                        StatMetricBox("Sets", est.setGanados.toString(), Modifier.weight(1f))
                        StatMetricBox("Juegos", est.juegosGanados.toString(), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricBox(
    label: String,
    valor: String,
    modifier: Modifier = Modifier,
    valueColor: Color = EpopeyaBronzeText
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = EpopeyaParchmentMuted,
        border = BorderStroke(1.dp, EpopeyaGold.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(
                text = valor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = valueColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = label,
                fontSize = 10.sp,
                color = EpopeyaMutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PerfilScreen(
    snapshot: TeamSnapshotResponse,
    codigoAcceso: String,
    serverBaseUrl: String,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onActualizarMiPerfil: (nombre: String, apellidos: String, fechaNacimiento: String, posicion: Posicion) -> Unit,
    onActualizarEquipo: (nombreEquipo: String, urlLigaOficial: String?) -> Unit,
    onCederCapitania: (nuevoCapitanId: String, nombreNuevoCapitan: String) -> Unit,
    onActualizarServerUrl: (String) -> Unit,
    onDesvincularDispositivo: () -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val yo = snapshot.jugadorActual
    val esCapitan = yo.rol == Rol.CAPITAN
    val candidatosCapitania = remember(snapshot.jugadores, yo.id) {
        snapshot.jugadores.filter { it.id != yo.id && !it.eliminado }
    }

    var nombre by remember(yo.nombre) { mutableStateOf(yo.nombre) }
    var apellidos by remember(yo.apellidos) { mutableStateOf(yo.apellidos) }
    var fechaNacimiento by remember(yo.fechaNacimiento) { mutableStateOf(yo.fechaNacimiento) }
    var posicion by remember(yo.posicion) { mutableStateOf(yo.posicion) }

    var nombreEquipo by remember(snapshot.equipo.nombre) { mutableStateOf(snapshot.equipo.nombre) }
    var urlLiga by remember(snapshot.equipo.urlLigaOficial) { mutableStateOf(snapshot.equipo.urlLigaOficial ?: "") }
    var serverDraft by remember(serverBaseUrl) { mutableStateOf(serverBaseUrl) }
    var confirmarCerrar by remember { mutableStateOf(false) }
    var mostrarModalCederCapitania by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Mi Perfil y Dispositivo",
            subtitulo = "${yo.nombreCompleto} · ${yo.edadCalculada} años",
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta Código Zero-Login personal
            GoldParchmentCard(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                Text(
                    text = "Tu código personal Zero-Login",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = EpopeyaBronzeText
                )
                Text(
                    text = "Usa este mismo código si quieres abrir tu perfil en otro móvil o tablet.",
                    fontSize = 12.sp,
                    color = EpopeyaMutedText
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EpopeyaObsidian,
                    border = BorderStroke(1.5.dp, EpopeyaGold)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = codigoAcceso,
                            color = EpopeyaGoldBright,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Button(
                            onClick = {
                                copyTextToClipboard(codigoAcceso)
                                onMostrarMensaje("Tu código $codigoAcceso se ha copiado")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EpopeyaGold,
                                contentColor = EpopeyaObsidian
                            )
                        ) {
                            Text("Copiar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Datos personales
            GoldParchmentCard(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                Text(
                    text = "Mis datos de jugador",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = apellidos,
                    onValueChange = { apellidos = it },
                    label = { Text("Apellidos") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                val edadCalc = calcularEdadDesdeIso(fechaNacimiento)
                OutlinedTextField(
                    value = fechaNacimiento,
                    onValueChange = { fechaNacimiento = it },
                    label = {
                        Text(
                            if (edadCalc != null) "Fecha nacimiento (AAAA-MM-DD) · Edad: $edadCalc años"
                            else "Fecha nacimiento (AAAA-MM-DD)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Posicion.entries.forEach { pos ->
                        FilterChip(
                            selected = posicion == pos,
                            onClick = { posicion = pos },
                            label = { Text(pos.etiqueta) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (calcularEdadDesdeIso(fechaNacimiento) == null) {
                            onMostrarMensaje("Usa el formato AAAA-MM-DD para la fecha de nacimiento.")
                            return@Button
                        }
                        onActualizarMiPerfil(nombre, apellidos, fechaNacimiento, posicion)
                        onMostrarMensaje("Perfil guardado")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Guardar mis datos")
                }
            }

            if (esCapitan) {
                GoldParchmentCard(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                    Text(
                        text = "Configuración del Equipo (Capitán)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nombreEquipo,
                        onValueChange = { nombreEquipo = it },
                        label = { Text("Nombre del equipo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlLiga,
                        onValueChange = { urlLiga = it },
                        label = { Text("URL oficial de Clasificación de la Liga") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            onActualizarEquipo(nombreEquipo, urlLiga)
                            onMostrarMensaje("Configuración del equipo actualizada")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Guardar equipo")
                    }
                }

                // Tarjeta para Ceder la Capitanía a otro jugador del equipo
                GoldParchmentCard(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                    Text(
                        text = "Ceder capitanía",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EpopeyaBronzeText
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Si vas a dejar el equipo o quieres que otro compañero asuma la gestión, selecciona a un jugador de la plantilla. Al cederla pasarás a tener rol de Jugador y el nuevo capitán heredará todas las funciones de este rol.",
                        fontSize = 12.sp,
                        color = EpopeyaMutedText,
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (candidatosCapitania.isEmpty()) {
                                onMostrarMensaje("Primero debes crear al menos a otro jugador en Jugadores para poder ceder la capitanía.")
                            } else {
                                mostrarModalCederCapitania = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EpopeyaAmberWarning,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ceder capitanía a otro jugador", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Estado Offline-First y conexión servidor
            GoldParchmentCard(modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                Text(
                    text = "Sincronización Offline-First y Servidor",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Cambios pendientes en cola local: $pendingCount",
                    fontSize = 13.sp,
                    color = if (pendingCount > 0) EpopeyaAmberWarning else EpopeyaGreenSuccess,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = serverDraft,
                    onValueChange = { serverDraft = it },
                    label = { Text("URL del Servidor Backend Java") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = {
                            onActualizarServerUrl(serverDraft)
                            onMostrarMensaje("URL del servidor actualizada")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar URL")
                    }
                    Button(
                        onClick = onSyncClick,
                        colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGreenSuccess),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isSyncing) "Sincronizando…" else "Sincronizar ahora")
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = EpopeyaGold.copy(alpha = 0.4f))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { confirmarCerrar = true },
                    border = BorderStroke(1.dp, EpopeyaRedDanger),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cambiar código / Desvincular este dispositivo", color = EpopeyaRedDanger)
                }
            }
        }
    }

    if (confirmarCerrar) {
        AlertDialog(
            onDismissRequest = { confirmarCerrar = false },
            containerColor = EpopeyaParchment,
            title = { Text("¿Desvincular este dispositivo?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (pendingCount > 0) "Atención: tienes $pendingCount cambio(s) sin sincronizar que se borrarán si desvinculas antes de tener conexión. Tu código sigue siendo $codigoAcceso."
                    else "Podrás volver a entrar cuando quieras introduciendo tu código $codigoAcceso."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarCerrar = false
                        onDesvincularDispositivo()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaRedDanger)
                ) { Text("Desvincular") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCerrar = false }) { Text("Cancelar") }
            }
        )
    }

    if (mostrarModalCederCapitania && candidatosCapitania.isNotEmpty()) {
        var seleccionadoId by remember(candidatosCapitania) {
            mutableStateOf(candidatosCapitania.first().id)
        }
        val jugadorElegido = candidatosCapitania.firstOrNull { it.id == seleccionadoId }
            ?: candidatosCapitania.first()

        AlertDialog(
            onDismissRequest = { mostrarModalCederCapitania = false },
            containerColor = EpopeyaParchment,
            title = {
                Text(
                    text = "Seleccionar nuevo Capitán",
                    fontWeight = FontWeight.ExtraBold,
                    color = EpopeyaBronzeText
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Elige al jugador que heredará la capitanía del equipo. Tú pasarás automáticamente a tener rol de Jugador:",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText
                    )
                    candidatosCapitania.forEach { candidato ->
                        val activo = candidato.id == seleccionadoId
                        Button(
                            onClick = { seleccionadoId = candidato.id },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (activo) EpopeyaGoldDark else EpopeyaParchmentMuted,
                                contentColor = if (activo) Color.White else EpopeyaBronzeText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${if (activo) "👑 " else ""}${candidato.nombreCompleto} · ${candidato.posicion.etiqueta} (${candidato.edadCalculada} años)",
                                fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarModalCederCapitania = false
                        onCederCapitania(jugadorElegido.id, jugadorElegido.nombreCompleto)
                        onMostrarMensaje("Has cedido la capitanía a ${jugadorElegido.nombreCompleto}")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaAmberWarning)
                ) {
                    Text("Confirmar cesión a ${jugadorElegido.nombre}", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarModalCederCapitania = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
