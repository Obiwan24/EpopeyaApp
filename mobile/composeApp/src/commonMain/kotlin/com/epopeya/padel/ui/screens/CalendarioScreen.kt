package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.*
import com.epopeya.padel.ui.theme.*

private enum class FiltroCalendario(val etiqueta: String) {
    POR_BLOQUES("Por estado"),
    CRONOLOGICO("Orden 1..N"),
    INCIDENCIAS("Con incidencias"),
    FUTURAS("Futuras"),
    FINALIZADAS("Finalizadas")
}

@Composable
fun CalendarioScreen(
    snapshot: TeamSnapshotResponse,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: () -> Unit,
    onSyncClick: () -> Unit,
    onIrAJornadas: () -> Unit,
    onCrearJornadaCalendario: (
        temporada: String,
        numero: Int,
        rival: String,
        esLocal: Boolean,
        fechaInicioRango: String?,
        fechaFinRango: String?,
        fechaHoraElegida: String?
    ) -> Unit,
    onActualizarCalendarioJornada: (
        jornadaId: String,
        temporada: String,
        numero: Int,
        rival: String,
        esLocal: Boolean,
        fechaInicioRango: String?,
        fechaFinRango: String?,
        fechaHoraElegida: String?
    ) -> Unit,
    onGestionarIncidencia: (
        jornadaId: String,
        numeroJornada: Int,
        activa: Boolean,
        motivo: String?,
        nuevaFechaHora: String?
    ) -> Unit
) {
    val esCapitan = snapshot.jugadorActual.rol == Rol.CAPITAN

    val temporadasDisponibles = remember(snapshot.jornadas) {
        val list = snapshot.jornadas.map { it.temporadaEfectiva }.distinct().sortedDescending()
        if (list.isEmpty()) listOf(TEMPORADA_DEFECTO) else list
    }

    var temporadaActiva by remember(temporadasDisponibles) {
        mutableStateOf(temporadasDisponibles.first())
    }
    var filtro by remember { mutableStateOf(FiltroCalendario.POR_BLOQUES) }
    var mostrarModalNueva by remember { mutableStateOf(false) }
    var jornadaEditarFechas by remember { mutableStateOf<JornadaDto?>(null) }
    var jornadaEditarIncidencia by remember { mutableStateOf<JornadaDto?>(null) }

    val jornadasTemporada = remember(snapshot.jornadas, temporadaActiva) {
        snapshot.jornadas
            .filter { it.temporadaEfectiva.equals(temporadaActiva, ignoreCase = true) }
            .sortedBy { it.numero }
    }

    val conIncidencias = remember(jornadasTemporada) {
        jornadasTemporada.filter { it.tieneIncidenciaPendiente }
    }
    val futurasPendientes = remember(jornadasTemporada) {
        jornadasTemporada.filter { it.esFuturaPendiente }
    }
    val finalizadas = remember(jornadasTemporada) {
        jornadasTemporada.filter { it.esFinalizada }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        EpopeyaTopBar(
            titulo = "Calendario · $temporadaActiva",
            subtitulo = "${jornadasTemporada.size} jornada(s) en la temporada",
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
            // Barra superior: Selector de temporada + botón alta de jornada de calendario (capitán)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Temporada:",
                        color = EpopeyaParchment.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    temporadasDisponibles.forEach { temp ->
                        val activa = temp == temporadaActiva
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (activa) EpopeyaGold else EpopeyaObsidianSurface,
                            border = BorderStroke(1.dp, EpopeyaGold),
                            modifier = Modifier.clickable { temporadaActiva = temp }
                        ) {
                            Text(
                                text = temp,
                                color = if (activa) EpopeyaObsidian else EpopeyaGoldBright,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (esCapitan) {
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { mostrarModalNueva = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EpopeyaGold,
                            contentColor = EpopeyaObsidian
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text("+ Añadir Jornada", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Resumen numérico de los 3 estados de la temporada
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ResumenEstadoCalendarioBox(
                    titulo = "Con incidencia",
                    cantidad = conIncidencias.size,
                    colorAcento = EpopeyaAmberWarning,
                    seleccionado = filtro == FiltroCalendario.INCIDENCIAS,
                    onClick = {
                        filtro = if (filtro == FiltroCalendario.INCIDENCIAS) FiltroCalendario.POR_BLOQUES
                        else FiltroCalendario.INCIDENCIAS
                    },
                    modifier = Modifier.weight(1f)
                )
                ResumenEstadoCalendarioBox(
                    titulo = "Futuras pend.",
                    cantidad = futurasPendientes.size,
                    colorAcento = EpopeyaGoldBright,
                    seleccionado = filtro == FiltroCalendario.FUTURAS,
                    onClick = {
                        filtro = if (filtro == FiltroCalendario.FUTURAS) FiltroCalendario.POR_BLOQUES
                        else FiltroCalendario.FUTURAS
                    },
                    modifier = Modifier.weight(1f)
                )
                ResumenEstadoCalendarioBox(
                    titulo = "Finalizadas",
                    cantidad = finalizadas.size,
                    colorAcento = Color(0xFF4ADE80),
                    seleccionado = filtro == FiltroCalendario.FINALIZADAS,
                    onClick = {
                        filtro = if (filtro == FiltroCalendario.FINALIZADAS) FiltroCalendario.POR_BLOQUES
                        else FiltroCalendario.FINALIZADAS
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Selector de modo de visualización
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FiltroCalendario.entries.forEach { f ->
                    val activo = filtro == f
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (activo) EpopeyaGoldDark else Color(0xFF28211A),
                        border = BorderStroke(1.dp, if (activo) EpopeyaGoldBright else EpopeyaGold.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable { filtro = f }
                    ) {
                        Text(
                            text = f.etiqueta,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (jornadasTemporada.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GoldParchmentCard(modifier = Modifier.widthIn(max = 460.dp)) {
                        Text(
                            text = "Calendario $temporadaActiva vacío",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = EpopeyaBronzeText
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (esCapitan) "Pulsa '+ Añadir Jornada' para cargar las fechas oficiales de cada jornada de la temporada."
                            else "El capitán aún no ha cargado las fechas del calendario para esta temporada.",
                            fontSize = 13.sp,
                            color = EpopeyaMutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (filtro) {
                        FiltroCalendario.POR_BLOQUES -> {
                            if (conIncidencias.isNotEmpty()) {
                                item(key = "hdr_incidencias") {
                                    CabeceraBloqueCalendario(
                                        icono = "⚠️",
                                        titulo = "PENDIENTES CON INCIDENCIAS (${conIncidencias.size})",
                                        subtitulo = "Jornadas suspendidas o aplazadas pendientes de disputarse",
                                        color = Color(0xFFFFB74D)
                                    )
                                }
                                items(conIncidencias, key = { "inc_${it.id}" }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                    )
                                }
                            }

                            if (futurasPendientes.isNotEmpty()) {
                                item(key = "hdr_futuras") {
                                    CabeceraBloqueCalendario(
                                        icono = "📅",
                                        titulo = "JORNADAS FUTURAS PENDIENTES (${futurasPendientes.size})",
                                        subtitulo = "Próximos compromisos programados en la temporada",
                                        color = EpopeyaGoldBright
                                    )
                                }
                                items(futurasPendientes, key = { "fut_${it.id}" }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                    )
                                }
                            }

                            if (finalizadas.isNotEmpty()) {
                                item(key = "hdr_finalizadas") {
                                    CabeceraBloqueCalendario(
                                        icono = "✅",
                                        titulo = "JORNADAS FINALIZADAS (${finalizadas.size})",
                                        subtitulo = "Jornadas completadas con sus resultados oficiales",
                                        color = Color(0xFF6EE7B7)
                                    )
                                }
                                items(finalizadas, key = { "fin_${it.id}" }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                    )
                                }
                            }
                        }

                        FiltroCalendario.CRONOLOGICO -> {
                            items(jornadasTemporada, key = { it.id }) { j ->
                                TarjetaJornadaCalendario(
                                    jornada = j,
                                    esCapitan = esCapitan,
                                    onVerPartidos = onIrAJornadas,
                                    onEditarFechas = { jornadaEditarFechas = j },
                                    onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                )
                            }
                        }

                        FiltroCalendario.INCIDENCIAS -> {
                            if (conIncidencias.isEmpty()) {
                                item { MensajeFiltroVacio("No hay ninguna jornada pendiente con incidencias en $temporadaActiva.") }
                            } else {
                                items(conIncidencias, key = { it.id }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                    )
                                }
                            }
                        }

                        FiltroCalendario.FUTURAS -> {
                            if (futurasPendientes.isEmpty()) {
                                item { MensajeFiltroVacio("No quedan jornadas futuras pendientes en $temporadaActiva.") }
                            } else {
                                items(futurasPendientes, key = { it.id }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
                                    )
                                }
                            }
                        }

                        FiltroCalendario.FINALIZADAS -> {
                            if (finalizadas.isEmpty()) {
                                item { MensajeFiltroVacio("Todavía no hay jornadas finalizadas en $temporadaActiva.") }
                            } else {
                                items(finalizadas, key = { it.id }) { j ->
                                    TarjetaJornadaCalendario(
                                        jornada = j,
                                        esCapitan = esCapitan,
                                        onVerPartidos = onIrAJornadas,
                                        onEditarFechas = { jornadaEditarFechas = j },
                                        onGestionarIncidencia = { jornadaEditarIncidencia = j }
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
        val sigNumero = (jornadasTemporada.maxOfOrNull { it.numero } ?: 0) + 1
        CalendarioJornadaFormDialog(
            titulo = "Añadir Jornada al Calendario",
            temporadaInicial = temporadaActiva,
            numeroInicial = sigNumero,
            existente = null,
            onDismiss = { mostrarModalNueva = false },
            onConfirm = { temp, num, rival, esLocal, fIni, fFin, fElegida ->
                temporadaActiva = temp
                onCrearJornadaCalendario(temp, num, rival, esLocal, fIni, fFin, fElegida)
                mostrarModalNueva = false
            }
        )
    }

    jornadaEditarFechas?.let { editando ->
        CalendarioJornadaFormDialog(
            titulo = "Editar Jornada ${editando.numero}",
            temporadaInicial = editando.temporadaEfectiva,
            numeroInicial = editando.numero,
            existente = editando,
            onDismiss = { jornadaEditarFechas = null },
            onConfirm = { temp, num, rival, esLocal, fIni, fFin, fElegida ->
                temporadaActiva = temp
                onActualizarCalendarioJornada(editando.id, temp, num, rival, esLocal, fIni, fFin, fElegida)
                jornadaEditarFechas = null
            }
        )
    }

    jornadaEditarIncidencia?.let { j ->
        IncidenciaJornadaDialog(
            jornada = j,
            onDismiss = { jornadaEditarIncidencia = null },
            onGuardarIncidencia = { motivo, nuevaFecha ->
                onGestionarIncidencia(j.id, j.numero, true, motivo, nuevaFecha)
                jornadaEditarIncidencia = null
            },
            onResolverIncidencia = { nuevaFecha ->
                onGestionarIncidencia(j.id, j.numero, false, null, nuevaFecha)
                jornadaEditarIncidencia = null
            }
        )
    }
}

@Composable
private fun ResumenEstadoCalendarioBox(
    titulo: String,
    cantidad: Int,
    colorAcento: Color,
    seleccionado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (seleccionado) Color(0xFF3A2D1D) else EpopeyaObsidianSurface,
        border = BorderStroke(if (seleccionado) 2.dp else 1.dp, colorAcento.copy(alpha = 0.8f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
        ) {
            Text(
                text = cantidad.toString(),
                color = colorAcento,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )
            Text(
                text = titulo,
                color = EpopeyaParchment.copy(alpha = 0.85f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CabeceraBloqueCalendario(
    icono: String,
    titulo: String,
    subtitulo: String,
    color: Color
) {
    Column(modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)) {
        Text(
            text = "$icono $titulo",
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
        )
        Text(
            text = subtitulo,
            color = EpopeyaParchment.copy(alpha = 0.7f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun MensajeFiltroVacio(texto: String) {
    GoldParchmentCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = texto,
            fontSize = 14.sp,
            color = EpopeyaMutedText
        )
    }
}

@Composable
private fun TarjetaJornadaCalendario(
    jornada: JornadaDto,
    esCapitan: Boolean,
    onVerPartidos: () -> Unit,
    onEditarFechas: () -> Unit,
    onGestionarIncidencia: () -> Unit
) {
    val bordeColor = when {
        jornada.tieneIncidenciaPendiente -> EpopeyaAmberWarning
        jornada.esFinalizada -> EpopeyaGreenSuccess
        else -> EpopeyaGold
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EpopeyaParchment),
        border = BorderStroke(2.dp, bordeColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EpopeyaObsidian
                    ) {
                        Text(
                            text = "J${jornada.numero}",
                            color = EpopeyaGoldBright,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "vs ${jornada.rival}",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = EpopeyaBronzeText
                        )
                        Text(
                            text = if (jornada.esLocal) "🏠 Jugamos en casa" else "🚗 Jugamos como visitantes",
                            fontSize = 12.sp,
                            color = EpopeyaMutedText
                        )
                    }
                }

                when {
                    jornada.esFinalizada -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EpopeyaGreenSuccess
                        ) {
                            Text(
                                text = "FINALIZADA (${jornada.marcadorGlobalPartidos})",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    jornada.tieneIncidenciaPendiente -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = EpopeyaAmberWarning
                        ) {
                            Text(
                                text = "INCIDENCIA",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    else -> JornadaEstadoChip(jornada.estado)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Fechas oficiales en las que se debe jugar la jornada
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EpopeyaParchmentMuted,
                border = BorderStroke(1.dp, EpopeyaGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🗓️", fontSize = 15.sp)
                    Text(
                        text = formatearFechasCalendarioJornada(jornada),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = EpopeyaBronzeText
                    )
                }
            }

            // Alerta destacada si hay incidencia (ej. suspendido por lluvia)
            if (jornada.tieneIncidenciaPendiente) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFF3E0),
                    border = BorderStroke(1.dp, EpopeyaAmberWarning),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "⚠️ Pendiente por incidencia: ${jornada.motivoIncidencia ?: "Aplazada"}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9A3412)
                        )
                        if (!jornada.fechaHoraElegida.isNullOrBlank()) {
                            Text(
                                text = "Nueva fecha prevista: ${formatearFechaHoraLegible(jornada.fechaHoraElegida)}",
                                fontSize = 12.sp,
                                color = EpopeyaBronzeText
                            )
                        }
                    }
                }
            }

            // Desglose rápido de resultados si ya finalizó o tiene algún partido jugado
            val partidosConResultado = jornada.partidos.filter { !it.resultado.isNullOrBlank() }
            if (partidosConResultado.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Marcadores: " + jornada.partidos
                        .sortedBy { it.numeroPartido }
                        .joinToString("  |  ") { "P${it.numeroPartido}: ${it.resultado ?: "Pend."}" },
                    fontSize = 12.sp,
                    color = EpopeyaMutedText,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onVerPartidos,
                    border = BorderStroke(1.dp, EpopeyaGoldDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Ver partidos", fontSize = 12.sp, color = EpopeyaBronzeText)
                }

                if (esCapitan) {
                    OutlinedButton(
                        onClick = onEditarFechas,
                        border = BorderStroke(1.dp, EpopeyaGoldDark),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Fechas", fontSize = 12.sp, color = EpopeyaBronzeText)
                    }

                    if (!jornada.esFinalizada) {
                        Button(
                            onClick = onGestionarIncidencia,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (jornada.tieneIncidenciaPendiente) EpopeyaAmberWarning else EpopeyaGoldDark
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (jornada.tieneIncidenciaPendiente) "Editar / Resolver incidencia" else "Incidencia / Lluvia",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarioJornadaFormDialog(
    titulo: String,
    temporadaInicial: String,
    numeroInicial: Int,
    existente: JornadaDto?,
    onDismiss: () -> Unit,
    onConfirm: (
        temporada: String,
        numero: Int,
        rival: String,
        esLocal: Boolean,
        fechaInicioRango: String?,
        fechaFinRango: String?,
        fechaHoraElegida: String?
    ) -> Unit
) {
    var temporada by remember { mutableStateOf(temporadaInicial) }
    var numeroTxt by remember { mutableStateOf(numeroInicial.toString()) }
    var rival by remember { mutableStateOf(existente?.rival ?: "") }
    var esLocal by remember { mutableStateOf(existente?.esLocal ?: true) }
    var fechaInicio by remember { mutableStateOf(existente?.fechaInicioRango ?: "2027-01-15") }
    var fechaFin by remember { mutableStateOf(existente?.fechaFinRango ?: "2027-01-17") }
    var fechaExacta by remember { mutableStateOf(existente?.fechaHoraElegida ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        title = { Text(titulo, fontWeight = FontWeight.Bold, color = EpopeyaBronzeText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorMsg != null) {
                    Text(errorMsg!!, color = EpopeyaRedDanger, fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = temporada,
                        onValueChange = { temporada = it },
                        label = { Text("Temporada (ej: 2026/2027)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = numeroTxt,
                        onValueChange = { numeroTxt = it },
                        label = { Text("Nº Jornada") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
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
                        label = { Text("En casa (Local)") }
                    )
                    FilterChip(
                        selected = !esLocal,
                        onClick = { esLocal = false },
                        label = { Text("Visitante") }
                    )
                }
                Text(
                    text = "Fechas en las que debe jugarse la jornada (AAAA-MM-DD):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = EpopeyaBronzeText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fechaInicio,
                        onValueChange = { fechaInicio = it },
                        label = { Text("Desde (AAAA-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fechaFin,
                        onValueChange = { fechaFin = it },
                        label = { Text("Hasta (AAAA-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = fechaExacta,
                    onValueChange = { fechaExacta = it },
                    label = { Text("Fecha/hora cerrada opcional (AAAA-MM-DDTHH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val num = numeroTxt.trim().toIntOrNull()
                    if (num == null || rival.isBlank() || temporada.isBlank()) {
                        errorMsg = "Indica temporada, número de jornada y rival."
                        return@Button
                    }
                    onConfirm(
                        temporada.trim(),
                        num,
                        rival.trim(),
                        esLocal,
                        fechaInicio.trim().ifBlank { null },
                        fechaFin.trim().ifBlank { null },
                        fechaExacta.trim().ifBlank { null }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
            ) {
                Text("Guardar en calendario")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun IncidenciaJornadaDialog(
    jornada: JornadaDto,
    onDismiss: () -> Unit,
    onGuardarIncidencia: (motivo: String, nuevaFechaHora: String?) -> Unit,
    onResolverIncidencia: (nuevaFechaHora: String?) -> Unit
) {
    val motivosRapidos = listOf(
        "Suspendido por lluvia",
        "Pistas inundadas / no disponibles",
        "Aplazado por acuerdo con el rival",
        "Falta de suministro / meteorología"
    )
    var motivo by remember { mutableStateOf(jornada.motivoIncidencia ?: motivosRapidos.first()) }
    var nuevaFecha by remember { mutableStateOf(jornada.fechaHoraElegida ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        title = {
            Text(
                text = "Incidencia · Jornada ${jornada.numero} (vs ${jornada.rival})",
                fontWeight = FontWeight.Bold,
                color = EpopeyaBronzeText
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Selecciona un motivo rápido o escribe el detalle:",
                    fontSize = 12.sp,
                    color = EpopeyaMutedText
                )
                motivosRapidos.forEach { preset ->
                    val activo = motivo == preset
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (activo) Color(0xFFFFF3E0) else EpopeyaParchmentMuted,
                        border = BorderStroke(1.dp, if (activo) EpopeyaAmberWarning else EpopeyaGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { motivo = preset }
                    ) {
                        Text(
                            text = preset,
                            fontSize = 13.sp,
                            fontWeight = if (activo) FontWeight.Bold else FontWeight.Normal,
                            color = EpopeyaBronzeText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = { Text("Motivo de la incidencia") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nuevaFecha,
                    onValueChange = { nuevaFecha = it },
                    label = { Text("Nueva fecha acordada opcional (AAAA-MM-DDTHH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (jornada.tieneIncidenciaPendiente) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { onResolverIncidencia(nuevaFecha.trim().ifBlank { null }) },
                        border = BorderStroke(1.dp, EpopeyaGreenSuccess),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ Marcar incidencia como resuelta",
                            color = EpopeyaGreenSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onGuardarIncidencia(
                        motivo.trim().ifBlank { "Suspendida / Aplazada" },
                        nuevaFecha.trim().ifBlank { null }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = EpopeyaAmberWarning)
            ) {
                Text("Guardar incidencia")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
