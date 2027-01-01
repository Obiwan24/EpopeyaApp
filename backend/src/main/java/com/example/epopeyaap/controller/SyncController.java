package com.example.epopeyaap.controller;

import com.example.epopeyaap.config.AccessContext;
import com.example.epopeyaap.dto.SyncPushRequest;
import com.example.epopeyaap.dto.SyncPushResponse;
import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.service.SnapshotService;
import com.example.epopeyaap.service.SyncService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/sync")
@RequiredArgsConstructor
public class SyncController {

    private final SnapshotService snapshotService;
    private final SyncService syncService;

    @GetMapping("/snapshot")
    public TeamSnapshotResponse obtenerSnapshot(HttpServletRequest httpRequest) {
        Jugador jugador = AccessContext.getJugador(httpRequest);
        return snapshotService.construirSnapshot(jugador.getId());
    }

    @PostMapping("/push")
    public SyncPushResponse pushMutaciones(
            HttpServletRequest httpRequest,
            @Valid @RequestBody SyncPushRequest request
    ) {
        Jugador jugador = AccessContext.getJugador(httpRequest);
        return syncService.procesarMutaciones(jugador, request);
    }
}
