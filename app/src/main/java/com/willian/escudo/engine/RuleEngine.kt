package com.willian.escudo.engine

import com.willian.escudo.data.Action
import com.willian.escudo.data.AppSettings
import com.willian.escudo.data.LogEntry
import com.willian.escudo.data.Rule
import com.willian.escudo.data.RuleType
import java.util.Calendar

data class CallInfo(
    val raw: String?,
    val hidden: Boolean,
    val verificationFailed: Boolean,
    val inContacts: Boolean,
    val time: Long,
    /** false quando o app não pode ler a agenda: o modo Fortaleza não vale (senão bloquearia até contatos). */
    val agendaLegivel: Boolean = true,
    /** Momento da última ligação que EU fiz para este número (0 = nunca / sem dado). */
    val ultimaSaida: Long = 0L,
    /** Chip que recebeu a chamada (1, 2…); 0 = desconhecido. */
    val chip: Int = 0
)

data class Decision(val action: Action, val rule: Rule?, val reason: String)

object RuleEngine {

    /**
     * Ordem: filtro desligado → contatos → regras "Liberar" → "Bloquear" → "Silenciar".
     * Uma regra de liberar sempre vence uma de bloquear.
     */
    fun decide(
        info: CallInfo,
        rules: List<Rule>,
        history: List<LogEntry>,
        s: AppSettings
    ): Decision {
        if (!s.masterOn) return Decision(Action.ALLOW, null, "Filtro desligado")
        val p = PhoneUtil.parse(info.raw)
        val ativas = rules.filter { it.enabled }

        if (info.inContacts && s.allowContacts) {
            // Única exceção: regra "Por chip" marcada para valer também para contatos.
            val chip = ativas.firstOrNull { it.type == RuleType.SIM && it.count == 1 && matches(it, p, info, history, s) }
            if (chip != null) {
                return if (chip.action == Action.ALLOW) Decision(Action.ALLOW, chip, "Liberada: ${chip.name}")
                else Decision(chip.action, chip, chip.name)
            }
            return Decision(Action.ALLOW, null, "Contato da agenda")
        }

        ativas.firstOrNull { it.action == Action.ALLOW && matches(it, p, info, history, s) }
            ?.let { return Decision(Action.ALLOW, it, "Liberada: ${it.name}") }
        ativas.firstOrNull { it.action == Action.BLOCK && matches(it, p, info, history, s) }
            ?.let { return Decision(Action.BLOCK, it, it.name) }
        ativas.firstOrNull { it.action == Action.SILENCE && matches(it, p, info, history, s) }
            ?.let { return Decision(Action.SILENCE, it, it.name) }

        if (s.nivelRigor >= 2 && info.agendaLegivel && !info.inContacts) {
            return Decision(Action.BLOCK, null, "Modo Fortaleza: fora da agenda")
        }

        return Decision(Action.ALLOW, null, "Nenhuma regra aplicada")
    }

    private fun lista(valor: String): List<String> =
        valor.split(',', ' ', ';')
            .map { t -> t.filter { it.isDigit() } }
            .filter { it.isNotEmpty() }

    private fun minutosDoDia(t: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    private fun matches(
        r: Rule,
        p: PhoneUtil.Parsed,
        info: CallInfo,
        history: List<LogEntry>,
        s: AppSettings
    ): Boolean {
        // Número oculto não tem dígitos: só regras que não dependem do número se aplicam.
        if (info.hidden && r.type != RuleType.HIDDEN && r.type != RuleType.UNKNOWN && r.type != RuleType.TIME &&
            r.type != RuleType.SIM
        ) {
            return false
        }
        return when (r.type) {
            RuleType.DDD -> p.ddd.isNotEmpty() && lista(r.value).contains(p.ddd)

            RuleType.PREFIX -> {
                val v = r.value.filter { it.isDigit() }
                v.isNotEmpty() && (p.national.startsWith(v) || p.rawDigits.startsWith(v))
            }

            RuleType.EXACT -> {
                val alvo = PhoneUtil.parse(r.value).national
                alvo.isNotEmpty() && alvo == p.national
            }

            RuleType.HIDDEN -> info.hidden

            RuleType.UNKNOWN -> !info.inContacts && (
                // value vazio = vale para os dois chips; "1" ou "2" = só aquele chip
                r.value.isBlank() || (info.chip != 0 && info.chip.toString() == r.value.trim())
            )

            RuleType.SIMILAR -> {
                val n = r.digits
                if (p.national.length < n) {
                    false
                } else {
                    val chave = p.national.take(n)
                    val corte = info.time - r.minutes * 60_000L
                    val distintos = history
                        .filter {
                            it.time >= corte && !it.hidden &&
                                it.national.length >= n && it.national.take(n) == chave
                        }
                        .map { it.national }
                        .toMutableSet()
                    distintos.add(p.national)
                    distintos.size >= r.count
                }
            }

            RuleType.REPEAT -> {
                if (p.national.isEmpty()) {
                    false
                } else {
                    val corte = info.time - r.minutes * 60_000L
                    val anteriores = history.count { it.time >= corte && it.national == p.national }
                    anteriores + 1 >= r.count
                }
            }

            RuleType.SAME_AS_MINE -> {
                val meu = PhoneUtil.parse(r.value.ifBlank { s.myNumber }).national
                val n = r.digits
                meu.length >= n && p.national.length >= n &&
                    p.national.take(n) == meu.take(n) && p.national != meu
            }

            RuleType.TIME -> {
                if (info.inContacts) {
                    false
                } else {
                    val agora = minutosDoDia(info.time)
                    if (r.start <= r.end) agora in r.start until r.end
                    else agora >= r.start || agora < r.end
                }
            }

            RuleType.LINE -> p.lineType != null && p.lineType == r.value

            RuleType.INTERNATIONAL -> p.international

            RuleType.VERIFY_FAILED -> info.verificationFailed

            RuleType.CALLED_BEFORE ->
                info.ultimaSaida > 0L && info.time - info.ultimaSaida <= r.count.coerceAtLeast(1) * 86_400_000L

            RuleType.RANGE -> {
                val q = r.value.split("|")
                val a = q.getOrNull(0)?.filter { it.isDigit() }?.toLongOrNull()
                val b = q.getOrNull(1)?.filter { it.isDigit() }?.toLongOrNull()
                val n = p.national.toLongOrNull()
                a != null && b != null && n != null && n in minOf(a, b)..maxOf(a, b)
            }

            RuleType.SIM -> info.chip != 0 && info.chip.toString() == r.value.trim()

            RuleType.REGEX -> try {
                Regex(r.value).containsMatchIn(p.national)
            } catch (e: Exception) {
                false
            }
        }
    }
}
