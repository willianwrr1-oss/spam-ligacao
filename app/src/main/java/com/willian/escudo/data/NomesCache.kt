package com.willian.escudo.data

import android.content.Context
import com.willian.escudo.engine.PhoneUtil
import org.json.JSONObject

/**
 * Guarda no aparelho o nome da agenda de cada número já consultado, para o Recentes mostrar os nomes
 * na hora e só depois conferir a agenda em segundo plano.
 */
object NomesCache {
    private const val ARQ = "nomes_cache"
    private const val CHAVE = "json"
    private const val VALIDADE_MS = 60 * 60_000L      // nome confirmado há menos de 1 h não é consultado de novo
    private const val NEGATIVO_MS = 10 * 60_000L      // "não é contato" vale por 10 min

    private var mem: HashMap<String, Pair<String, Long>>? = null
    private val negativos = HashMap<String, Long>()

    private fun chave(numero: String): String = PhoneUtil.parse(numero).national.ifEmpty { numero }

    @Synchronized
    private fun carregar(ctx: Context): HashMap<String, Pair<String, Long>> {
        mem?.let { return it }
        val m = HashMap<String, Pair<String, Long>>()
        try {
            val txt = ctx.applicationContext.getSharedPreferences(ARQ, Context.MODE_PRIVATE).getString(CHAVE, null)
            if (txt != null) {
                val o = JSONObject(txt)
                for (k in o.keys()) {
                    val e = o.getJSONObject(k)
                    m[k] = e.getString("n") to e.getLong("t")
                }
            }
        } catch (e: Exception) {
        }
        mem = m
        return m
    }

    /** Nome guardado (mesmo velho), sem consultar a agenda. Instantâneo. */
    @Synchronized
    fun guardado(ctx: Context, numero: String): String? {
        if (numero.isBlank()) return null
        return carregar(ctx)[chave(numero)]?.first
    }

    /** Confere a agenda (se o dado guardado estiver velho) e atualiza o cache. Pode demorar: chamar fora da tela. */
    fun consultar(ctx: Context, numero: String): String? {
        if (numero.isBlank()) return null
        val k = chave(numero)
        val agora = System.currentTimeMillis()
        synchronized(this) {
            val e = carregar(ctx)[k]
            if (e != null && agora - e.second < VALIDADE_MS) return e.first
            val neg = negativos[k]
            if (e == null && neg != null && agora - neg < NEGATIVO_MS) return null
        }
        val n = ContactsRepo.nomePara(ctx, numero)
        synchronized(this) {
            val m = carregar(ctx)
            if (n != null) {
                m[k] = n to agora
                negativos.remove(k)
            } else {
                m.remove(k)
                negativos[k] = agora
            }
        }
        return n
    }

    @Synchronized
    fun gravar(ctx: Context) {
        try {
            val m = carregar(ctx)
            val o = JSONObject()
            // Limita o tamanho: guarda só os 1500 mais recentes.
            m.entries.sortedByDescending { it.value.second }.take(1500).forEach {
                o.put(it.key, JSONObject().put("n", it.value.first).put("t", it.value.second))
            }
            ctx.applicationContext.getSharedPreferences(ARQ, Context.MODE_PRIVATE)
                .edit().putString(CHAVE, o.toString()).apply()
        } catch (e: Exception) {
        }
    }
}
