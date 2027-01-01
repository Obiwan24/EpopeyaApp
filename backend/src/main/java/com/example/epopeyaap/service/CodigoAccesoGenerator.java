package com.example.epopeyaap.service;

import com.example.epopeyaap.repository.JugadorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
public class CodigoAccesoGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JugadorRepository jugadorRepository;

    public String resolverCodigoUnico(String nombreEquipo, String codigoPropuesto) {
        if (StringUtils.hasText(codigoPropuesto)) {
            String limpio = codigoPropuesto.trim().toUpperCase();
            if (!jugadorRepository.existsByCodigoAccesoIgnoreCase(limpio)) {
                return limpio;
            }
        }
        String prefijo = construirPrefijo(nombreEquipo);
        for (int intento = 0; intento < 50; intento++) {
            String candidato = prefijo + "-" + sufijoAleatorio(4);
            if (!jugadorRepository.existsByCodigoAccesoIgnoreCase(candidato)) {
                return candidato;
            }
        }
        return prefijo + "-" + sufijoAleatorio(6);
    }

    private String construirPrefijo(String nombreEquipo) {
        if (!StringUtils.hasText(nombreEquipo)) {
            return "PADL";
        }
        String soloLetras = nombreEquipo.toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (soloLetras.length() >= 4) {
            return soloLetras.substring(0, 4);
        }
        return String.format("%-4s", soloLetras).replace(' ', 'X');
    }

    private String sufijoAleatorio(int longitud) {
        StringBuilder sb = new StringBuilder(longitud);
        for (int i = 0; i < longitud; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
