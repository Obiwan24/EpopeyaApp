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
    onCrearEquipo: (
        nombreEquipo: String,
        urlLiga: String?,
        nombreCapitan: String,
        apellidosCapitan: String,
        fechaNacimiento: String,
        posicion: Posicion
    ) -> Unit,
    onActualizarServerUrl: (String) -> Unit,
    onLimpiarError: () -> Unit
) {
    var modoCrearEquipo by remember { mutableStateOf(false) }
    var codigoInput by remember { mutableStateOf("") }

    var nombreEquipo by remember { mutableStateOf("EPOPEYA") }
    var urlLiga by remember { mutableStateOf("") }
    var nombreCapitan by remember { mutableStateOf("") }
    var apellidosCapitan by remember { mutableStateOf("") }
    var fechaNacimiento by remember { mutableStateOf("1994-05-15") }
    var posicion by remember { mutableStateOf(Posicion.AMBOS) }

    var mostrarAjusteServidor by remember { mutableStateOf(false) }
    var serverUrlDraft by remember(uiState.serverBaseUrl) { mutableStateOf(uiState.serverBaseUrl) }
    var errorValidacionLocal by remember { mutableStateOf<String?>(null) }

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
                        contentDescription = "Epopeya Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "EPOPEYA PÁDEL",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = EpopeyaBronzeText
                    )
                    Text(
                        text = "Acceso directo sin contraseñas · Modo Offline-First",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Selector entre "Tengo un código" y "Crear equipo"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabColorsActive = ButtonDefaults.buttonColors(
                        containerColor = EpopeyaGoldDark,
                        contentColor = Color.White
                    )
                    val tabColorsInactive = ButtonDefaults.outlinedButtonColors(
                        contentColor = EpopeyaBronzeText
                    )

                    if (!modoCrearEquipo) {
                        Button(
                            onClick = {},
                            modifier = Modifier.weight(1f),
                            colors = tabColorsActive
                        ) { Text("Tengo un código") }
                        OutlinedButton(
                            onClick = {
                                modoCrearEquipo = true
                                errorValidacionLocal = null
                                onLimpiarError()
                            },
                            modifier = Modifier.weight(1f),
                            colors = tabColorsInactive,
                            border = BorderStroke(1.dp, EpopeyaGold)
                        ) { Text("Crear equipo") }
                    } else {
                        OutlinedButton(
                            onClick = {
                                modoCrearEquipo = false
                                errorValidacionLocal = null
                                onLimpiarError()
                            },
                            modifier = Modifier.weight(1f),
                            colors = tabColorsInactive,
                            border = BorderStroke(1.dp, EpopeyaGold)
                        ) { Text("Tengo un código") }
                        Button(
                            onClick = {},
                            modifier = Modifier.weight(1f),
                            colors = tabColorsActive
                        ) { Text("Crear equipo") }
                    }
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

                if (!modoCrearEquipo) {
                    Text(
                        text = "Introduce el código personal que te ha facilitado tu capitán:",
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
                            text = if (uiState.isAuthenticating) "Validando código…" else "Entrar a mi equipo",
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "Da de alta tu equipo y genera automáticamente tu código maestro de Capitán:",
                        fontSize = 13.sp,
                        color = EpopeyaMutedText
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = nombreEquipo,
                        onValueChange = { nombreEquipo = it },
                        label = { Text("Nombre del equipo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = urlLiga,
                        onValueChange = { urlLiga = it },
                        label = { Text("URL clasificación Liga Oficial (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = EpopeyaGold.copy(alpha = 0.5f))
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Tus datos como Capitán/Jugador",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = EpopeyaBronzeText
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = nombreCapitan,
                        onValueChange = { nombreCapitan = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apellidosCapitan,
                        onValueChange = { apellidosCapitan = it },
                        label = { Text("Apellidos") },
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
                    Text("Posición en pista:", fontSize = 13.sp, color = EpopeyaMutedText)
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
                            if (nombreEquipo.isBlank() || nombreCapitan.isBlank() || apellidosCapitan.isBlank()) {
                                errorValidacionLocal = "Rellena el nombre del equipo y tu nombre y apellidos."
                                return@Button
                            }
                            if (calcularEdadDesdeIso(fechaNacimiento) == null) {
                                errorValidacionLocal = "Introduce la fecha de nacimiento en formato AAAA-MM-DD (ej: 1994-05-15)."
                                return@Button
                            }
                            errorValidacionLocal = null
                            onCrearEquipo(
                                nombreEquipo,
                                urlLiga,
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
                            text = if (uiState.isAuthenticating) "Creando equipo…" else "Crear equipo y obtener código",
                            fontWeight = FontWeight.Bold
                        )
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
