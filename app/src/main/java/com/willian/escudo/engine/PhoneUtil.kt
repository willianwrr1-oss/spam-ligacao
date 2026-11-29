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
