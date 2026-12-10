package com.willian.escudo.ui

import com.willian.escudo.data.Action
import com.willian.escudo.data.RuleType
import com.willian.escudo.data.horaTexto
import com.willian.escudo.engine.PhoneUtil

/** Dados do editor usados para montar o exemplo. */
data class DadosRegra(
    val tipo: RuleType,
    val valor: String,
    val digitos: Int,
    val qtd: Int,
    val minutos: Int,
    val inicio: Int,
    val fim: Int,
    val acao: Action
)

private const val BASE = "19998600853"

/** "19998600853" -> "(19) 99860-0853". */
private fun fone(d: String): String = when (d.length) {
    11 -> "(${d.substring(0, 2)}) ${d.substring(2, 7)}-${d.substring(7)}"
    10 -> "(${d.substring(0, 2)}) ${d.substring(2, 6)}-${d.substring(6)}"
    else -> d
}

private fun efeito(a: Action): String = when (a) {
    Action.BLOCK -> "é bloqueada"
    Action.SILENCE -> "toca sem som (silenciada)"
    Action.ALLOW -> "é liberada"
}


/** Troca o dígito da posição [i] por outro, para gerar um número que NÃO bate. */
private fun trocar(d: String, i: Int): String {
    if (d.isEmpty()) return d
    val k = i.coerceIn(0, d.length - 1)
    val novo = ((d[k] - '0') + 3) % 10
    return d.substring(0, k) + novo + d.substring(k + 1)
}

/** Completa um início de número até 11 dígitos usando [seed]. */
private fun completar(inicio: String, seed: String): String =
    if (inicio.length >= 11) inicio.take(11) else inicio + seed.take(11 - inicio.length)

private fun relogio(base: Int, somar: Int): String = horaTexto(((base + somar) % 1440 + 1440) % 1440)

private fun usa(txt: String) = "Preencha o campo acima para ver o exemplo."

