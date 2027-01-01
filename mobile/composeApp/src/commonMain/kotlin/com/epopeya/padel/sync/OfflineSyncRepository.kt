package com.epopeya.padel.sync

import com.epopeya.padel.config.BackendConfig
import com.epopeya.padel.model.*
import com.epopeya.padel.network.ApiException
import com.epopeya.padel.network.EpopeyaApiClient
import com.epopeya.padel.platform.LocalPersistenceDriver
import com.epopeya.padel.platform.NetworkMonitor
import com.epopeya.padel.platform.defaultBackendBaseUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class OfflineAlertNotice(
    val titulo: String,
    val mensaje: String
)

data class AppUiState(
    val isReady: Boolean = false,
    val serverBaseUrl: String = defaultBackendBaseUrl(),
    val codigoAcceso: String? = null,
    val snapshot: TeamSnapshotResponse? = null,
    val pendingMutations: List<SyncMutationDto> = emptyList(),
    val isOnline: Boolean = true,
    val isSyncing: Boolean = false,
    val isAuthenticating: Boolean = false,
    val isCheckingOnboarding: Boolean = false,
    val onboardingStatus: EstadoOnboardingResponse? = null,
    val authError: String? = null,
    val offlineAlert: OfflineAlertNotice? = null,
    val bannerInfo: String? = null,
    val newlyAssignedCaptainCode: String? = null
) {
    val isAuthenticated: Boolean get() = codigoAcceso != null && snapshot != null
    val esCapitan: Boolean get() = snapshot?.jugadorActual?.rol == Rol.CAPITAN
    val pendingCount: Int get() = pendingMutations.size
}

