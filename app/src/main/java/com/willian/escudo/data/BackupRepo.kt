package com.willian.escudo.data

import org.json.JSONArray
import org.json.JSONObject

/** Backup e restauração de regras, histórico do filtro e ajustes em um arquivo JSON. */
object BackupRepo {

    private const val MARCA = "ChamadasPRO"
    private const val VERSAO = 1

    class Conteudo(
        val regras: List<Rule>,
        val historico: List<LogEntry>,
        val ajustes: AppSettings?,
        val data: Long
    )

    fun exportar(): String {
        val o = JSONObject()
        o.put("app", MARCA)
        o.put("versaoBackup", VERSAO)
        o.put("criadoEm", System.currentTimeMillis())
        o.put("ajustes", Store.settings.value.toJson())
        val rs = JSONArray()
        Store.rules.value.forEach { rs.put(it.toJson()) }
        o.put("regras", rs)
        val lg = JSONArray()
        Store.log.value.forEach { lg.put(it.toJson()) }
        o.put("historico", lg)
        return o.toString(2)
    }

    /** Lê o texto do backup; devolve null se não for um backup do Chamadas PRO. */
    fun ler(texto: String): Conteudo? = try {
        val o = JSONObject(texto)
        if (o.optString("app") != MARCA) {
            null
        } else {
            val ra = o.optJSONArray("regras") ?: JSONArray()
            val la = o.optJSONArray("historico") ?: JSONArray()
            Conteudo(
                regras = (0 until ra.length()).mapNotNull { Rule.fromJson(ra.getJSONObject(it)) },
                historico = (0 until la.length()).mapNotNull { LogEntry.fromJson(la.getJSONObject(it)) },
                ajustes = o.optJSONObject("ajustes")?.let { AppSettings.fromJson(it) },
                data = o.optLong("criadoEm", 0L)
            )
        }
    } catch (e: Exception) {
        null
    }
}
