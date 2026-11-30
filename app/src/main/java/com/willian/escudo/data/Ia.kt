package com.willian.escudo.data

import android.content.Context
import com.willian.escudo.engine.PhoneUtil
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.exp
import kotlin.math.min

/** Configuração das "IAs" (tudo roda no aparelho; nada é enviado para fora). */
object IaConfig {
    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences("ia", Context.MODE_PRIVATE)

    // Chave geral
    fun ligada(ctx: Context) = p(ctx).getBoolean("ligada", true)
    fun ligada(ctx: Context, v: Boolean) = p(ctx).edit().putBoolean("ligada", v).apply()

    // Cada IA: 0 pontuador, 1 prefixos, 2 rajadas. "ativa" e "auto" (padrão: ativa, sem automático).
    fun ativa(ctx: Context, i: Int) = p(ctx).getBoolean("ativa$i", true)
    fun ativa(ctx: Context, i: Int, v: Boolean) = p(ctx).edit().putBoolean("ativa$i", v).apply()
    fun auto(ctx: Context, i: Int) = p(ctx).getBoolean("auto$i", false)
    fun auto(ctx: Context, i: Int, v: Boolean) = p(ctx).edit().putBoolean("auto$i", v).apply()

    fun limitePerguntar(ctx: Context) = p(ctx).getInt("limPerg", 50)
    fun limitePerguntar(ctx: Context, v: Int) = p(ctx).edit().putInt("limPerg", v).apply()
    fun limiteAuto(ctx: Context) = p(ctx).getInt("limAuto", 85)
    fun limiteAuto(ctx: Context, v: Int) = p(ctx).edit().putInt("limAuto", v).apply()
    fun segundos(ctx: Context) = p(ctx).getInt("seg", 3)
    fun segundos(ctx: Context, v: Int) = p(ctx).edit().putInt("seg", v).apply()

    fun reiniciarAprendizado(ctx: Context) {
        p(ctx).edit().remove("pesos").remove("bayes").apply()
    }

    internal fun prefs(ctx: Context) = p(ctx)
}

/** O que a IA concluiu sobre uma chamada que terminou. */
class Veredito(
    val numero: String,
    val nacional: String,
    val prefixo: String,
    val nota: Int,
    val motivos: List<String>,
    val x: DoubleArray,
    /** Ação automática permitida (só se o usuário ligou o automático): "NUM", "PREF" ou null. */
    val automatico: String?,
    val perguntar: Boolean
)

object Ia {
    private val NOMES = arrayOf("desligou logo", "toque curto", "sem histórico", "grupo já bloqueado", "prefixo suspeito", "rajada", "repetiu hoje")
    private val INICIAL = doubleArrayOf(3.0, 2.0, 1.0, 1.5, 1.5, 1.5, 1.0)
    private const val BIAS = -2.5

    // ---------- IA 1: pontuador que aprende (regressão logística) ----------
    private fun pesosComBias(ctx: Context): DoubleArray {
        val s = IaConfig.prefs(ctx).getString("pesos", null)
        val v = s?.split(",")?.mapNotNull { it.toDoubleOrNull() }
        return if (v != null && v.size == INICIAL.size + 1) v.toDoubleArray() else DoubleArray(INICIAL.size + 1) { if (it < INICIAL.size) INICIAL[it] else BIAS }
    }

    private fun sigmoide(z: Double) = 1.0 / (1.0 + exp(-z))

    private fun probabilidade(w: DoubleArray, x: DoubleArray): Double {
        var z = w[INICIAL.size]
        for (i in x.indices) z += w[i] * x[i]
        return sigmoide(z)
    }

    /** Aprende com a decisão do usuário: y = 1 (era suspeito) ou 0 (não era). */
    fun aprender(ctx: Context, x: DoubleArray, prefixo: String, y: Int) {
        if (x.size != INICIAL.size) return // aviso de teste: não ensina nada
        val w = pesosComBias(ctx)
        val erro = y - probabilidade(w, x)
        val lr = 0.3
        for (i in x.indices) w[i] += lr * erro * x[i]
        w[INICIAL.size] += lr * erro
        IaConfig.prefs(ctx).edit().putString("pesos", w.joinToString(",")).apply()
        if (prefixo.isNotEmpty()) registrarPrefixo(ctx, prefixo, y)
    }

