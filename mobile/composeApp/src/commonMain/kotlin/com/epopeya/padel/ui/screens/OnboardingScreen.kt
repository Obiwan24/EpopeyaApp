package com.epopeya.padel.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.Posicion
import com.epopeya.padel.model.calcularEdadDesdeIso
import com.epopeya.padel.sync.AppUiState
import com.epopeya.padel.ui.theme.*
import epopeyamobile.composeapp.generated.resources.Res
import epopeyamobile.composeapp.generated.resources.fondo
import epopeyamobile.composeapp.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

@Composable
fun OnboardingScreen(
    uiState: AppUiState,
    onAccederConCodigo: (String) -> Unit,
    onActivarCapitanInicial: (
        nombre: String,
        apellidos: String,
        fechaNacimiento: String,
        posicion: Posicion
    ) -> Unit,
    onReintentarEstado: () -> Unit,
    onActualizarServerUrl: (String) -> Unit
) {
    var codigoInput by remember { mutableStateOf("") }

    var nombreCapitan by remember { mutableStateOf("") }
    var apellidosCapitan by remember { mutableStateOf("") }
    var fechaNacimiento by remember { mutableStateOf("1994-05-15") }
    var posicion by remember { mutableStateOf(Posicion.AMBOS) }

    var mostrarAjusteServidor by remember { mutableStateOf(false) }
    var serverUrlDraft by remember(uiState.serverBaseUrl) { mutableStateOf(uiState.serverBaseUrl) }
    var errorValidacionLocal by remember { mutableStateOf<String?>(null) }

    val nombreEquipo = uiState.onboardingStatus?.nombreEquipo ?: "EPOPEYA PÁDEL"
    val esPrimerUsuarioSinCapitan = uiState.onboardingStatus != null && !uiState.onboardingStatus.capitanAsignado

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EpopeyaObsidian)
    ) {
        Image(
            painter = painterResource(Res.drawable.fondo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.25f,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GoldParchmentCard(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(Res.drawable.logo),
                        contentDescription = "Logo Equipo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = nombreEquipo.uppercase(),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EpopeyaBronzeText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Aplicación oficial del equipo · Acceso Zero-Login",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(18.dp))

                val mensajeError = errorValidacionLocal ?: uiState.authError
                if (!mensajeError.isNullOrBlank()) {
                    Surface(
                        color = EpopeyaRedDanger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EpopeyaRedDanger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mensajeError,
                            color = EpopeyaRedDanger,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (uiState.isCheckingOnboarding && uiState.onboardingStatus == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = EpopeyaGoldDark)
                        Text(
                            text = "Comprobando configuración del equipo…",
                            fontSize = 13.sp,
                            color = EpopeyaMutedText
                        )
                    }
                } else if (esPrimerUsuarioSinCapitan) {
                    // Primer usuario que abre la app entregada al cliente -> Rol automático de CAPITÁN
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF8E7),
                        border = BorderStroke(1.5.dp, EpopeyaGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "👑 Asignación automática de Capitán",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = EpopeyaGoldDark
                            )
                            Text(
                                text = "Eres el primero en abrir la aplicación del equipo, por lo que se te asignará automáticamente el rol de Capitán. Completa tus datos de jugador para iniciar el equipo y dar de alta al resto de compañeros.",
                                fontSize = 12.sp,
                                color = EpopeyaBronzeText,
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = nombreCapitan,
                        onValueChange = { nombreCapitan = it },
                        label = { Text("Tu nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apellidosCapitan,
                        onValueChange = { apellidosCapitan = it },
                        label = { Text("Tus apellidos") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    val edadPrevia = calcularEdadDesdeIso(fechaNacimiento)
                    OutlinedTextField(
                        value = fechaNacimiento,
                        onValueChange = { fechaNacimiento = it },
                        label = {
                            Text(
                                if (edadPrevia != null) "Fecha nacimiento (AAAA-MM-DD) · $edadPrevia años"
                                else "Fecha nacimiento (AAAA-MM-DD)"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Tu posición en pista:", fontSize = 13.sp, color = EpopeyaMutedText)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Posicion.entries.forEach { pos ->
                            FilterChip(
                                selected = posicion == pos,
                                onClick = { posicion = pos },
                                label = { Text(pos.etiqueta) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (nombreCapitan.isBlank() || apellidosCapitan.isBlank()) {
                                errorValidacionLocal = "Introduce tu nombre y apellidos."
                                return@Button
                            }
                            if (calcularEdadDesdeIso(fechaNacimiento) == null) {
                                errorValidacionLocal = "Introduce tu fecha de nacimiento en formato AAAA-MM-DD (ej: 1994-05-15)."
                                return@Button
                            }
                            errorValidacionLocal = null
                            onActivarCapitanInicial(
                                nombreCapitan,
                                apellidosCapitan,
                                fechaNacimiento,
                                posicion
                            )
                        },
                        enabled = !uiState.isAuthenticating,
                        colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = if (uiState.isAuthenticating) "Activando capitanía…" else "Entrar como Capitán del equipo",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    // El equipo ya tiene capitán -> Acceso únicamente mediante código personal
                    Text(
                        text = "Introduce el código personal que te ha facilitado el capitán del equipo:",
                        fontSize = 14.sp,
                        color = EpopeyaBronzeText
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = codigoInput,
                        onValueChange = {
                            codigoInput = it.uppercase()
                            errorValidacionLocal = null
                        },
                        label = { Text("Código de jugador (ej: EPOP-7K4M)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onAccederConCodigo(codigoInput) },
                        enabled = !uiState.isAuthenticating,
                        colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGreenSuccess),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(
                            text = if (uiState.isAuthenticating) "Validando código…" else "Entrar al equipo",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (uiState.onboardingStatus == null) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = onReintentarEstado,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = "Reintentar conexión con el servidor",
                                fontSize = 12.sp,
                                color = EpopeyaGoldDark
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = { mostrarAjusteServidor = !mostrarAjusteServidor },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = if (mostrarAjusteServidor) "Ocultar dirección del servidor"
                        else "Configurar servidor (${uiState.serverBaseUrl})",
                        fontSize = 12.sp,
                        color = EpopeyaMutedText
                    )
                }

                if (mostrarAjusteServidor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = serverUrlDraft,
                            onValueChange = { serverUrlDraft = it },
                            label = { Text("URL Backend Java") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onActualizarServerUrl(serverUrlDraft) },
                            colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
                        ) {
                            Text("Guardar")
                        }
                    }
                }
            }
        }
    }
}