class OfflineSyncRepository(
    private val persistenceDriver: LocalPersistenceDriver = LocalPersistenceDriver(),
    private val networkMonitor: NetworkMonitor = NetworkMonitor(),
    private val apiClient: EpopeyaApiClient = EpopeyaApiClient()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val syncMutex = Mutex()
    private val storageJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    init {
        cargarEstadoPersistido()
        observarConectividad()
    }

    private fun cargarEstadoPersistido() {
        val raw = try {
            persistenceDriver.loadBundleJson()
        } catch (_: Exception) {
            null
        }
        val bundle = if (!raw.isNullOrBlank()) {
            try {
                storageJson.decodeFromString<LocalOfflineBundle>(raw)
            } catch (_: Exception) {
                null
            }
        } else null

        val storedUrl = bundle?.session?.serverBaseUrl
        val effectiveUrl = when {
            storedUrl.isNullOrBlank() -> defaultBackendBaseUrl()
            BackendConfig.hasProductionUrl && (storedUrl.contains("localhost") || storedUrl.contains("10.0.2.2")) ->
                defaultBackendBaseUrl()
            else -> storedUrl
        }

        _state.update {
            it.copy(
                isReady = true,
                serverBaseUrl = effectiveUrl,
                codigoAcceso = bundle?.session?.codigoAcceso,
                snapshot = bundle?.snapshot?.let(LocalTeamEngine::recalcularEstadisticas),
                pendingMutations = bundle?.pendingMutations ?: emptyList(),
                isOnline = networkMonitor.isOnline.value
            )
        }

        if (bundle?.session != null) {
            scope.launch { sincronizarAhora(silencioso = true) }
        } else {
            comprobarEstadoOnboarding()
        }
    }

    private fun observarConectividad() {
        scope.launch {
            networkMonitor.isOnline.collect { online ->
                val estabaOffline = !_state.value.isOnline
                _state.update { it.copy(isOnline = online) }
                if (online && (estabaOffline || _state.value.pendingMutations.isNotEmpty()) && _state.value.isAuthenticated) {
                    sincronizarAhora(silencioso = true)
                }
            }
        }
    }

    private fun persistirActual() {
        val st = _state.value
        val session = st.codigoAcceso?.let {
            StoredSession(codigoAcceso = it, serverBaseUrl = st.serverBaseUrl)
        }
        val bundle = LocalOfflineBundle(
            session = session,
            snapshot = st.snapshot,
            pendingMutations = st.pendingMutations,
            lastSyncedIso = Clock.System.now().toString()
        )
        try {
            persistenceDriver.saveBundleJson(storageJson.encodeToString(bundle))
        } catch (_: Exception) {
        }
    }

    fun actualizarServerUrl(nuevaUrl: String) {
        _state.update { it.copy(serverBaseUrl = nuevaUrl.trim().ifBlank { defaultBackendBaseUrl() }) }
        persistirActual()
        if (!_state.value.isAuthenticated) {
            comprobarEstadoOnboarding()
        }
    }

    fun descartarAlertaOffline() {
        _state.update { it.copy(offlineAlert = null) }
    }

    fun descartarBanner() {
        _state.update { it.copy(bannerInfo = null) }
    }

    fun descartarModalCodigoCapitanInicial() {
        _state.update { it.copy(newlyAssignedCaptainCode = null) }
    }

    fun limpiarErrorAuth() {
        _state.update { it.copy(authError = null) }
    }

    // ==================== ONBOARDING EQUIPO ÚNICO DEL CLIENTE ====================

    fun comprobarEstadoOnboarding() {
        scope.launch {
            _state.update { it.copy(isCheckingOnboarding = true, authError = null) }
            val url = _state.value.serverBaseUrl
            try {
                val estado = apiClient.consultarEstadoOnboarding(url)
                _state.update {
                    it.copy(
                        isCheckingOnboarding = false,
                        onboardingStatus = estado
                    )
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isCheckingOnboarding = false
                    )
                }
            }
        }
    }

    fun activarCapitanInicial(
        nombre: String,
        apellidos: String,
        fechaNacimientoIso: String,
        posicion: Posicion
    ) {
        scope.launch {
            _state.update { it.copy(isAuthenticating = true, authError = null) }
            val url = _state.value.serverBaseUrl
            try {
                val snap = apiClient.activarCapitanInicial(
                    baseUrl = url,
                    request = ActivarCapitanInicialRequest(
                        nombre = nombre.trim(),
                        apellidos = apellidos.trim(),
                        fechaNacimiento = fechaNacimientoIso.trim(),
                        posicion = posicion
                    )
                )
                val codigo = snap.jugadorActual.codigoAcceso ?: ""
                _state.update {
                    it.copy(
                        isAuthenticating = false,
                        codigoAcceso = codigo,
                        snapshot = LocalTeamEngine.recalcularEstadisticas(snap),
                        pendingMutations = emptyList(),
                        newlyAssignedCaptainCode = codigo
                    )
                }
                persistirActual()
            } catch (e: ApiException) {
                _state.update { it.copy(isAuthenticating = false, authError = e.message) }
                if (e.statusCode == 403) {
                    comprobarEstadoOnboarding()
                }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = "No se pudo conectar con el servidor ($url). Verifica tu red o la URL del servidor para completar la activación inicial."
                    )
                }
            }
        }
    }

    fun accederConCodigo(codigoInput: String) {
        val codigo = codigoInput.trim().uppercase()
        if (codigo.isBlank()) {
            _state.update { it.copy(authError = "Introduce tu código de jugador.") }
            return
        }
        scope.launch {
            _state.update { it.copy(isAuthenticating = true, authError = null) }
            val url = _state.value.serverBaseUrl
            try {
                val snap = apiClient.accederConCodigo(baseUrl = url, codigo = codigo)
                _state.update {
                    it.copy(
                        isAuthenticating = false,
                        codigoAcceso = codigo,
                        snapshot = LocalTeamEngine.recalcularEstadisticas(snap),
                        pendingMutations = emptyList()
                    )
                }
                persistirActual()
            } catch (e: ApiException) {
                _state.update { it.copy(isAuthenticating = false, authError = e.message) }
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = "Sin conexión con el servidor ($url). La primera vinculación del código requiere red; después podrás usar toda la app sin cobertura."
                    )
                }
            }
        }
    }

    fun cerrarSesionDispositivo() {
        persistenceDriver.clear()
        _state.update {
            AppUiState(
                isReady = true,
                serverBaseUrl = it.serverBaseUrl,
                isOnline = networkMonitor.isOnline.value
            )
        }
        comprobarEstadoOnboarding()
    }

    // ==================== MOTOR DE MUTACIÓN + SYNC ====================

    private fun registrarYEncolarMutacion(
        mutation: SyncMutationDto,
        descripcionAccion: String
    ) {
        val currentSnap = _state.value.snapshot ?: return
        val nuevoSnap = LocalTeamEngine.applyMutation(currentSnap, mutation)
        val nuevaCola = _state.value.pendingMutations + mutation

        _state.update {
            it.copy(
                snapshot = nuevoSnap,
                pendingMutations = nuevaCola
            )
        }
        persistirActual()

        if (!networkMonitor.isOnline.value) {
            mostrarAvisoOffline(descripcionAccion)
            return
        }

        scope.launch {
            val sincronizado = sincronizarAhora(silencioso = true)
            if (!sincronizado && _state.value.pendingMutations.any { it.mutationId == mutation.mutationId }) {
                mostrarAvisoOffline(descripcionAccion)
            }
        }
    }

    private fun mostrarAvisoOffline(descripcionAccion: String) {
        _state.update {
            it.copy(
                offlineAlert = OfflineAlertNotice(
                    titulo = "Sin conexión a red",
                    mensaje = "$descripcionAccion se ha guardado en tu dispositivo, pero ahora mismo no hay conexión con el servidor. " +
                            "Los cambios se enviarán y aplicarán automáticamente en cuanto se detecte red (el capitán y el resto de jugadores no podrán verlo de forma instantánea)."
                )
            )
        }
    }

    suspend fun sincronizarAhora(silencioso: Boolean = false): Boolean = syncMutex.withLock {
        val st = _state.value
        val codigo = st.codigoAcceso ?: return false
        val baseUrl = st.serverBaseUrl

        _state.update { it.copy(isSyncing = true) }
        return try {
            if (st.pendingMutations.isNotEmpty()) {
                val enviadas = st.pendingMutations
                val resp = apiClient.pushMutations(
                    baseUrl = baseUrl,
                    codigoAcceso = codigo,
                    mutations = enviadas
                )
                val procesadasIds = (resp.appliedMutationIds + resp.conflicts.map { it.mutationId }).toSet()
                val restantes = _state.value.pendingMutations.filterNot { it.mutationId in procesadasIds }

                var snapReconciliado = LocalTeamEngine.recalcularEstadisticas(resp.snapshot)
                restantes.forEach { pendiente ->
                    snapReconciliado = LocalTeamEngine.applyMutation(snapReconciliado, pendiente)
                }

                val avisoConflicto = resp.conflicts.firstOrNull()?.let {
                    "Aviso al sincronizar: ${it.mensaje}"
                } ?: if (!silencioso) "Cambios sincronizados correctamente" else null

                _state.update {
                    it.copy(
                        isSyncing = false,
                        isOnline = true,
                        snapshot = snapReconciliado,
                        pendingMutations = restantes,
                        bannerInfo = avisoConflicto ?: it.bannerInfo
                    )
                }
                persistirActual()
                true
            } else {
                val snap = apiClient.fetchSnapshot(baseUrl = baseUrl, codigoAcceso = codigo)
                var snapReconciliado = LocalTeamEngine.recalcularEstadisticas(snap)
                _state.value.pendingMutations.forEach { pendiente ->
                    snapReconciliado = LocalTeamEngine.applyMutation(snapReconciliado, pendiente)
                }
                _state.update {
                    it.copy(
                        isSyncing = false,
                        isOnline = true,
                        snapshot = snapReconciliado,
                        bannerInfo = if (!silencioso) "Datos actualizados" else it.bannerInfo
                    )
                }
                persistirActual()
                true
            }
        } catch (e: ApiException) {
            _state.update {
                it.copy(
                    isSyncing = false,
                    bannerInfo = if (!silencioso) e.message else it.bannerInfo
                )
            }
            false
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    isSyncing = false,
                    bannerInfo = if (!silencioso) "Sin conexión con el servidor. Trabajando en modo local." else it.bannerInfo
                )
            }
            false
        }
    }

    fun forzarSincronizacionManual() {
        scope.launch { sincronizarAhora(silencioso = false) }
    }

    // ==================== ACCIONES DE NEGOCIO ====================

    fun crearJugador(nombre: String, apellidos: String, fechaNacimientoIso: String, posicion: Posicion) {
        val snap = _state.value.snapshot ?: return
        val existentes = snap.jugadores.mapNotNull { it.codigoAcceso }.toSet()
        val codigoLocal = generarCodigoJugadorLocal(snap.equipo.nombre, existentes)
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CREAR_JUGADOR,
                clientTimestamp = Clock.System.now().toString(),
                jugador = JugadorPayload(
                    id = generarUuidV4(),
                    nombre = nombre,
                    apellidos = apellidos,
                    fechaNacimiento = fechaNacimientoIso,
                    posicion = posicion,
                    codigoAcceso = codigoLocal
                )
            ),
            descripcionAccion = "El alta del jugador $nombre"
        )
    }

    fun actualizarJugador(id: String, nombre: String, apellidos: String, fechaNacimientoIso: String, posicion: Posicion) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ACTUALIZAR_JUGADOR,
                clientTimestamp = Clock.System.now().toString(),
                jugador = JugadorPayload(
                    id = id,
                    nombre = nombre,
                    apellidos = apellidos,
                    fechaNacimiento = fechaNacimientoIso,
                    posicion = posicion
                )
            ),
            descripcionAccion = "La actualización de datos del jugador"
        )
    }

    fun eliminarJugador(jugadorId: String, nombreJugador: String) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ELIMINAR_JUGADOR,
                clientTimestamp = Clock.System.now().toString(),
                targetId = jugadorId
            ),
            descripcionAccion = "La baja de $nombreJugador"
        )
    }

    fun cederCapitania(nuevoCapitanId: String, nombreNuevoCapitan: String) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CEDER_CAPITANIA,
                clientTimestamp = Clock.System.now().toString(),
                targetId = nuevoCapitanId
            ),
            descripcionAccion = "La cesión de la capitanía a $nombreNuevoCapitan"
        )
    }

    fun actualizarEquipo(nombre: String, urlLigaOficial: String?) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ACTUALIZAR_EQUIPO,
                clientTimestamp = Clock.System.now().toString(),
                equipo = EquipoPayload(nombre = nombre, urlLigaOficial = urlLigaOficial)
            ),
            descripcionAccion = "La configuración del equipo"
        )
    }

    fun crearJornada(
        numero: Int,
        equipoLocal: String,
        rival: String,
        esLocal: Boolean,
        fechaLimiteEncuesta: String?,
        partidosDraft: List<PartidoCreatePayload>,
        temporada: String = TEMPORADA_DEFECTO,
        fechaInicioRango: String? = null,
        fechaFinRango: String? = null,
        fechaHoraElegida: String? = null
    ) {
        val partidosCompletos = if (partidosDraft.isNotEmpty()) {
            partidosDraft
        } else {
            (1..3).map { num ->
                PartidoCreatePayload(
                    id = generarUuidV4(),
                    convocatoriaId = generarUuidV4(),
                    numeroPartido = num,
                    fechaHora = fechaHoraElegida
                )
            }
        }
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CREAR_JORNADA,
                clientTimestamp = Clock.System.now().toString(),
                jornada = JornadaPayload(
                    id = generarUuidV4(),
                    temporada = temporada,
                    numero = numero,
                    equipoLocal = equipoLocal,
                    rival = rival,
                    esLocal = esLocal,
                    fechaInicioRango = fechaInicioRango,
                    fechaFinRango = fechaFinRango,
                    fechaHoraElegida = fechaHoraElegida,
                    fechaLimiteEncuesta = fechaLimiteEncuesta,
                    partidos = partidosCompletos
                )
            ),
            descripcionAccion = "La creación de la Jornada $numero ($temporada)"
        )
    }

    fun actualizarCalendarioJornada(
        jornadaId: String,
        temporada: String,
        numero: Int,
        rival: String,
        esLocal: Boolean,
        fechaInicioRango: String?,
        fechaFinRango: String?,
        fechaHoraElegida: String?
    ) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ACTUALIZAR_CALENDARIO_JORNADA,
                clientTimestamp = Clock.System.now().toString(),
                calendarioJornada = CalendarioJornadaPayload(
                    jornadaId = jornadaId,
                    temporada = temporada,
                    numero = numero,
                    rival = rival,
                    esLocal = esLocal,
                    fechaInicioRango = fechaInicioRango,
                    fechaFinRango = fechaFinRango,
                    fechaHoraElegida = fechaHoraElegida
                )
            ),
            descripcionAccion = "La actualización de fechas de la Jornada $numero"
        )
    }

    fun gestionarIncidenciaJornada(
        jornadaId: String,
        numeroJornada: Int,
        activa: Boolean,
        motivoIncidencia: String?,
        nuevaFechaHoraElegida: String?
    ) {
        val accion = if (activa) {
            "El registro de incidencia en la Jornada $numeroJornada (${motivoIncidencia ?: "Aplazada"})"
        } else {
            "La resolución de incidencia de la Jornada $numeroJornada"
        }
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.GESTIONAR_INCIDENCIA_JORNADA,
                clientTimestamp = Clock.System.now().toString(),
                incidenciaJornada = IncidenciaJornadaPayload(
                    jornadaId = jornadaId,
                    activa = activa,
                    motivoIncidencia = motivoIncidencia,
                    nuevaFechaHoraElegida = nuevaFechaHoraElegida
                )
            ),
            descripcionAccion = accion
        )
    }

    fun eliminarJornada(jornadaId: String, numeroJornada: Int) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ELIMINAR_JORNADA,
                clientTimestamp = Clock.System.now().toString(),
                targetId = jornadaId
            ),
            descripcionAccion = "El borrado de la Jornada $numeroJornada"
        )
    }

    fun asignarConvocado(partidoId: String, convocatoriaIdExistente: String?, slot: Int, jugadorId: String?) {
        val accion = if (jugadorId == null) "La desconvocatoria del jugador" else "El cambio en la convocatoria"
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ASIGNAR_CONVOCADO,
                clientTimestamp = Clock.System.now().toString(),
                asignarConvocado = AsignarConvocadoPayload(
                    convocatoriaId = convocatoriaIdExistente ?: generarUuidV4(),
                    partidoId = partidoId,
                    slot = slot,
                    jugadorId = jugadorId
                )
            ),
            descripcionAccion = accion
        )
    }

    fun confirmarOCancelarConvocatoria(partidoId: String, slot: Int, confirmado: Boolean) {
        val accion = if (confirmado) "Tu confirmación de asistencia a la convocatoria" else "Tu baja de la confirmación de convocatoria"
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CONFIRMAR_CONVOCATORIA,
                clientTimestamp = Clock.System.now().toString(),
                confirmarConvocatoria = ConfirmarConvocatoriaPayload(
                    partidoId = partidoId,
                    slot = slot,
                    confirmado = confirmado
                )
            ),
            descripcionAccion = accion
        )
    }

    fun actualizarVisitantes(partidoId: String, visitante1: String, visitante2: String) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.ACTUALIZAR_VISITANTES,
                clientTimestamp = Clock.System.now().toString(),
                visitantes = VisitantesPayload(
                    partidoId = partidoId,
                    parejaVisitante1 = visitante1,
                    parejaVisitante2 = visitante2
                )
            ),
            descripcionAccion = "El registro de la pareja visitante"
        )
    }

    fun registrarResultado(partidoId: String, resultadoTexto: String, ganado: Boolean) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.REGISTRAR_RESULTADO,
                clientTimestamp = Clock.System.now().toString(),
                resultado = ResultadoPayload(
                    partidoId = partidoId,
                    resultado = resultadoTexto,
                    ganado = ganado
                )
            ),
            descripcionAccion = "El resultado del partido ($resultadoTexto)"
        )
    }

    fun marcarNoPresentado(partidoId: String) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.MARCAR_NO_PRESENTADO,
                clientTimestamp = Clock.System.now().toString(),
                targetId = partidoId
            ),
            descripcionAccion = "El marcado de No Presentado (N.P.)"
        )
    }

    fun responderDisponibilidad(jornadaId: String, jugadorId: String, disponible: Boolean) {
        val texto = if (disponible) "Tu disponibilidad (SÍ puedo jugar)" else "Tu respuesta de disponibilidad (NO puedo jugar)"
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.RESPONDER_DISPONIBILIDAD,
                clientTimestamp = Clock.System.now().toString(),
                disponibilidad = DisponibilidadPayload(
                    id = generarUuidV4(),
                    jornadaId = jornadaId,
                    jugadorId = jugadorId,
                    disponible = disponible
                )
            ),
            descripcionAccion = texto
        )
    }

    fun bloquearDisponibilidad(jornadaId: String, bloqueada: Boolean) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.BLOQUEAR_DISPONIBILIDAD,
                clientTimestamp = Clock.System.now().toString(),
                bloquearDisponibilidad = BloquearDisponibilidadPayload(
                    jornadaId = jornadaId,
                    bloqueada = bloqueada
                )
            ),
            descripcionAccion = if (bloqueada) "El cierre de la encuesta de disponibilidad" else "La reapertura de la encuesta"
        )
    }

    fun crearEleccionFecha(numeroJornada: Int, contrincante: String, fechasIso: List<String>) {
        val jornadaExistenteId = _state.value.snapshot?.jornadas
            ?.firstOrNull { it.numero == numeroJornada }?.id ?: generarUuidV4()

        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CREAR_ELECCION_FECHA,
                clientTimestamp = Clock.System.now().toString(),
                eleccionFecha = EleccionFechaPayload(
                    id = generarUuidV4(),
                    jornadaId = jornadaExistenteId,
                    numeroJornada = numeroJornada,
                    contrincante = contrincante,
                    opciones = fechasIso.map { OpcionFechaPayload(id = generarUuidV4(), fechaHora = it) }
                )
            ),
            descripcionAccion = "La creación de la votación de fecha"
        )
    }

    fun votarFecha(opcionFechaId: String, votado: Boolean) {
        val texto = if (votado) "Tu voto para la fecha del partido" else "La retirada de tu voto de fecha"
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.VOTAR_FECHA,
                clientTimestamp = Clock.System.now().toString(),
                votoFecha = VotoFechaPayload(
                    id = generarUuidV4(),
                    opcionFechaId = opcionFechaId,
                    votado = votado
                )
            ),
            descripcionAccion = texto
        )
    }

    fun cerrarEleccionFecha(eleccionId: String) {
        registrarYEncolarMutacion(
            mutation = SyncMutationDto(
                mutationId = generarUuidV4(),
                tipo = TipoMutacion.CERRAR_ELECCION_FECHA,
                clientTimestamp = Clock.System.now().toString(),
                targetId = eleccionId
            ),
            descripcionAccion = "El cierre de la votación de fecha"
        )
    }
}
