package com.willian.escudo.engine

object PhoneUtil {
    private val especiais = listOf("0800", "0300", "0303", "0500", "0900")

    data class Parsed(
        val rawDigits: String,
        val national: String,
        val ddd: String,
        val local: String,
        val international: Boolean
    ) {
        /** "MOVEL", "FIXO" ou null quando não dá para saber. */
        val lineType: String?
            get() = when {
                local.length == 9 && local.startsWith("9") -> "MOVEL"
                local.length == 8 && local[0] in '2'..'5' -> "FIXO"
                else -> null
            }
    }

    fun parse(raw: String?): Parsed {
        val r = (raw ?: "").trim()
        val original = r.filter { it.isDigit() }
        var d = original
        var intl = false
        val especial = !r.startsWith("+") && especiais.any { d.startsWith(it) }

        if (r.startsWith("+")) {
            if (d.startsWith("55") && d.length >= 12) d = d.substring(2) else intl = true
        } else if (!especial) {
            if (d.startsWith("55") && d.length in 12..13) {
                d = d.substring(2)
            } else if (d.startsWith("0") && d.length in 13..14) {
                d = d.substring(3) // 0 + operadora (2 dígitos)
            } else if (d.startsWith("0") && d.length in 11..12) {
                d = d.substring(1)
            }
        }

        val temDdd = !intl && !especial && d.length in 10..11
        val ddd = if (temDdd) d.substring(0, 2) else ""
        val local = if (temDdd) d.substring(2) else d
        return Parsed(original, d, ddd, local, intl)
    }

    private val ufs = mapOf(
        "11" to "SP", "12" to "SP", "13" to "SP", "14" to "SP", "15" to "SP", "16" to "SP", "17" to "SP",
        "18" to "SP", "19" to "SP", "21" to "RJ", "22" to "RJ", "24" to "RJ", "27" to "ES", "28" to "ES",
        "31" to "MG", "32" to "MG", "33" to "MG", "34" to "MG", "35" to "MG", "37" to "MG", "38" to "MG",
        "41" to "PR", "42" to "PR", "43" to "PR", "44" to "PR", "45" to "PR", "46" to "PR",
        "47" to "SC", "48" to "SC", "49" to "SC", "51" to "RS", "53" to "RS", "54" to "RS", "55" to "RS",
        "61" to "DF", "62" to "GO", "63" to "TO", "64" to "GO", "65" to "MT", "66" to "MT", "67" to "MS",
        "68" to "AC", "69" to "RO", "71" to "BA", "73" to "BA", "74" to "BA", "75" to "BA", "77" to "BA",
        "79" to "SE", "81" to "PE", "82" to "AL", "83" to "PB", "84" to "RN", "85" to "CE", "86" to "PI",
        "87" to "PE", "88" to "CE", "89" to "PI", "91" to "PA", "92" to "AM", "93" to "PA", "94" to "PA",
        "95" to "RR", "96" to "AP", "97" to "AM", "98" to "MA", "99" to "MA"
    )

    /** Estado (UF) do DDD, ou null se não for um DDD brasileiro conhecido. */
    fun ufDoDdd(ddd: String): String? = ufs[ddd]

    fun pretty(raw: String?, hidden: Boolean): String {
        if (hidden || raw.isNullOrBlank()) return "Número oculto"
        val p = parse(raw)
        if (p.ddd.isEmpty()) return raw
        val l = p.local
        val corpo = when (l.length) {
            9 -> l.take(5) + "-" + l.drop(5)
            8 -> l.take(4) + "-" + l.drop(4)
            else -> l
        }
        return "(${p.ddd}) $corpo"
    }
}
