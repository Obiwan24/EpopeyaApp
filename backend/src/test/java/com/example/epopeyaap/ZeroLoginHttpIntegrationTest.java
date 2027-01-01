package com.example.epopeyaap;

import com.example.epopeyaap.config.AccessContext;
import com.example.epopeyaap.repository.JugadorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ZeroLoginHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JugadorRepository jugadorRepository;

    @BeforeEach
    void limpiarJugadores() {
        jugadorRepository.deleteAll();
    }

    @Test
    void primerUsuarioEnAbrirRecibeCapitaniaAutomaticaYSiguientesUsanCodigo() throws Exception {
        // Sin X-Access-Code devuelve 401
        mockMvc.perform(get("/api/v1/sync/snapshot"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").exists());

        // 1. Al entregar la app al cliente, estado indica capitanAsignado = false
        mockMvc.perform(get("/api/v1/onboarding/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreEquipo").value("EPOPEYA"))
                .andExpect(jsonPath("$.capitanAsignado").value(false));

        // 2. El primero en abrir la app queda registrado automáticamente como CAPITAN
        String primerUsuarioJson = """
                {
                  "nombre": "Elena",
                  "apellidos": "Smash",
                  "fechaNacimiento": "1993-04-12",
                  "posicion": "DRIVE"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/onboarding/activar-capitan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(primerUsuarioJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipo.nombre").value("EPOPEYA"))
                .andExpect(jsonPath("$.jugadorActual.rol").value("CAPITAN"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"codigoAcceso\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        assertTrue(m.find());
        String codigoCapitan = m.group(1);

        // 3. Ahora estado indica capitanAsignado = true y nadie más puede reclamar capitanía inicial
        mockMvc.perform(get("/api/v1/onboarding/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capitanAsignado").value(true));

        mockMvc.perform(post("/api/v1/onboarding/activar-capitan")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(primerUsuarioJson))
                .andExpect(status().isForbidden());

        // 4. Con X-Access-Code obtiene el snapshot completo
        mockMvc.perform(get("/api/v1/sync/snapshot")
                        .header(AccessContext.HEADER_ACCESS_CODE, codigoCapitan))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipo.nombre").value("EPOPEYA"));

        // 5. Preflight CORS desde Cloudflare Pages (Safari iOS / Chrome) con X-Access-Code
        mockMvc.perform(options("/api/v1/sync/push")
                        .header("Origin", "https://epopeya-padel.pages.dev")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type, x-access-code"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://epopeya-padel.pages.dev"));
    }
}
