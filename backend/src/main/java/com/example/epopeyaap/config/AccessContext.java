package com.example.epopeyaap.config;

import com.example.epopeyaap.enums.Rol;
import com.example.epopeyaap.exception.ForbiddenOperationException;
import com.example.epopeyaap.exception.UnauthorizedAccessException;
import com.example.epopeyaap.model.entity.Jugador;
import jakarta.servlet.http.HttpServletRequest;

public final class AccessContext {

    public static final String ATTR_JUGADOR = "epopeya.authenticated.jugador";
    public static final String HEADER_ACCESS_CODE = "X-Access-Code";

    private AccessContext() {
    }

    public static Jugador getJugador(HttpServletRequest request) {
        Object attr = request.getAttribute(ATTR_JUGADOR);
        if (attr instanceof Jugador jugador) {
            return jugador;
        }
        throw new UnauthorizedAccessException("Código de acceso no proporcionado o inválido.");
    }

    public static Jugador requireCapitan(HttpServletRequest request) {
        Jugador jugador = getJugador(request);
        if (jugador.getRol() != Rol.CAPITAN) {
            throw new ForbiddenOperationException("Solo el capitán puede realizar esta acción.");
        }
        return jugador;
    }
}
