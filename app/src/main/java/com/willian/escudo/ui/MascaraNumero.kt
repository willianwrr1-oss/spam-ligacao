package com.willian.escudo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Layout (DD) 9XXXX-XXXX ou (DD) XXXX-XXXX sobre uma sequência de 10 ou 11 caracteres. */
private fun moldar(d: String): String = when (d.length) {
    11 -> "(${d.take(2)}) ${d.substring(2, 7)}-${d.substring(7)}"
    10 -> "(${d.take(2)}) ${d.substring(2, 6)}-${d.substring(6)}"
    else -> d
}

/** Só a parte fixa, ex.: "(19) 99860". */
private fun parteFixa(nac: String, fixos: Int): String {
    val f = nac.take(fixos)
    return when {
        fixos <= 2 -> if (f.length == 2) "($f)" else f
        else -> "(${f.take(2)}) ${f.drop(2)}"
    }
}

/**
 * Seletor de "máscara": mostra o número com os dígitos fixos em destaque e o resto como X,
 * um controle deslizante para escolher quantos dígitos ficam fixos e um exemplo claro do que pega.
 *
 * modo 0 = números que começam igual; modo 1 = números parecidos (vários, em pouco tempo);
 * modo 2 = parecido com o meu número.
 */
@Composable
fun MascaraNumero(
    nacional: String,
    fixos: Int,
    minimo: Int,
    modo: Int,
    qtd: Int = 3,
    minutos: Int = 60,
    aoMudar: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val tam = nacional.length
    if (tam < 10) return
    val maximo = tam - 1
    val min = minimo.coerceIn(1, maximo - 1)
    val f = fixos.coerceIn(min, maximo)

    val mascarado = buildAnnotatedString {
        val molde = moldar(nacional.mapIndexed { i, c -> if (i < f) c else 'X' }.joinToString(""))
        var idx = 0
        for (ch in molde) {
            val ehDigito = ch.isDigit() || ch == 'X'
            if (ehDigito) {
                if (idx < f) {
                    append(ch.toString())
                } else {
                    withStyle(SpanStyle(color = cs.primary, fontWeight = FontWeight.Bold)) { append("X") }
                }
                idx++
            } else {
                append(ch.toString())
            }
        }
    }

    val completar1 = "1234567890"
    val completar2 = "8765432109"
    fun montar(fixo: String, resto: String) = moldar(fixo + resto.take(tam - fixo.length))
    val fixo = nacional.take(f)
    val ex1 = montar(fixo, completar1)
    val ex2 = montar(fixo, completar2)
    val trocado = fixo.dropLast(1) + (((fixo.last() - '0') + 3) % 10).toString()
    val fora = montar(trocado, completar1)
    val pref = parteFixa(nacional, f)

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Escolha o grupo de dígitos", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
        Text(mascarado, fontSize = 22.sp, color = cs.onSurface, modifier = Modifier)
        Slider(
            value = f.toFloat(),
            onValueChange = { aoMudar(it.roundToInt()) },
            valueRange = min.toFloat()..maximo.toFloat(),
            steps = (maximo - min - 1).coerceAtLeast(0)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("menos dígitos", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text("$f fixos de $tam", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Text("mais dígitos", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
        val texto = when (modo) {
            1 -> "Quando $qtd números diferentes que começam com $pref… ligarem em até $minutos min, a regra age. " +
                "Ex.: $ex1, $ex2 e outro do mesmo grupo. Números de outros grupos, como $fora, não contam."
            2 -> "Pega quem liga com os mesmos $f primeiros dígitos do seu número ($pref…), por exemplo $ex1. " +
                "Seu próprio número e números como $fora não são afetados."
            else -> "Pega qualquer número que comece com $pref…, por exemplo $ex1 ou $ex2. " +
                "Não pega $fora."
        }
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
