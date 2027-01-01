package com.epopeya.padel.sync

import com.epopeya.padel.model.*
import kotlinx.datetime.Clock

object LocalTeamEngine {

    fun applyMutation(
        current: TeamSnapshotResponse,
        mutation: SyncMutationDto
    ): TeamSnapshotResponse {
        val actorId = current.jugadorActual.id
        val equipoId = current.equipo.id
        val nowIso = mutation.clientTimestamp ?: Clock.System.now().toString()

        val updated = when (mutation.tipo) {
            TipoMutacion.CREAR_JUGADOR -> {
                val p = mutation.jugador ?: return current
                if (current.jugadores.any { it.id == p.id }) return current
                val existentes = current.jugadores.mapNotNull { it.codigoAcceso }.toSet()
                val codigo = p.codigoAcceso ?: generarCodigoJugadorLocal(current.equipo.nombre, existentes)
                val nuevo = JugadorDto(
                    id = p.id,
                    equipoId = equipoId,
                    nombre = p.nombre.trim(),
                    apellidos = p.apellidos.trim(),
                    fechaNacimiento = p.fechaNacimiento.trim(),
                    edad = calcularEdadDesdeIso(p.fechaNacimiento) ?: 0,
                    posicion = p.posicion,
                    rol = Rol.JUGADOR,
                    codigoAcceso = codigo,
                    eliminado = false,
                    updatedAt = nowIso
                )
                current.copy(jugadores = (current.jugadores + nuevo).sortedWith(compareBy({ it.nombre }, { it.apellidos })))
            }

            TipoMutacion.ACTUALIZAR_JUGADOR -> {
                val p = mutation.jugador ?: return current
                val lista = current.jugadores.map { j ->
                    if (j.id == p.id) {
                        j.copy(
                            nombre = p.nombre.trim().ifBlank { j.nombre },
                            apellidos = p.apellidos.trim().ifBlank { j.apellidos },
                            fechaNacimiento = p.fechaNacimiento.trim().ifBlank { j.fechaNacimiento },
                            edad = calcularEdadDesdeIso(p.fechaNacimiento) ?: j.edad,
                            posicion = p.posicion,
                            updatedAt = nowIso
                        )
                    } else j
                }
                val nuevoActual = lista.firstOrNull { it.id == actorId } ?: current.jugadorActual
                current.copy(jugadores = lista, jugadorActual = nuevoActual)
            }

            TipoMutacion.ELIMINAR_JUGADOR -> {
                val targetId = mutation.targetId ?: return current
                if (targetId == actorId) return current
                current.copy(
                    jugadores = current.jugadores.filterNot { it.id == targetId },
                    disponibilidades = current.disponibilidades.filterNot { it.jugadorId == targetId },
                    eleccionesFecha = current.eleccionesFecha.map { ef ->
                        ef.copy(opciones = ef.opciones.map { op ->
                            op.copy(votantesIds = op.votantesIds.filterNot { it == targetId })
                        })
                    }
                )
            }

            TipoMutacion.CEDER_CAPITANIA -> {
                val nuevoCapitanId = mutation.targetId ?: return current
                if (current.jugadorActual.rol != Rol.CAPITAN || nuevoCapitanId == actorId) return current
                if (current.jugadores.none { it.id == nuevoCapitanId && !it.eliminado }) return current

                val nuevosJugadores = current.jugadores.map { j ->
                    when (j.id) {
                        actorId -> j.copy(rol = Rol.JUGADOR, updatedAt = nowIso)
                        nuevoCapitanId -> j.copy(rol = Rol.CAPITAN, codigoAcceso = null, updatedAt = nowIso)
                        else -> j.copy(codigoAcceso = null)
                    }
                }
                val nuevoActual = nuevosJugadores.firstOrNull { it.id == actorId }
                    ?: current.jugadorActual.copy(rol = Rol.JUGADOR, updatedAt = nowIso)
                current.copy(
                    jugadorActual = nuevoActual,
                    jugadores = nuevosJugadores
                )
            }

            TipoMutacion.ACTUALIZAR_EQUIPO -> {
                val p = mutation.equipo ?: return current
                current.copy(
                    equipo = current.equipo.copy(
                        nombre = p.nombre.trim().ifBlank { current.equipo.nombre },
                        urlLigaOficial = p.urlLigaOficial?.trim()?.ifBlank { null },
                        updatedAt = nowIso
                    )
                )
            }

            TipoMutacion.CREAR_JORNADA -> {
                val p = mutation.jornada ?: return current
                val tempObjetivo = p.temporada.trim().ifBlank { TEMPORADA_DEFECTO }
                val existente = current.jornadas.firstOrNull {
                    it.id == p.id || (it.numero == p.numero && it.temporadaEfectiva.equals(tempObjetivo, ignoreCase = true))
                }
                val jornadaId = existente?.id ?: p.id

                val basePartidosPorNum = existente?.partidos?.associateBy { it.numeroPartido }?.toMutableMap()
                    ?: mutableMapOf()

                p.partidos.forEach { pReq ->
                    val prev = basePartidosPorNum[pReq.numeroPartido]
                    val pId = prev?.id ?: pReq.id
                    val prevConv = prev?.convocatoria
                    val cId = prevConv?.id ?: pReq.convocatoriaId

                    val j1Cambio = pReq.jugador1Id != null && pReq.jugador1Id != prevConv?.jugador1Id
                    val j2Cambio = pReq.jugador2Id != null && pReq.jugador2Id != prevConv?.jugador2Id

                    val nuevaConv = ConvocatoriaDto(
                        id = cId,
                        partidoId = pId,
                        jugador1Id = pReq.jugador1Id ?: prevConv?.jugador1Id,
                        jugador2Id = pReq.jugador2Id ?: prevConv?.jugador2Id,
                        confirmadoJugador1 = if (j1Cambio) false else (prevConv?.confirmadoJugador1 ?: false),
                        confirmadoJugador2 = if (j2Cambio) false else (prevConv?.confirmadoJugador2 ?: false),
                        updatedAt = nowIso
                    )

                    basePartidosPorNum[pReq.numeroPartido] = PartidoDto(
                        id = pId,
                        jornadaId = jornadaId,
                        numeroPartido = pReq.numeroPartido,
                        lugar = pReq.lugar?.trim()?.ifBlank { prev?.lugar } ?: prev?.lugar,
                        fechaHora = pReq.fechaHora?.trim()?.ifBlank { prev?.fechaHora } ?: prev?.fechaHora,
                        jugadorLocal1Id = if (j1Cambio) null else prev?.jugadorLocal1Id,
                        jugadorLocal2Id = if (j2Cambio) null else prev?.jugadorLocal2Id,
                        parejaVisitante1 = prev?.parejaVisitante1,
                        parejaVisitante2 = prev?.parejaVisitante2,
                        resultado = prev?.resultado,
                        estado = prev?.estado ?: EstadoPartido.PENDIENTE,
                        ganado = prev?.ganado,
                        convocatoria = nuevaConv,
                        updatedAt = nowIso
                    )
                }

                for (num in 1..3) {
                    if (!basePartidosPorNum.containsKey(num)) {
                        val nuevoPId = generarUuidV4()
                        basePartidosPorNum[num] = PartidoDto(
                            id = nuevoPId,
                            jornadaId = jornadaId,
                            numeroPartido = num,
                            fechaHora = p.fechaHoraElegida?.trim()?.ifBlank { null },
                            convocatoria = ConvocatoriaDto(
                                id = generarUuidV4(),
                                partidoId = nuevoPId,
                                updatedAt = nowIso
                            ),
                            updatedAt = nowIso
                        )
                    }
                }

                val nuevoEstado = recalcularEstadoJornada(
                    basePartidosPorNum.values.toList(),
                    existente?.motivoIncidencia
                )
                val nuevaJornada = JornadaDto(
                    id = jornadaId,
                    equipoId = equipoId,
                    temporada = tempObjetivo,
                    numero = p.numero,
                    equipoLocal = p.equipoLocal?.trim()?.ifBlank { null } ?: existente?.equipoLocal ?: current.equipo.nombre,
                    rival = p.rival.trim(),
                    esLocal = p.esLocal,
                    fechaInicioRango = p.fechaInicioRango?.trim()?.ifBlank { null } ?: existente?.fechaInicioRango,
                    fechaFinRango = p.fechaFinRango?.trim()?.ifBlank { null } ?: existente?.fechaFinRango,
                    fechaHoraElegida = p.fechaHoraElegida?.trim()?.ifBlank { null } ?: existente?.fechaHoraElegida,
                    fechaLimiteEncuesta = p.fechaLimiteEncuesta?.trim()?.ifBlank { null } ?: existente?.fechaLimiteEncuesta,
                    motivoIncidencia = if (nuevoEstado == EstadoJornada.FINALIZADA) null else existente?.motivoIncidencia,
                    estado = nuevoEstado,
                    partidos = basePartidosPorNum.values.sortedBy { it.numeroPartido },
                    updatedAt = nowIso
                )

                val otras = current.jornadas.filterNot { it.id == jornadaId }
                current.copy(jornadas = (otras + nuevaJornada).sortedByDescending { it.numero })
            }

            TipoMutacion.ACTUALIZAR_CALENDARIO_JORNADA -> {
                val p = mutation.calendarioJornada ?: return current
                val jornadas = current.jornadas.map { j ->
                    if (j.id != p.jornadaId) j
                    else j.copy(
                        temporada = p.temporada.trim().ifBlank { j.temporadaEfectiva },
                        numero = p.numero,
                        rival = p.rival.trim().ifBlank { j.rival },
                        esLocal = p.esLocal,
                        equipoLocal = if (p.esLocal) current.equipo.nombre else p.rival.trim().ifBlank { j.rival },
                        fechaInicioRango = p.fechaInicioRango?.trim()?.ifBlank { null },
                        fechaFinRango = p.fechaFinRango?.trim()?.ifBlank { null },
                        fechaHoraElegida = p.fechaHoraElegida?.trim()?.ifBlank { null },
                        updatedAt = nowIso
                    )
                }.sortedByDescending { it.numero }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.GESTIONAR_INCIDENCIA_JORNADA -> {
                val p = mutation.incidenciaJornada ?: return current
                val jornadas = current.jornadas.map { j ->
                    if (j.id != p.jornadaId) j
                    else if (p.activa) {
                        val motivo = p.motivoIncidencia?.trim()?.ifBlank { null } ?: "Suspendida / Aplazada"
                        j.copy(
                            motivoIncidencia = motivo,
                            fechaHoraElegida = p.nuevaFechaHoraElegida?.trim()?.ifBlank { null } ?: j.fechaHoraElegida,
                            estado = if (j.estado == EstadoJornada.FINALIZADA) EstadoJornada.FINALIZADA else EstadoJornada.APLAZADA,
                            updatedAt = nowIso
                        )
                    } else {
                        val nuevoEst = recalcularEstadoJornada(j.partidos, null)
                        j.copy(
                            motivoIncidencia = null,
                            fechaHoraElegida = p.nuevaFechaHoraElegida?.trim()?.ifBlank { null } ?: j.fechaHoraElegida,
                            estado = nuevoEst,
                            updatedAt = nowIso
                        )
                    }
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.ELIMINAR_JORNADA -> {
                val targetId = mutation.targetId ?: return current
                current.copy(
                    jornadas = current.jornadas.filterNot { it.id == targetId },
                    disponibilidades = current.disponibilidades.filterNot { it.jornadaId == targetId },
                    eleccionesFecha = current.eleccionesFecha.filterNot { it.jornadaId == targetId }
                )
            }

            TipoMutacion.ASIGNAR_CONVOCADO -> {
                val p = mutation.asignarConvocado ?: return current
                val jornadas = current.jornadas.map { j ->
                    j.copy(partidos = j.partidos.map { part ->
                        if (part.id != p.partidoId) part
                        else {
                            val baseConv = part.convocatoria ?: ConvocatoriaDto(
                                id = p.convocatoriaId,
                                partidoId = part.id,
                                updatedAt = nowIso
                            )
                            if (p.slot == 1) {
                                part.copy(
                                    jugadorLocal1Id = null,
                                    convocatoria = baseConv.copy(
                                        jugador1Id = p.jugadorId,
                                        confirmadoJugador1 = false,
                                        updatedAt = nowIso
                                    ),
                                    updatedAt = nowIso
                                )
                            } else {
                                part.copy(
                                    jugadorLocal2Id = null,
                                    convocatoria = baseConv.copy(
                                        jugador2Id = p.jugadorId,
                                        confirmadoJugador2 = false,
                                        updatedAt = nowIso
                                    ),
                                    updatedAt = nowIso
                                )
                            }
                        }
                    })
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.CONFIRMAR_CONVOCATORIA -> {
                val p = mutation.confirmarConvocatoria ?: return current
                val jornadas = current.jornadas.map { j ->
                    j.copy(partidos = j.partidos.map { part ->
                        if (part.id != p.partidoId) part
                        else {
                            val conv = part.convocatoria ?: return@map part
                            if (p.slot == 1) {
                                part.copy(
                                    jugadorLocal1Id = if (p.confirmado) conv.jugador1Id else null,
                                    convocatoria = conv.copy(confirmadoJugador1 = p.confirmado, updatedAt = nowIso),
                                    updatedAt = nowIso
                                )
                            } else {
                                part.copy(
                                    jugadorLocal2Id = if (p.confirmado) conv.jugador2Id else null,
                                    convocatoria = conv.copy(confirmadoJugador2 = p.confirmado, updatedAt = nowIso),
                                    updatedAt = nowIso
                                )
                            }
                        }
                    })
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.ACTUALIZAR_VISITANTES -> {
                val p = mutation.visitantes ?: return current
                val jornadas = current.jornadas.map { j ->
                    j.copy(partidos = j.partidos.map { part ->
                        if (part.id != p.partidoId) part
                        else part.copy(
                            parejaVisitante1 = p.parejaVisitante1?.trim()?.ifBlank { null },
                            parejaVisitante2 = p.parejaVisitante2?.trim()?.ifBlank { null },
                            updatedAt = nowIso
                        )
                    })
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.REGISTRAR_RESULTADO -> {
                val p = mutation.resultado ?: return current
                val jornadas = current.jornadas.map { j ->
                    val nuevosPartidos = j.partidos.map { part ->
                        if (part.id != p.partidoId) part
                        else part.copy(
                            resultado = p.resultado.trim(),
                            ganado = p.ganado,
                            estado = EstadoPartido.FINALIZADO,
                            updatedAt = nowIso
                        )
                    }
                    val nuevoEst = recalcularEstadoJornada(nuevosPartidos, j.motivoIncidencia)
                    j.copy(
                        partidos = nuevosPartidos,
                        estado = nuevoEst,
                        motivoIncidencia = if (nuevoEst == EstadoJornada.FINALIZADA) null else j.motivoIncidencia,
                        updatedAt = nowIso
                    )
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.MARCAR_NO_PRESENTADO -> {
                val partidoId = mutation.targetId ?: return current
                val jornadas = current.jornadas.map { j ->
                    val nuevosPartidos = j.partidos.map { part ->
                        if (part.id != partidoId) part
                        else part.copy(
                            resultado = "N.P.",
                            ganado = true,
                            estado = EstadoPartido.NO_PRESENTADO,
                            updatedAt = nowIso
                        )
                    }
                    val nuevoEst = recalcularEstadoJornada(nuevosPartidos, j.motivoIncidencia)
                    j.copy(
                        partidos = nuevosPartidos,
                        estado = nuevoEst,
                        motivoIncidencia = if (nuevoEst == EstadoJornada.FINALIZADA) null else j.motivoIncidencia,
                        updatedAt = nowIso
                    )
                }
                current.copy(jornadas = jornadas)
            }

            TipoMutacion.RESPONDER_DISPONIBILIDAD -> {
                val p = mutation.disponibilidad ?: return current
                val idx = current.disponibilidades.indexOfFirst {
                    it.jornadaId == p.jornadaId && it.jugadorId == p.jugadorId
                }
                val nuevas = current.disponibilidades.toMutableList()
                if (idx >= 0) {
                    nuevas[idx] = nuevas[idx].copy(
                        disponible = p.disponible,
                        fechaRespuesta = nowIso,
                        updatedAt = nowIso
                    )
                } else {
                    nuevas.add(
                        DisponibilidadDto(
                            id = p.id,
                            jornadaId = p.jornadaId,
                            jugadorId = p.jugadorId,
                            disponible = p.disponible,
                            fechaRespuesta = nowIso,
                            bloqueada = false,
                            updatedAt = nowIso
                        )
                    )
                }
                current.copy(disponibilidades = nuevas)
            }

            TipoMutacion.BLOQUEAR_DISPONIBILIDAD -> {
                val p = mutation.bloquearDisponibilidad ?: return current
                val existentesPorJugador = current.disponibilidades
                    .filter { it.jornadaId == p.jornadaId }
                    .associateBy { it.jugadorId }

                val actualizadasJornada = current.jugadores.map { jug ->
                    val prev = existentesPorJugador[jug.id]
                    prev?.copy(bloqueada = p.bloqueada, updatedAt = nowIso)
                        ?: DisponibilidadDto(
                            id = generarUuidV4(),
                            jornadaId = p.jornadaId,
                            jugadorId = jug.id,
                            disponible = false,
                            bloqueada = p.bloqueada,
                            updatedAt = nowIso
                        )
                }
                val otras = current.disponibilidades.filterNot { it.jornadaId == p.jornadaId }
                current.copy(disponibilidades = otras + actualizadasJornada)
            }

            TipoMutacion.CREAR_ELECCION_FECHA -> {
                val p = mutation.eleccionFecha ?: return current
                var jornadasActuales = current.jornadas
                val jornadaExistente = jornadasActuales.firstOrNull {
                    (p.jornadaId != null && it.id == p.jornadaId) || it.numero == p.numeroJornada
                }
                val jornadaAsociada = if (jornadaExistente != null) {
                    jornadaExistente
                } else {
                    val nuevaJId = p.jornadaId ?: generarUuidV4()
                    val partidosVacios = (1..3).map { num ->
                        val pId = generarUuidV4()
                        PartidoDto(
                            id = pId,
                            jornadaId = nuevaJId,
                            numeroPartido = num,
                            convocatoria = ConvocatoriaDto(id = generarUuidV4(), partidoId = pId, updatedAt = nowIso),
                            updatedAt = nowIso
                        )
                    }
                    val nuevaJornada = JornadaDto(
                        id = nuevaJId,
                        equipoId = equipoId,
                        numero = p.numeroJornada,
                        equipoLocal = p.contrincante.trim(),
                        rival = p.contrincante.trim(),
                        esLocal = false,
                        partidos = partidosVacios,
                        updatedAt = nowIso
                    )
                    jornadasActuales = (jornadasActuales + nuevaJornada).sortedByDescending { it.numero }
                    nuevaJornada
                }

                val nuevaEleccion = EleccionFechaDto(
                    id = p.id,
                    equipoId = equipoId,
                    jornadaId = jornadaAsociada.id,
                    numeroJornada = jornadaAsociada.numero,
                    contrincante = p.contrincante.trim(),
                    cerrada = false,
                    opciones = p.opciones.map { op ->
                        OpcionFechaDto(
                            id = op.id,
                            eleccionFechaId = p.id,
                            fechaHora = op.fechaHora.trim(),
                            votantesIds = emptyList()
                        )
                    },
                    updatedAt = nowIso
                )
                current.copy(
                    jornadas = jornadasActuales,
                    eleccionesFecha = listOf(nuevaEleccion) + current.eleccionesFecha.filterNot { it.id == p.id }
                )
            }

            TipoMutacion.VOTAR_FECHA -> {
                val p = mutation.votoFecha ?: return current
                val nuevasElecciones = current.eleccionesFecha.map { ef ->
                    ef.copy(opciones = ef.opciones.map { op ->
                        if (op.id != p.opcionFechaId) op
                        else {
                            val nuevosVotos = if (p.votado) {
                                if (actorId in op.votantesIds) op.votantesIds else op.votantesIds + actorId
                            } else {
                                op.votantesIds.filterNot { it == actorId }
                            }
                            op.copy(votantesIds = nuevosVotos)
                        }
                    })
                }
                current.copy(eleccionesFecha = nuevasElecciones)
            }

            TipoMutacion.CERRAR_ELECCION_FECHA -> {
                val eleccionId = mutation.targetId ?: return current
                val eleccion = current.eleccionesFecha.firstOrNull { it.id == eleccionId } ?: return current
                val ganadora = eleccion.opciones.maxByOrNull { it.votantesIds.size }

                val nuevasJornadas = if (ganadora != null) {
                    current.jornadas.map { j ->
                        if (j.id != eleccion.jornadaId) j
                        else j.copy(
                            fechaHoraElegida = ganadora.fechaHora,
                            partidos = j.partidos.map { part ->
                                if (part.fechaHora.isNullOrBlank()) part.copy(fechaHora = ganadora.fechaHora) else part
                            },
                            updatedAt = nowIso
                        )
                    }
                } else current.jornadas

                val nuevasElecciones = current.eleccionesFecha.map { ef ->
                    if (ef.id == eleccionId) ef.copy(cerrada = true, updatedAt = nowIso) else ef
                }
                current.copy(jornadas = nuevasJornadas, eleccionesFecha = nuevasElecciones)
            }
        }

        return recalcularEstadisticas(updated)
    }

    fun recalcularEstadisticas(snapshot: TeamSnapshotResponse): TeamSnapshotResponse {
        val dispCount = mutableMapOf<String, Int>()
        val convCount = mutableMapOf<String, Int>()
        val pgCount = mutableMapOf<String, Int>()
        val ppCount = mutableMapOf<String, Int>()
        val setsCount = mutableMapOf<String, Int>()
        val juegosCount = mutableMapOf<String, Int>()

        val jornadasActivasIds = snapshot.jornadas.map { it.id }.toSet()

        snapshot.disponibilidades.forEach { d ->
            if (d.jornadaId in jornadasActivasIds && d.disponible) {
                dispCount[d.jugadorId] = (dispCount[d.jugadorId] ?: 0) + 1
            }
        }

        snapshot.jornadas.forEach { j ->
            j.partidos.forEach { p ->
                val convocados = buildSet {
                    p.convocatoria?.jugador1Id?.let { add(it) }
                    p.convocatoria?.jugador2Id?.let { add(it) }
                    p.jugadorLocal1Id?.let { add(it) }
                    p.jugadorLocal2Id?.let { add(it) }
                }
                convocados.forEach { jId ->
                    convCount[jId] = (convCount[jId] ?: 0) + 1
                }

                val acabado = p.estado == EstadoPartido.FINALIZADO || p.estado == EstadoPartido.NO_PRESENTADO
                if (acabado && p.ganado != null) {
                    val participantes = buildSet {
                        p.jugadorLocal1Id?.let { add(it) }
                        p.jugadorLocal2Id?.let { add(it) }
                        if (isEmpty()) {
                            p.convocatoria?.jugador1Id?.let { add(it) }
                            p.convocatoria?.jugador2Id?.let { add(it) }
                        }
                    }
                    val (sets, juegos) = contarSetsYJuegos(p.resultado)
                    participantes.forEach { jId ->
                        if (p.ganado) {
                            pgCount[jId] = (pgCount[jId] ?: 0) + 1
                        } else {
                            ppCount[jId] = (ppCount[jId] ?: 0) + 1
                        }
                        setsCount[jId] = (setsCount[jId] ?: 0) + sets
                        juegosCount[jId] = (juegosCount[jId] ?: 0) + juegos
                    }
                }
            }
        }

        fun enriquecer(j: JugadorDto): JugadorDto = j.copy(
            edad = calcularEdadDesdeIso(j.fechaNacimiento) ?: j.edad,
            estadistica = EstadisticaJugadorDto(
                vecesDisponible = dispCount[j.id] ?: 0,
                vecesConvocado = convCount[j.id] ?: 0,
                partidosGanados = pgCount[j.id] ?: 0,
                partidosPerdidos = ppCount[j.id] ?: 0,
                setGanados = setsCount[j.id] ?: 0,
                juegosGanados = juegosCount[j.id] ?: 0
            )
        )

        val nuevosJugadores = snapshot.jugadores.map(::enriquecer)
        val nuevoActual = nuevosJugadores.firstOrNull { it.id == snapshot.jugadorActual.id }
            ?: enriquecer(snapshot.jugadorActual)

        return snapshot.copy(
            jugadorActual = nuevoActual,
            jugadores = nuevosJugadores
        )
    }

    private fun recalcularEstadoJornada(
        partidos: List<PartidoDto>,
        motivoIncidencia: String?
    ): EstadoJornada {
        if (partidos.isEmpty()) {
            return if (!motivoIncidencia.isNullOrBlank()) EstadoJornada.APLAZADA else EstadoJornada.PENDIENTE
        }
        val todosAcabados = partidos.all {
            it.estado == EstadoPartido.FINALIZADO || it.estado == EstadoPartido.NO_PRESENTADO
        }
        val algunoEnJuego = partidos.any { it.estado == EstadoPartido.EN_JUEGO }
        val algunoAcabado = partidos.any {
            it.estado == EstadoPartido.FINALIZADO || it.estado == EstadoPartido.NO_PRESENTADO
        }
        val algunoAplazado = partidos.any { it.estado == EstadoPartido.APLAZADO }

        return when {
            todosAcabados -> EstadoJornada.FINALIZADA
            !motivoIncidencia.isNullOrBlank() || algunoAplazado -> EstadoJornada.APLAZADA
            algunoEnJuego || algunoAcabado -> EstadoJornada.EN_JUEGO
            else -> EstadoJornada.PENDIENTE
        }
    }

    private fun contarSetsYJuegos(resultado: String?): Pair<Int, Int> {
        if (resultado.isNullOrBlank()) return 0 to 0
        var sets = 0
        var juegos = 0
        resultado.trim().split(Regex("\\s+")).forEach { bloque ->
            val partes = bloque.split('-')
            if (partes.size == 2) {
                val local = partes[0].trim().toIntOrNull()
                val visit = partes[1].trim().toIntOrNull()
                if (local != null && visit != null) {
                    juegos += local
                    if (local > visit) sets++
                }
            }
        }
        return sets to juegos
    }
}
