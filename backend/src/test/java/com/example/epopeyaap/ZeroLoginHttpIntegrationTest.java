package com.example.epopeyaap;

import com.example.epopeyaap.config.AccessContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ZeroLoginHttpIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void endpointsHttpValidanCodigoAccesoYSincronizanJson() throws Exception {
        // Sin X-Access-Code devuelve 401
        mockMvc.perform(get("/api/v1/sync/snapshot"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").exists());

        // Health es público
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        // Crear equipo por HTTP
        String crearJson = """
                {
                  "nombreEquipo": "ESPARTANOS",
                  "nombreCapitan": "Elena",
                  "apellidosCapitan": "Smash",
                  "fechaNacimientoCapitan": "1993-04-12",
                  "posicionCapitan": "DRIVE"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/onboarding/crear-equipo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.equipo.nombre").value("ESPARTANOS"))
                .andExpect(jsonPath("$.jugadorActual.rol").value("CAPITAN"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Matcher m = Pattern.compile("\"codigoAcceso\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        assertTrue(m.find());
        String codigoAcceso = m.group(1);

        // Con X-Access-Code devuelve el snapshot completo
        mockMvc.perform(get("/api/v1/sync/snapshot")
                        .header(AccessContext.HEADER_ACCESS_CODE, codigoAcceso))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.equipo.nombre").value("ESPARTANOS"));
    }
}
