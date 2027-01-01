package com.example.epopeyaap.controller;

import com.example.epopeyaap.dto.AccederConCodigoRequest;
import com.example.epopeyaap.dto.ActivarCapitanInicialRequest;
import com.example.epopeyaap.dto.EstadoOnboardingResponse;
import com.example.epopeyaap.dto.TeamSnapshotResponse;
import com.example.epopeyaap.service.OnboardingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/onboarding")
@RequiredArgsConstructor
public class OnboardingController {

    private final OnboardingService onboardingService;

    @GetMapping("/estado")
    public EstadoOnboardingResponse obtenerEstado() {
        return onboardingService.obtenerEstadoInicial();
    }

    @PostMapping("/activar-capitan")
    @ResponseStatus(HttpStatus.CREATED)
    public TeamSnapshotResponse activarCapitanInicial(@Valid @RequestBody ActivarCapitanInicialRequest request) {
        return onboardingService.activarCapitanInicial(request);
    }

    @PostMapping("/acceder")
    public TeamSnapshotResponse accederConCodigo(@Valid @RequestBody AccederConCodigoRequest request) {
        return onboardingService.accederConCodigo(request);
    }
}
