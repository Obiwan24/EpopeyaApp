package com.example.epopeyaap.config;

import com.example.epopeyaap.exception.UnauthorizedAccessException;
import com.example.epopeyaap.model.entity.Jugador;
import com.example.epopeyaap.repository.JugadorRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AccessCodeInterceptor implements HandlerInterceptor {

    private final JugadorRepository jugadorRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String rawCode = request.getHeader(AccessContext.HEADER_ACCESS_CODE);
        if (!StringUtils.hasText(rawCode)) {
            throw new UnauthorizedAccessException("Falta la cabecera X-Access-Code.");
        }

        String cleanCode = rawCode.trim().toUpperCase();
        Jugador jugador = jugadorRepository.findByCodigoAccesoIgnoreCaseAndEliminadoFalse(cleanCode)
                .orElseThrow(() -> new UnauthorizedAccessException("Código de acceso no válido o dado de baja."));

        request.setAttribute(AccessContext.ATTR_JUGADOR, jugador);
        return true;
    }
}
