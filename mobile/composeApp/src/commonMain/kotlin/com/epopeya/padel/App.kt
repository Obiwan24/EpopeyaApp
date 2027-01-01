package com.epopeya.padel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.platform.copyTextToClipboard
import com.epopeya.padel.platform.openExternalBrowser
import com.epopeya.padel.sync.OfflineSyncRepository
import com.epopeya.padel.ui.screens.*
import com.epopeya.padel.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun App(
    repository: OfflineSyncRepository = remember { OfflineSyncRepository() }
) {
    val uiState by repository.state.collectAsState()
    var currentSection by remember { mutableStateOf<AppSection?>(null) }
    var transientMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.bannerInfo) {
        val msg = uiState.bannerInfo
        if (!msg.isNullOrBlank()) {
            transientMessage = msg
            delay(3500)
            repository.descartarBanner()
            if (transientMessage == msg) transientMessage = null
        }
    }

    LaunchedEffect(transientMessage) {
        val msg = transientMessage
        if (!msg.isNullOrBlank()) {
            delay(3500)
            if (transientMessage == msg) transientMessage = null
        }
    }

    EpopeyaTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!uiState.isAuthenticated) {
                currentSection = null
                OnboardingScreen(
                    uiState = uiState,
                    onAccederConCodigo = repository::accederConCodigo,
                    onActivarCapitanInicial = repository::activarCapitanInicial,
                    onReintentarEstado = repository::comprobarEstadoOnboarding,
                    onActualizarServerUrl = repository::actualizarServerUrl
                )
            } else {
                val snapshot = uiState.snapshot!!
                when (currentSection) {
                    null -> DashboardScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onNavigate = { currentSection = it },
                        onOpenClasificacion = {
                            val url = snapshot.equipo.urlLigaOficial
                            if (!url.isNullOrBlank()) {
                                openExternalBrowser(url)
                            } else {
                                transientMessage = if (uiState.esCapitan) {
                                    "Configura la URL oficial de la liga en Mi Perfil."
                                } else {
                                    "El capitán aún no ha configurado el enlace oficial de la liga."
                                }
                            }
                        },
                        onSyncClick = repository::forzarSincronizacionManual
                    )

                    AppSection.CALENDARIO -> CalendarioScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onIrAJornadas = { currentSection = AppSection.JORNADAS },
                        onCrearJornadaCalendario = { temp, num, rival, esLocal, fIni, fFin, fElegida ->
                            repository.crearJornada(
                                numero = num,
                                equipoLocal = if (esLocal) snapshot.equipo.nombre else rival,
                                rival = rival,
                                esLocal = esLocal,
                                fechaLimiteEncuesta = null,
                                partidosDraft = emptyList(),
                                temporada = temp,
                                fechaInicioRango = fIni,
                                fechaFinRango = fFin,
                                fechaHoraElegida = fElegida
                            )
                        },
                        onActualizarCalendarioJornada = repository::actualizarCalendarioJornada,
                        onGestionarIncidencia = repository::gestionarIncidenciaJornada
                    )

                    AppSection.JUGADORES -> JugadoresScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onCrearJugador = repository::crearJugador,
                        onActualizarJugador = repository::actualizarJugador,
                        onEliminarJugador = repository::eliminarJugador,
                        onMostrarMensaje = { transientMessage = it }
                    )

                    AppSection.JORNADAS -> JornadasScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onGoToConvocatoria = { currentSection = AppSection.CONVOCATORIA },
                        onActualizarVisitantes = repository::actualizarVisitantes,
                        onRegistrarResultado = repository::registrarResultado,
                        onMarcarNoPresentado = repository::marcarNoPresentado,
                        onEliminarJornada = repository::eliminarJornada
                    )

                    AppSection.CONVOCATORIA -> ConvocatoriaScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onCrearJornadaCompleta = { num, local, rival, esLocal, partidos ->
                            repository.crearJornada(num, local, rival, esLocal, null, partidos)
                        },
                        onAsignarConvocado = repository::asignarConvocado,
                        onConfirmarOCancelar = repository::confirmarOCancelarConvocatoria
                    )

                    AppSection.DISPONIBILIDAD -> DisponibilidadScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onCrearEncuestaDisponibilidad = { num, rival, esLocal, limite ->
                            repository.crearJornada(
                                numero = num,
                                equipoLocal = if (esLocal) snapshot.equipo.nombre else rival,
                                rival = rival,
                                esLocal = esLocal,
                                fechaLimiteEncuesta = limite,
                                partidosDraft = emptyList()
                            )
                        },
                        onResponder = repository::responderDisponibilidad,
                        onBloquear = repository::bloquearDisponibilidad
                    )

                    AppSection.VOTOS_FECHA -> EleccionesFechaScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onCrearEleccion = repository::crearEleccionFecha,
                        onVotarFecha = repository::votarFecha,
                        onCerrarEleccion = repository::cerrarEleccionFecha
                    )

                    AppSection.ESTADISTICAS -> EstadisticasScreen(
                        snapshot = snapshot,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual
                    )

                    AppSection.PERFIL, AppSection.CLASIFICACION -> PerfilScreen(
                        snapshot = snapshot,
                        codigoAcceso = uiState.codigoAcceso ?: "",
                        serverBaseUrl = uiState.serverBaseUrl,
                        isOnline = uiState.isOnline,
                        isSyncing = uiState.isSyncing,
                        pendingCount = uiState.pendingCount,
                        onBack = { currentSection = null },
                        onSyncClick = repository::forzarSincronizacionManual,
                        onActualizarMiPerfil = { nom, ape, fecha, pos ->
                            repository.actualizarJugador(snapshot.jugadorActual.id, nom, ape, fecha, pos)
                        },
                        onActualizarEquipo = repository::actualizarEquipo,
                        onCederCapitania = repository::cederCapitania,
                        onActualizarServerUrl = repository::actualizarServerUrl,
                        onDesvincularDispositivo = {
                            currentSection = null
                            repository.cerrarSesionDispositivo()
                        },
                        onMostrarMensaje = { transientMessage = it }
                    )
                }
            }

            // Aviso flotante no intrusivo
            transientMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF231C14),
                    border = BorderStroke(1.5.dp, EpopeyaGold),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    Text(
                        text = msg,
                        color = EpopeyaParchment,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Modal emergente explícito cuando no hay red o no es posible sincronizar
            uiState.offlineAlert?.let { notice ->
                OfflineWarningModal(
                    notice = notice,
                    pendingCount = uiState.pendingCount,
                    onDismiss = repository::descartarAlertaOffline
                )
            }

            // Modal de bienvenida con el código personal del Capitán asignado automáticamente al estrenar la app
            uiState.newlyAssignedCaptainCode?.let { codigo ->
                AlertDialog(
                    onDismissRequest = repository::descartarModalCodigoCapitanInicial,
                    containerColor = EpopeyaParchment,
                    title = {
                        Text(
                            text = "👑 ¡Capitanía asignada!",
                            fontWeight = FontWeight.ExtraBold,
                            color = EpopeyaBronzeText
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Al ser el primero en abrir la aplicación se te ha asignado automáticamente el rol de Capitán. Guarda tu código personal por si quieres entrar desde otro móvil o tablet:",
                                fontSize = 13.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EpopeyaObsidian,
                                border = BorderStroke(1.5.dp, EpopeyaGold)
                            ) {
                                Text(
                                    text = codigo,
                                    color = EpopeyaGoldBright,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                            Text(
                                text = "Ahora puedes ir a Jugadores para dar de alta a tu plantilla y facilitar a cada uno su código. Si en el futuro dejas la capitanía, podrás cederla a otro jugador desde Mi Perfil.",
                                fontSize = 12.sp,
                                color = EpopeyaMutedText
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                copyTextToClipboard(codigo)
                                repository.descartarModalCodigoCapitanInicial()
                                transientMessage = "Código de capitán $codigo copiado"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                        ) {
                            Text("Copiar código y empezar")
                        }
                    }
                )
            }
        }
    }
}
