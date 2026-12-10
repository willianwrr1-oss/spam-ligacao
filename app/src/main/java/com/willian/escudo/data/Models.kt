package com.willian.escudo.data

import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class RuleType(val titulo: String, val descricao: String) {
    DDD("Por DDD", "Todos os números dos DDDs informados"),
    PREFIX("Por início do número", "DDD + primeiros dígitos, como 11 99123"),
    EXACT("Número específico", "Um número exato"),
    HIDDEN("Número oculto", "Chamadas sem identificação"),
    UNKNOWN("Fora da agenda", "Quem não está nos seus contatos"),
    SIMILAR("Números parecidos", "Vários números do mesmo bloco ligando em pouco tempo"),
    REPEAT("Insistência", "O mesmo número ligando várias vezes seguidas"),
    SAME_AS_MINE("Parecido com o meu", "Começo igual ao do seu número (golpe do vizinho)"),
    TIME("Horário", "Quem não está na agenda, dentro de um período do dia"),
    LINE("Tipo de linha", "Telefones fixos ou celulares"),
    INTERNATIONAL("Internacional", "Números de fora do Brasil"),
    VERIFY_FAILED("Verificação falhou", "A operadora indicou que o número pode ser falso"),
    CALLED_BEFORE("Já liguei para o número", "Quem você ligou há pouco tempo (retorno de ligação)"),
    RANGE("Faixa de números", "De um número até outro, como 11 4000-0000 a 11 4000-9999"),
    SIM("Por chip", "Ligações recebidas em um chip específico (SIM 1 ou SIM 2)"),
    REGEX("Expressão regular", "Padrão avançado sobre os dígitos do número")
}

enum class Action(val titulo: String) {
    BLOCK("Bloquear"),
    SILENCE("Silenciar"),
    ALLOW("Liberar")
}

fun newId(): String = UUID.randomUUID().toString()

fun horaTexto(minutos: Int): String =
    String.format(Locale.US, "%02d:%02d", (minutos / 60) % 24, minutos % 60)

