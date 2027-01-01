package com.epopeya.padel.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.epopeya.padel.model.EstadoJornada
import com.epopeya.padel.model.EstadoPartido
import com.epopeya.padel.sync.OfflineAlertNotice
import epopeyamobile.composeapp.generated.resources.Res
import epopeyamobile.composeapp.generated.resources.logo
import org.jetbrains.compose.resources.painterResource

// Paleta inspirada en el estilo clásico de Epopeya (obsidiana, dorado y pergamino)
val EpopeyaObsidian = Color(0xFF1A1612)
val EpopeyaObsidianSurface = Color(0xFF26201A)
val EpopeyaGold = Color(0xFFC5A059)
val EpopeyaGoldBright = Color(0xFFE5BE75)
val EpopeyaGoldDark = Color(0xFF8C6D2D)
val EpopeyaParchment = Color(0xFFFDFAF3)
val EpopeyaParchmentMuted = Color(0xFFF3ECE0)
val EpopeyaBronzeText = Color(0xFF2B2118)
val EpopeyaMutedText = Color(0xFF6E6256)
val EpopeyaGreenSuccess = Color(0xFF1B7A46)
val EpopeyaAmberWarning = Color(0xFFD9822B)
val EpopeyaRedDanger = Color(0xFFC93B3B)

private val EpopeyaColorScheme = lightColorScheme(
    primary = EpopeyaGoldDark,
    onPrimary = Color.White,
    primaryContainer = EpopeyaGold,
    onPrimaryContainer = EpopeyaObsidian,
    secondary = EpopeyaGreenSuccess,
    onSecondary = Color.White,
    background = EpopeyaObsidian,
    onBackground = EpopeyaParchment,
    surface = EpopeyaParchment,
    onSurface = EpopeyaBronzeText,
    surfaceVariant = EpopeyaParchmentMuted,
    onSurfaceVariant = EpopeyaMutedText,
    error = EpopeyaRedDanger,
    onError = Color.White
)

@Composable
fun EpopeyaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EpopeyaColorScheme,
        content = content
    )
}

@Composable
fun EpopeyaTopBar(
    titulo: String,
    subtitulo: String? = null,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onBack: (() -> Unit)? = null,
    onSyncClick: () -> Unit,
    onProfileClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF261E16), EpopeyaObsidian)
                )
            )
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (onBack != null) {
                    OutlinedButton(
                        onClick = onBack,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, EpopeyaGold),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EpopeyaGold)
                    ) {
                        Text("← Volver", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(12.dp))
                } else {
                    Image(
                        painter = painterResource(Res.drawable.logo),
                        contentDescription = "Logo Epopeya",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Spacer(Modifier.width(12.dp))
                }

                Column {
                    Text(
                        text = titulo,
                        color = EpopeyaGoldBright,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitulo.isNullOrBlank()) {
                        Text(
                            text = subtitulo,
                            color = EpopeyaParchment.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SyncStatusPill(
                    isOnline = isOnline,
                    isSyncing = isSyncing,
                    pendingCount = pendingCount,
                    onClick = onSyncClick
                )

                if (onProfileClick != null) {
                    OutlinedButton(
                        onClick = onProfileClick,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, EpopeyaGold),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EpopeyaGoldBright)
                    ) {
                        Text("Perfil", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.5.dp, color = EpopeyaGold)
    }
}

@Composable
fun SyncStatusPill(
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onClick: () -> Unit
) {
    val (bgColor, dotColor, label) = when {
        isSyncing -> Triple(Color(0xFF3A3020), EpopeyaGoldBright, "Sincronizando…")
        pendingCount > 0 && !isOnline -> Triple(Color(0xFF4A221E), Color(0xFFFF7B7B), "Offline · $pendingCount pend.")
        pendingCount > 0 -> Triple(Color(0xFF463214), EpopeyaGoldBright, "Subir ($pendingCount)")
        !isOnline -> Triple(Color(0xFF3B2320), Color(0xFFFF8A80), "Sin red")
        else -> Triple(Color(0xFF193827), Color(0xFF5EEad4), "En línea")
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.6f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun GoldParchmentCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else modifier

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EpopeyaParchment),
        border = BorderStroke(1.5.dp, EpopeyaGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun JornadaEstadoChip(estado: EstadoJornada) {
    val (bg, fg) = when (estado) {
        EstadoJornada.FINALIZADA -> EpopeyaGreenSuccess to Color.White
        EstadoJornada.EN_JUEGO -> EpopeyaGold to EpopeyaObsidian
        EstadoJornada.APLAZADA -> EpopeyaRedDanger to Color.White
        EstadoJornada.PENDIENTE -> Color(0xFF7B818A) to Color.White
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = estado.etiqueta.uppercase(),
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PartidoEstadoChip(estado: EstadoPartido) {
    val (bg, fg) = when (estado) {
        EstadoPartido.FINALIZADO -> EpopeyaGreenSuccess to Color.White
        EstadoPartido.EN_JUEGO -> EpopeyaGold to EpopeyaObsidian
        EstadoPartido.APLAZADO -> EpopeyaRedDanger to Color.White
        EstadoPartido.NO_PRESENTADO -> Color(0xFF4B5563) to Color.White
        EstadoPartido.PENDIENTE -> Color(0xFF7B818A) to Color.White
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = estado.etiqueta.uppercase(),
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OfflineWarningModal(
    notice: OfflineAlertNotice,
    pendingCount: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EpopeyaParchment,
        titleContentColor = EpopeyaBronzeText,
        textContentColor = EpopeyaBronzeText,
        title = {
            Text(
                text = "⚠ ${notice.titulo}",
                fontWeight = FontWeight.Bold,
                color = EpopeyaAmberWarning
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = notice.mensaje,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                if (pendingCount > 0) {
                    Surface(
                        color = EpopeyaParchmentMuted,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EpopeyaGold)
                    ) {
                        Text(
                            text = "Cambios en cola pendientes de sincronizar: $pendingCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = EpopeyaGoldDark)
            ) {
                Text("Entendido")
            }
        }
    )
}