fun exemploRegra(d: DadosRegra): String {
    val ef = efeito(d.acao)
    val dig = d.valor.filter { it.isDigit() }
    return when (d.tipo) {
        RuleType.DDD -> {
            val ddds = d.valor.split(Regex("[,; ]+")).map { it.filter { c -> c.isDigit() } }
                .filter { it.length == 2 }.distinct()
            if (ddds.isEmpty()) return usa("")
            val fora = listOf("11", "21", "31", "41", "51", "61", "71", "85").first { it !in ddds }
            val a = ddds[0]
            val b = ddds.getOrNull(1)
            buildString {
                append("✓ ${fone(a + "998600853")} $ef (DDD $a).\n")
                if (b != null) append("✓ ${fone(b + "987654321")} $ef (DDD $b).\n")
                append("✗ ${fone(fora + "988887777")} não é afetada (DDD $fora não está na lista).")
            }
        }
        RuleType.PREFIX -> {
            if (dig.length < 2) return usa("")
            val p = dig.take(11)
            val n1 = completar(p, "998600853")
            val n2 = completar(p, "912345678")
            val fora = completar(trocar(p, p.length - 1), "998600853")
            buildString {
                append("O número precisa começar com $p.\n")
                append("✓ ${fone(n1)} $ef.\n")
                if (n2 != n1) append("✓ ${fone(n2)} $ef.\n")
                append("✗ ${fone(fora)} não é afetada (começa com ${fora.take(p.length)}).")
            }
        }
        RuleType.EXACT -> {
            val n = PhoneUtil.parse(d.valor).national
            if (n.length < 8) return usa("")
            "✓ ${fone(n)} $ef, sempre que ligar.\n" +
                "✗ ${fone(trocar(n, n.length - 1))} não é afetada (só esse número exato)."
        }
        RuleType.SIMILAR -> {
            val n = d.digitos.coerceIn(1, 10)
            val c = d.qtd.coerceAtLeast(2)
            val m = d.minutos.coerceAtLeast(1)
            val comum = BASE.take(n)
            val cauda = BASE.drop(n)
            var mod = 1L
            repeat(cauda.length) { mod *= 10 }
            val passo = (m / c).coerceAtLeast(1)
            val linhas = (0 until c).map { i ->
                val v = ((cauda.toLong() + i) % mod).toString().padStart(cauda.length, '0')
                Triple(relogio(14 * 60, i * passo), fone(comum + v), i == c - 1)
            }
            val mostrar = if (linhas.size <= 4) linhas else linhas.take(2) + linhas.last()
            buildString {
                append("Os $n primeiros dígitos ($comum) são iguais. Em até $m min:\n")
                mostrar.forEachIndexed { idx, (hora, num, ultima) ->
                    if (linhas.size > 4 && idx == 2) append("   …\n")
                    append(if (ultima) "⚠ $hora  $num  ← $ef\n" else "• $hora  $num  (toca normal)\n")
                }
                append("A ligação nº $c de números parecidos $ef. As anteriores passam, pois ainda não formam o padrão.\n")
                append("✗ Se os números forem de blocos diferentes, ou passarem de $m min, nada acontece.")
            }
        }
        RuleType.REPEAT -> {
            val c = d.qtd.coerceAtLeast(2)
            val m = d.minutos.coerceAtLeast(1)
            val passo = (m / c).coerceAtLeast(1)
            val num = fone(BASE)
            val mostrar = (0 until c).toList().let { if (it.size <= 4) it else listOf(0, 1, it.last()) }
            buildString {
                append("$num liga várias vezes seguidas:\n")
                mostrar.forEachIndexed { idx, i ->
                    if (c > 4 && idx == 2) append("   …\n")
                    val ultima = i == c - 1
                    append(
                        if (ultima) "⚠ ${relogio(14 * 60, i * passo)}  ${i + 1}ª ligação  ← $ef\n"
                        else "• ${relogio(14 * 60, i * passo)}  ${i + 1}ª ligação  (toca normal)\n"
                    )
                }
                append("✗ Se ligar só $c vezes ao longo de mais de $m min, a contagem recomeça.")
            }
        }
        RuleType.SAME_AS_MINE -> {
            val meu = PhoneUtil.parse(d.valor).national
            if (meu.length < 8) return usa("")
            val n = d.digitos.coerceIn(1, meu.length - 1)
            val parecido = meu.take(n) + trocar(meu, meu.length - 1).drop(n)
            val diferente = trocar(meu, n - 1)
            "Seu número: ${fone(meu)}\n" +
                "✓ ${fone(parecido)} $ef (mesmos $n primeiros dígitos: ${meu.take(n)}).\n" +
                "✗ ${fone(diferente)} não é afetada (começo diferente).\n" +
                "✗ Ligação do seu próprio número exato não conta."
        }
        RuleType.TIME -> {
            val dur0 = ((d.fim - d.inicio) % 1440 + 1440) % 1440
            val dur = if (dur0 == 0) 1440 else dur0
            val dentro = relogio(d.inicio, dur / 2)
            val fim = relogio(d.fim, 0)
            val ini = relogio(d.inicio, 0)
            buildString {
                append("Período: $ini até $fim, só para quem não está na agenda.\n")
                append("✓ $dentro, ${fone(BASE)} (fora da agenda) $ef.\n")
                if (dur < 1380) {
                    append("✗ ${relogio(d.fim, (1440 - dur) / 2)}, mesmo número, não é afetada (fora do período).\n")
                }
                append("✗ Contato salvo na agenda nunca é afetado, nem dentro do período.")
            }
        }
        RuleType.LINE -> {
            val fixo = "1933334444"
            if (d.valor == "FIXO") {
                "✓ ${fone(fixo)} (fixo) $ef.\n✗ ${fone(BASE)} (celular) não é afetada."
            } else {
                "✓ ${fone(BASE)} (celular) $ef.\n✗ ${fone(fixo)} (fixo) não é afetada."
            }
        }
        RuleType.INTERNATIONAL ->
            "✓ +1 305 555 0142 (EUA) $ef.\n✓ +351 912 345 678 (Portugal) $ef.\n" +
                "✗ ${fone(BASE)} (Brasil) não é afetada."
        RuleType.HIDDEN ->
            "✓ Ligação que aparece como “Número privado” ou sem número $ef.\n" +
                "✗ ${fone(BASE)} (número visível) não é afetada."
        RuleType.UNKNOWN -> {
            val chipU = d.valor.trim()
            val so = if (chipU == "1" || chipU == "2") " no Chip $chipU" else ""
            "✓ ${fone(BASE)}, que não está salvo na agenda, quando liga$so, $ef.\n" +
                "✗ Um contato salvo (ex.: “Maria”) não é afetado." +
                (if (so.isNotEmpty()) "\n✗ Fora da agenda no outro chip também não é afetado." else "")
        }
        RuleType.VERIFY_FAILED ->
            "✓ Aparece ${fone("1140041234")}, mas a operadora avisa que a identificação pode ser falsa: $ef.\n" +
                "✗ Ligações com verificação normal não são afetadas.\n" +
                "Depende de a operadora enviar esse aviso (nem todas enviam)."
        RuleType.CALLED_BEFORE -> {
            val dias = d.qtd.coerceIn(1, 90)
            "✓ Você ligou para ${fone(BASE)} há ${(dias / 2).coerceAtLeast(1)} dia(s) e ele retorna: $ef.\n" +
                "✗ Um número que você nunca chamou não é afetado.\n" +
                "✗ Passados $dias dias da sua ligação, a regra deixa de valer para ele."
        }
        RuleType.RANGE -> {
            val q = d.valor.split("|")
            val a = PhoneUtil.parse(q.getOrElse(0) { "" }).national
            val b = PhoneUtil.parse(q.getOrElse(1) { "" }).national
            val na = a.toLongOrNull()
            val nb = b.toLongOrNull()
            if (a.length < 10 || b.length < 10 || na == null || nb == null || na > nb) return usa("")
            val meio = ((na + nb) / 2).toString()
            val fora = (nb + 1).toString()
            "✓ ${fone(meio)}, dentro da faixa, $ef.\n✗ ${fone(fora)}, logo depois do fim da faixa, não é afetada."
        }
        RuleType.SIM -> {
            val n = d.valor.trim()
            val outro = if (n == "1") "2" else "1"
            "✓ Ligação recebida no Chip $n (de qualquer número desconhecido) $ef.\n" +
                "✗ Ligação recebida no Chip $outro não é afetada.\n" +
                (if (d.qtd == 1) "✓ Contatos da agenda também são afetados neste chip."
                else "✗ Contatos da agenda continuam passando.")
        }
        RuleType.REGEX -> {
            val er = try { Regex(d.valor) } catch (e: Exception) { null }
            if (d.valor.isBlank() || er == null) return usa("")
            val amostras = listOf("11987654321", "19998600853", "2133334444", "11912345678")
            val linhas = amostras.joinToString("\n") { s ->
                (if (er.containsMatchIn(s)) "✓ " else "✗ ") + fone(s) +
                    (if (er.containsMatchIn(s)) " $ef." else " não é afetada.")
            }
            "A expressão é testada nos dígitos do número (DDD + número):\n$linhas"
        }
    }
}