data class Rule(
    val id: String,
    val type: RuleType,
    val name: String,
    val value: String = "",
    val digits: Int = 8,
    val count: Int = 3,
    val minutes: Int = 30,
    val start: Int = 22 * 60,
    val end: Int = 7 * 60,
    val action: Action = Action.BLOCK,
    val enabled: Boolean = true,
    val hits: Int = 0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("name", name)
        put("value", value)
        put("digits", digits)
        put("count", count)
        put("minutes", minutes)
        put("start", start)
        put("end", end)
        put("action", action.name)
        put("enabled", enabled)
        put("hits", hits)
    }

    fun resumo(): String = when (type) {
        RuleType.DDD -> "DDD $value"
        RuleType.PREFIX -> "Começa com $value"
        RuleType.EXACT -> value
        RuleType.HIDDEN -> "Chamadas sem identificação"
        RuleType.UNKNOWN -> "Contatos fora da agenda" + (if (value.trim() == "1" || value.trim() == "2") " · só no Chip ${value.trim()}" else "")
        RuleType.SIMILAR -> "$count números com os mesmos $digits primeiros dígitos em $minutes min"
        RuleType.REPEAT -> "$count ligações do mesmo número em $minutes min"
        RuleType.SAME_AS_MINE -> "Mesmos $digits primeiros dígitos do seu número"
        RuleType.TIME -> "Fora da agenda, das ${horaTexto(start)} às ${horaTexto(end)}"
        RuleType.LINE -> if (value == "FIXO") "Telefones fixos" else "Celulares"
        RuleType.INTERNATIONAL -> "Números de fora do Brasil"
        RuleType.VERIFY_FAILED -> "Operadora indicou número falsificado"
        RuleType.CALLED_BEFORE -> "Quem você ligou nos últimos $count ${if (count == 1) "dia" else "dias"}"
        RuleType.RANGE -> {
            val q = value.split("|")
            if (q.size == 2) "De ${q[0]} até ${q[1]}" else value
        }
        RuleType.SIM -> "Ligações recebidas no Chip $value" + if (count == 1) " (inclui contatos)" else " (poupa contatos)"
        RuleType.REGEX -> value
    }

    companion object {
        fun fromJson(o: JSONObject): Rule? = try {
            Rule(
                id = o.getString("id"),
                type = RuleType.valueOf(o.getString("type")),
                name = o.optString("name", ""),
                value = o.optString("value", ""),
                digits = o.optInt("digits", 8),
                count = o.optInt("count", 3),
                minutes = o.optInt("minutes", 30),
                start = o.optInt("start", 22 * 60),
                end = o.optInt("end", 7 * 60),
                action = Action.valueOf(o.optString("action", "BLOCK")),
                enabled = o.optBoolean("enabled", true),
                hits = o.optInt("hits", 0)
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class LogEntry(
    val time: Long,
    val number: String,
    val national: String,
    val hidden: Boolean,
    val outcome: Action,
    val reason: String
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("time", time)
        put("number", number)
        put("national", national)
        put("hidden", hidden)
        put("outcome", outcome.name)
        put("reason", reason)
    }

    companion object {
        fun fromJson(o: JSONObject): LogEntry? = try {
            LogEntry(
                time = o.getLong("time"),
                number = o.optString("number", ""),
                national = o.optString("national", ""),
                hidden = o.optBoolean("hidden", false),
                outcome = Action.valueOf(o.optString("outcome", "ALLOW")),
                reason = o.optString("reason", "")
            )
        } catch (e: Exception) {
            null
        }
    }
}

data class AppSettings(
    val masterOn: Boolean = true,
    val allowContacts: Boolean = true,
    val notifyBlocked: Boolean = true,
    val hideBlockedFromLog: Boolean = false,
    val myNumber: String = "",
    /** 0 = sistema, 1 = claro, 2 = escuro, 3 = AMOLED */
    val themeMode: Int = 0,
    val accent: Int = 0,
    val dynamicColor: Boolean = false,
    /** Chave do chip escolhido para ligar; vazio = automático. */
    val simEscolhido: String = "",
    /** Números dos chips digitados pelo usuário (JSON: chave do chip -> número). */
    val numerosChips: String = "",
    /** Rótulos dos chips digitados pelo usuário, ex. "Vivo" (JSON: chave do chip -> rótulo). */
    val rotulosChips: String = "",
    /** Estilo do teclado do discador: 0 redondo, 1 linhas, 2 contorno, 3 pílulas, 4 moderno. */
    val estiloTeclado: Int = 1,
    /** Visual da tela de chamada: 0 roxo clássico, 1 Cyber. */
    val visualChamada: Int = 0,
    /** Nível de rigor da defesa: 0 equilibrado (só regras), 1 rigoroso (+ nota alta da IA), 2 fortaleza (só contatos e exceções). */
    val nivelRigor: Int = 0,
    /** Ordem dos blocos de Ajustes (ids separados por vírgula); vazio = ordem padrão. */
    val ordemAjustes: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("masterOn", masterOn)
        put("allowContacts", allowContacts)
        put("notifyBlocked", notifyBlocked)
        put("hideBlockedFromLog", hideBlockedFromLog)
        put("myNumber", myNumber)
        put("themeMode", themeMode)
        put("accent", accent)
        put("dynamicColor", dynamicColor)
        put("simEscolhido", simEscolhido)
        put("numerosChips", numerosChips)
        put("rotulosChips", rotulosChips)
        put("estiloTeclado", estiloTeclado)
        put("visualChamada", visualChamada)
        put("nivelRigor", nivelRigor)
        put("ordemAjustes", ordemAjustes)
    }

    companion object {
        fun fromJson(o: JSONObject): AppSettings = AppSettings(
            masterOn = o.optBoolean("masterOn", true),
            allowContacts = o.optBoolean("allowContacts", true),
            notifyBlocked = o.optBoolean("notifyBlocked", true),
            hideBlockedFromLog = o.optBoolean("hideBlockedFromLog", false),
            myNumber = o.optString("myNumber", ""),
            themeMode = o.optInt("themeMode", 0),
            accent = o.optInt("accent", 0),
            dynamicColor = o.optBoolean("dynamicColor", false),
            simEscolhido = o.optString("simEscolhido", ""),
            numerosChips = o.optString("numerosChips", ""),
            rotulosChips = o.optString("rotulosChips", ""),
            estiloTeclado = o.optInt("estiloTeclado", 1),
            visualChamada = o.optInt("visualChamada", 0),
            nivelRigor = o.optInt("nivelRigor", 0),
            ordemAjustes = o.optString("ordemAjustes", "")
        )
    }
}
