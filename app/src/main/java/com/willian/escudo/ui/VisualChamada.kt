package com.willian.escudo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.roundToInt

private val RoxoTopo = Color(0xFF7D63C6)
private val RoxoFundo = Color(0xFF2A1250)
private val VerdeAtender = Color(0xFF3FA34D)
private val VermelhoRecusar = Color(0xFFD93838)

@Composable
fun chamadaCyber(): Boolean {
    val cfg by com.willian.escudo.data.Store.settings.collectAsState()
    return cfg.visualChamada == 1
}

private val CianoChamada = Color(0xFF00E5FF)

/** Fundo roxo em degradê e cores claras, no estilo das telas de chamada do modelo. */
@Composable
fun FundoChamada(conteudo: @Composable () -> Unit) {
    val cyber = chamadaCyber()
    val esquema = darkColorScheme(
        primary = if (cyber) CianoChamada else Color.White,
        onPrimary = if (cyber) Color(0xFF0B0E14) else RoxoFundo,
        primaryContainer = Color.White.copy(alpha = 0.2f),
        onPrimaryContainer = Color.White,
        secondary = Color.White,
        tertiary = Color(0xFFE6DCFF),
        background = Color.Transparent,
        onBackground = Color.White,
        surface = if (cyber) Color(0xFF131822) else RoxoFundo,
        onSurface = Color.White,
        onSurfaceVariant = Color.White.copy(alpha = 0.78f),
        surfaceContainer = Color.White.copy(alpha = 0.13f),
        surfaceContainerHigh = Color.White.copy(alpha = 0.2f),
        error = Color(0xFFFF8A8A),
        errorContainer = Color(0xFF8E1F33),
        onErrorContainer = Color.White
    )
    val cfg by com.willian.escudo.data.Store.settings.collectAsState()
    val noturno = when (cfg.themeMode) {
        1 -> false
        2, 3, 4 -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = esquema, typography = MaterialTheme.typography) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    if (cyber) Brush.verticalGradient(listOf(Color(0xFF0B3340), Color(0xFF0B1A24), Color(0xFF0B0E14)))
                    else if (noturno) Brush.verticalGradient(listOf(Color.Black, Color.Black))
                    else Brush.verticalGradient(listOf(RoxoTopo, Color(0xFF4B2A8A), RoxoFundo))
                )
        ) {
            conteudo()
        }
    }
}

/** Foto (ou silhueta) com ondas animadas ao redor enquanto a chamada toca. */
@Composable
fun AvatarChamada(foto: ImageBitmap?, ondas: Boolean, tamanho: Int = 150) {
    val t = rememberInfiniteTransition(label = "ondas")
    val fase by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "fase"
    )
    val area = (tamanho * 1.9f).dp
    val corOnda = if (chamadaCyber()) CianoChamada else Color.White
    Box(Modifier.size(area), contentAlignment = Alignment.Center) {
        if (ondas) {
            Canvas(Modifier.size(area)) {
                val base = tamanho.dp.toPx() / 2f
                val maxR = size.minDimension / 2f
                for (k in 0..2) {
                    val f = (fase + k / 3f) % 1f
                    val raio = base + (maxR - base) * f
                    drawCircle(
                        corOnda.copy(alpha = 0.45f * (1f - f)),
                        radius = raio,
                        style = Stroke(width = 3.dp.toPx())
                    )
                }
            }
        }
        Box(
            Modifier
                .size(tamanho.dp)
                .clip(CircleShape)
                .background(Color.White)
                .then(if (chamadaCyber()) Modifier.border(4.dp, CianoChamada, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            if (foto != null) {
                Image(foto, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Filled.Person, contentDescription = null, tint = RoxoFundo.copy(alpha = 0.85f), modifier = Modifier.size((tamanho * 0.62f).dp))
            }
        }
    }
}

/** Barra de deslizar: para a esquerda recusa, para a direita atende. */
@Composable
fun BotaoDeslizar(aoRecusar: () -> Unit, aoAtender: () -> Unit, modifier: Modifier = Modifier) {
    val alca = 60.dp
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(36.dp))
            .background(Brush.horizontalGradient(listOf(VermelhoRecusar, if (chamadaCyber()) Color(0xFF131822) else Color(0xFF3A1B4F), VerdeAtender)))
    ) {
        val larguraPx = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.toPx() }
        val alcaPx = with(androidx.compose.ui.platform.LocalDensity.current) { alca.toPx() }
        val limite = (larguraPx - alcaPx) / 2f - 12f
        var desloc by remember { mutableStateOf(0f) }
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("‹‹  Recusar", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("Atender  ››", color = Color.White, fontSize = 13.sp)
        }
        Box(
            Modifier
                .align(Alignment.Center)
                .offset { IntOffset(desloc.roundToInt(), 0) }
                .size(alca)
                .clip(CircleShape)
                .background(Color.White)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { d -> desloc = (desloc + d).coerceIn(-limite, limite) },
                    onDragStopped = {
                        when {
                            desloc > limite * 0.7f -> aoAtender()
                            desloc < -limite * 0.7f -> aoRecusar()
                        }
                        desloc = 0f
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Call, contentDescription = "Deslize para atender ou recusar", tint = RoxoFundo, modifier = Modifier.size(28.dp))
        }
    }
}

/** Botão redondo com contorno, como a grade de controles do modelo. */
@Composable
fun BotaoGrade(icone: ImageVector, rotulo: String, ativo: Boolean = false, aoClicar: () -> Unit) {
    val cyber = chamadaCyber()
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 6.dp)) {
        Surface(
            onClick = aoClicar,
            shape = if (cyber) RoundedCornerShape(22.dp) else CircleShape,
            color = if (ativo) (if (cyber) CianoChamada.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.3f))
                else if (cyber) Color.White.copy(alpha = 0.07f) else Color.Transparent,
            border = BorderStroke(1.5.dp, if (cyber) (if (ativo) CianoChamada else Color.White.copy(alpha = 0.22f)) else Color.White.copy(alpha = 0.55f)),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icone, contentDescription = rotulo, tint = Color.White, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(rotulo, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}

@Composable
fun BotaoEncerrar(rotulo: String, icone: ImageVector, aoClicar: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(66.dp).clip(CircleShape).background(VermelhoRecusar).clickable(onClick = aoClicar),
            contentAlignment = Alignment.Center
        ) {
            Icon(icone, contentDescription = rotulo, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(rotulo, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}
