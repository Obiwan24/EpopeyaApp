package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import com.epopeya.padel.platform.copyTextToClipboard
import com.epopeya.padel.ui.theme.*

@Composable
fun JugadoresScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onCrearJugador: (nombre: String, apellidos: String, fechaNacimiento: String, posicion: Posicion) -> Unit,
    onActualizarJugador: (id: String, nombre: String, apellidos: String, fechaNacimiento: String, posicion: Posicion) -> Unit,
    onEliminarJugador: (id: String, nombre: String) -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN
    var mostrarModalCrear by remember { mutableStateOf(false) }
    var jugadorAEditar by remember { mutableStateOf<JugadorDto?>(null) }
    var jugadorAEliminar by remember { mutableStateOf<JugadorDto?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Plantilla (${snapshot.jugadores.size})",
            subtitulo = snapshot.equipo.nombre,
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingCount = pendingCount,
            onBack = onBack,
            onSyncClick = onSyncClick
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            val columnas = if (maxWidth >= 700.dp) 2 else 1

            Column(modifier = Modifier.fillMaxSize()) {
                if (esCapitan) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Comparte a cada jugador su código único para que entre sin registro.",
                            color = EpopeyaParchment.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Button(
                            onClick = { mostrarModalCrear = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EpopeyaGold,
                                contentColor = EpopeyaObsidian
                            )
                        ) {
                            Text("+ Nuevo Jugador", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnas),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(snapshot.jugadores, key = { it.id }) { jugador ->
                        GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = jugador.nombreCompleto,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = EpopeyaBronzeText
                                        )
                                        if (jugador.rol == Rol.CAPITAN) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = EpopeyaGoldDark
                                            ) {
                                                Text(
                                                    text = "CAPITÁN",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${jugador.edadCalculada} años · Posición: ${jugador.posicion.etiqueta}",
                                        fontSize = 13.sp,
                                        color = EpopeyaMutedText
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EpopeyaParchmentMuted,
                                    border = BorderStroke(1.dp, EpopeyaGold)
                                ) {
                                    Text(
                                        text = jugador.posicion.etiqueta.uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EpopeyaGoldDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (!jugador.codigoAcceso.isNullOrBlank()) {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF261E16),
                                    border = BorderStroke(1.dp, EpopeyaGold)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = if (jugador.id == snapshot.jugadorActual.id) "Tu código de acceso" else "Código del jugador",
                                                fontSize = 11.sp,
                                                color = EpopeyaParchment.copy(alpha = 0.7f)
                                            )
                                            Text(
                                                text = jugador.codigoAcceso,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = EpopeyaGoldBright
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                copyTextToClipboard(jugador.codigoAcceso)
                                                onMostrarMensaje("Código ${jugador.codigoAcceso} copiado al portapapeles")
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EpopeyaGold,
                                                contentColor = EpopeyaObsidian
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Copiar código", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (esCapitan) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = { jugadorAEditar = jugador },
                                        border = BorderStroke(1.dp, EpopeyaGoldDark),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Editar", fontSize = 12.sp, color = EpopeyaBronzeText)
                                    }
                                    if (jugador.id != snapshot.jugadorActual.id) {
                                        OutlinedButton(
                                            onClick = { jugadorAEliminar = jugador },
                                            border = BorderStroke(1.dp, EpopeyaRedDanger),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Dar de baja", fontSize = 12.sp, color = EpopeyaRedDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarModalCrear) {
        JugadorFormDialog(
            titulo = "Dar de alta jugador",
            inicial = null,
            onDismiss = { mostrarModalCrear = false },
            onConfirm = { nombre, apellidos, fechaNac, pos ->
                onCrearJugador(nombre, apellidos, fechaNac, pos)
                mostrarModalCrear = false
            }
        )
    }

    jugadorAEditar?.let { editando ->
        JugadorFormDialog(
            titulo = "Editar jugador",
            inicial = editando,
            onDismiss = { jugadorAEditar = null },
            onConfirm = { nombre, apellidos, fechaNac, pos ->
                onActualizarJugador(editando.id, nombre, apellidos, fechaNac, pos)
                jugadorAEditar = null
            }
        )
    }

    jugadorAEliminar?.let { eliminando ->
        AlertDialog(
            onDismissRequest = { jugadorAEliminar = null },
            containerColor = EpopeyaParchment,
            title = { Text("Dar de baja a ${eliminando.nombreCompleto}", fontWeight = FontWeight.Bold) },
            text = { Text("Su código dejará de tener acceso al equipo.") },
            confirmButton = {
                Button(
                    onClick = {
                        onEliminarJugador(eliminando.id, eliminando.nombreCompleto)
                        jugadorAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EpopeyaRedDanger)
                ) { Text("Confirmar baja") }
            },
            dismissButton = {
                TextButton(onClick = { jugadorAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
fun JugadorFormDialog(
    titulo: String,
    inicial: JugadorDto?,
    onDismiss: () -> Unit,
    onConfirm: (nombre: String, apellidos: String, fechaNacimiento: String, posicion: Posicion) -> Unit
) {
    var nombre by remember { mutableStateOf(inicial?.nombre ?: "") }
    var apellidos by remember { mutableStateOf(inicial?.apellidos ?: "") }
    var fechaNacimiento by remember { mutableStateOf(inicial?.fechaNacimiento ?: "1995-06-15") }
    var posicion by remember { mutableStateOf(inicial?.posicion ?: Posicion.AMBOS) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        title = { Text(titulo, fontWeight = FontWeight.Bold, color = EpopeyaBronzeText) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (errorMsg != null) {
                    Text(errorMsg!!, color = EpopeyaRedDanger, fontSize = 12.sp)
                }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apellidos,
                    onValueChange = { apellidos = it },
                    label = { Text("Apellidos") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val edad = calcularEdadDesdeIso(fechaNacimiento)
                OutlinedTextField(
                    value = fechaNacimiento,
                    onValueChange = { fechaNacimiento = it },
                    label = {
                        Text(
                            if (edad != null) "Fecha nacimiento (AAAA-MM-DD) · $edad años"
                            else "Fecha nacimiento (AAAA-MM-DD)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Posición:", fontSize = 13.sp, color = EpopeyaMutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Posicion.entries.forEach { pos ->
                        FilterChip(
                            selected = posicion == pos,
                            onClick = { posicion = pos },
                            label = { Text(pos.etiqueta) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nombre.isBlank() || apellidos.isBlank()) {
                        errorMsg = "Introduce nombre y apellidos."
                        return@Button
                    }
                    if (calcularEdadDesdeIso(fechaNacimiento) == null) {
                        errorMsg = "Formato de fecha requerido: AAAA-MM-DD (ej: 1995-06-15)."
                        return@Button
                    }
                    onConfirm(nombre.trim(), apellidos.trim(), fechaNacimiento.trim(), posicion)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