    // ---------- IA 2: prefixos (Naive Bayes simples com suavização) ----------
    private fun lerBayes(ctx: Context): JSONObject =
        try { JSONObject(IaConfig.prefs(ctx).getString("bayes", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }

    private fun registrarPrefixo(ctx: Context, prefixo: String, y: Int) {
        val o = lerBayes(ctx)
        val a = o.optJSONArray(prefixo)
        var b = a?.optInt(0) ?: 0
        var i = a?.optInt(1) ?: 0
        if (y == 1) b++ else i++
        o.put(prefixo, org.json.JSONArray().put(b).put(i))
        IaConfig.prefs(ctx).edit().putString("bayes", o.toString()).apply()
    }

    /** Devolve (bloqueios, ignorados) deste prefixo. */
    fun contagemPrefixo(ctx: Context, prefixo: String): Pair<Int, Int> {
        val a = lerBayes(ctx).optJSONArray(prefixo) ?: return Pair(0, 0)
        return Pair(a.optInt(0), a.optInt(1))
    }

    // ---------- Avaliação de uma chamada que terminou ----------
    class Fim(val numero: String, val atendida: Boolean, val duracaoMs: Long, val toqueMs: Long, val causaRemota: Boolean)

    fun avaliar(ctx: Context, f: Fim): Veredito? {
        if (!IaConfig.ligada(ctx) || !IaConfig.ativa(ctx, 0)) return null
        if (f.numero.isBlank()) return null
        val seg = IaConfig.segundos(ctx)
        val desligouLogo = f.atendida && f.causaRemota && f.duracaoMs <= seg * 1000L
        val toqueCurto = !f.atendida && f.causaRemota && f.toqueMs in 1L..9000L
        if (!desligouLogo && !toqueCurto) return null
        if (ContactsRepo.nomePara(ctx, f.numero) != null) return null

        val parsed = PhoneUtil.parse(f.numero)
        val nac = parsed.national
        if (nac.length < 10) return null
        val pref = nac.take(7)

        val log = CallLogRepo.recentes(ctx, 500)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val inicioDia = cal.timeInMillis
        val agora = System.currentTimeMillis()
        val doNumero = log.filter { PhoneUtil.parse(it.numero).national == nac }
        val semHistorico = doNumero.none { it.tipo == 2 || (it.tipo == 1 && it.duracao > 10) }
        val repetiuHoje = doNumero.any { it.data >= inicioDia }
        val grupo = log.filter { agora - it.data < 60 * 60_000L }
            .map { PhoneUtil.parse(it.numero).national }
            .filter { it.length >= 10 && it.take(7) == pref }
            .toMutableSet().also { it.add(nac) }.size
        val bloqueadosNoGrupo = Store.rules.value.count {
            it.type == RuleType.EXACT && it.action == Action.BLOCK && it.value.length >= 10 && it.value.take(7) == pref
        }
        val (bl, ig) = contagemPrefixo(ctx, pref)
        val bayes = if (bl + ig == 0) 0.0 else (bl - ig).toDouble() / (bl + ig + 1)

        val usaPref = IaConfig.ativa(ctx, 1)
        val usaRajada = IaConfig.ativa(ctx, 2)
        val x = doubleArrayOf(
            if (desligouLogo) 1.0 else 0.0,
            if (toqueCurto) 1.0 else 0.0,
            if (semHistorico) 1.0 else 0.0,
            if (usaPref) min(bloqueadosNoGrupo, 3) / 3.0 else 0.0,
            if (usaPref) bayes else 0.0,
            if (usaRajada) min(grupo - 1, 4) / 4.0 else 0.0,
            if (repetiuHoje) 1.0 else 0.0
        )
        val nota = (probabilidade(pesosComBias(ctx), x) * 100).toInt()

        val motivos = ArrayList<String>()
        if (desligouLogo) motivos.add("Desligou em ${f.duracaoMs / 1000}s depois de atendida")
        if (toqueCurto) motivos.add("Tocou pouco e caiu")
        if (semHistorico) motivos.add("Sem histórico com este número")
        if (repetiuHoje) motivos.add("Já ligou hoje")
        if (usaRajada && grupo >= 2) motivos.add("$grupo números do mesmo grupo ligaram na última hora")
        if (usaPref && bloqueadosNoGrupo > 0) motivos.add("Você já bloqueou $bloqueadosNoGrupo número(s) do mesmo grupo")
        if (usaPref && bl > 0 && bayes > 0.3) motivos.add("Esse prefixo costuma ser spam para você")

        // Ação automática: só se o usuário ligou o automático daquela IA
        var auto: String? = null
        if (IaConfig.auto(ctx, 0) && nota >= IaConfig.limiteAuto(ctx)) auto = "NUM"
        if (IaConfig.auto(ctx, 1) && usaPref && bl >= 3 && bl + ig > 0 && bl.toDouble() / (bl + ig) >= 0.9) auto = "PREF"
        if (IaConfig.auto(ctx, 2) && usaRajada && grupo >= 3) auto = "PREF"

        val pergunta = nota >= IaConfig.limitePerguntar(ctx)
        if (!pergunta && auto == null) return null
        return Veredito(f.numero, nac, pref, nota, motivos, x, auto, pergunta)
    }

    /** Aviso prévio, enquanto a chamada ainda toca: só sinais que já se conhecem antes de atender. */
    class Previa(val nota: Int, val motivos: List<String>)

    fun previa(ctx: Context, numero: String): Previa? {
        if (!IaConfig.ligada(ctx) || !IaConfig.ativa(ctx, 0)) return null
        if (numero.isBlank()) return null
        if (ContactsRepo.nomePara(ctx, numero) != null) return null
        val nac = PhoneUtil.parse(numero).national
        if (nac.length < 10) return null
        val pref = nac.take(7)

        val log = CallLogRepo.recentes(ctx, 500)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val inicioDia = cal.timeInMillis
        val agora = System.currentTimeMillis()
        val doNumero = log.filter { PhoneUtil.parse(it.numero).national == nac }
        val semHistorico = doNumero.none { it.tipo == 2 || (it.tipo == 1 && it.duracao > 10) }
        val repetiuHoje = doNumero.any { it.data >= inicioDia }
        val grupo = log.filter { agora - it.data < 60 * 60_000L }
            .map { PhoneUtil.parse(it.numero).national }
            .filter { it.length >= 10 && it.take(7) == pref }
            .toMutableSet().also { it.add(nac) }.size
        val bloqueadosNoGrupo = Store.rules.value.count {
            it.type == RuleType.EXACT && it.action == Action.BLOCK && it.value.length >= 10 && it.value.take(7) == pref
        }
        val (bl, ig) = contagemPrefixo(ctx, pref)
        val bayes = if (bl + ig == 0) 0.0 else (bl - ig).toDouble() / (bl + ig + 1)
        val usaPref = IaConfig.ativa(ctx, 1)
        val usaRajada = IaConfig.ativa(ctx, 2)

        val sinalForte = (usaPref && bloqueadosNoGrupo > 0) ||
            (usaPref && bl > 0 && bayes > 0.3) ||
            (usaRajada && grupo >= 3)
        if (!sinalForte) return null

        val x = doubleArrayOf(
            0.0,
            0.0,
            if (semHistorico) 1.0 else 0.0,
            if (usaPref) min(bloqueadosNoGrupo, 3) / 3.0 else 0.0,
            if (usaPref) bayes else 0.0,
            if (usaRajada) min(grupo - 1, 4) / 4.0 else 0.0,
            if (repetiuHoje) 1.0 else 0.0
        )
        val nota = (probabilidade(pesosComBias(ctx), x) * 100).toInt()
        if (nota < IaConfig.limitePerguntar(ctx)) return null

        val motivos = ArrayList<String>()
        if (usaPref && bloqueadosNoGrupo > 0) motivos.add("Você já bloqueou $bloqueadosNoGrupo número(s) do mesmo grupo")
        if (usaPref && bl > 0 && bayes > 0.3) motivos.add("Esse prefixo costuma ser spam para você")
        if (usaRajada && grupo >= 2) motivos.add("$grupo números do mesmo grupo ligaram na última hora")
        if (semHistorico) motivos.add("Sem histórico com este número")
        if (repetiuHoje) motivos.add("Já ligou hoje")
        return Previa(nota, motivos)
    }

    fun nomeSinal(i: Int) = NOMES[i]
}

/** Aplica a decisão (do usuário ou automática) e ensina as IAs. */
object Decisao {
    const val NUM = "NUM"
    const val PREF = "PREF"
    const val IGNORAR = "IGNORAR"

    /** Devolve o id da regra criada (para poder desfazer) ou null. */
    fun aplicar(ctx: Context, acao: String, nacional: String, prefixo: String, x: DoubleArray): String? {
        return when (acao) {
            NUM -> {
                val id = newId()
                Store.upsertRule(Rule(id, RuleType.EXACT, "IA: bloqueio de $nacional", nacional, action = Action.BLOCK))
                Ia.aprender(ctx, x, prefixo, 1)
                id
            }
            PREF -> {
                val id = newId()
                Store.upsertRule(Rule(id, RuleType.PREFIX, "IA: começa com $prefixo", prefixo, action = Action.BLOCK))
                Ia.aprender(ctx, x, prefixo, 1)
                id
            }
            else -> {
                Ia.aprender(ctx, x, prefixo, 0)
                null
            }
        }
    }
}
