package com.willian.escudo.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

/** Estado do app em SharedPreferences (JSON) com StateFlow para a interface. */
object Store {
    private var sp: SharedPreferences? = null

    val rules = MutableStateFlow<List<Rule>>(emptyList())
    val log = MutableStateFlow<List<LogEntry>>(emptyList())
    val settings = MutableStateFlow(AppSettings())

    @Synchronized
    fun init(ctx: Context) {
        if (sp != null) return
        val p = ctx.applicationContext.getSharedPreferences("escudo", Context.MODE_PRIVATE)
        sp = p

        settings.value = p.getString("settings", null)?.let { s ->
            try {
                AppSettings.fromJson(JSONObject(s))
            } catch (e: Exception) {
                null
            }
        } ?: AppSettings()

        log.value = readList(p.getString("log", null)) { LogEntry.fromJson(it) }

        val rs = p.getString("rules", null)
        if (rs == null) {
            rules.value = defaultRules()
            persistRules()
        } else {
            rules.value = readList(rs) { Rule.fromJson(it) }
        }
    }

    private fun <T : Any> readList(s: String?, f: (JSONObject) -> T?): List<T> {
        if (s == null) return emptyList()
        return try {
            val a = JSONArray(s)
            (0 until a.length()).mapNotNull { f(a.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun persistRules() {
        val arr = JSONArray()
        rules.value.forEach { arr.put(it.toJson()) }
        sp?.edit()?.putString("rules", arr.toString())?.apply()
    }

    private fun persistLog() {
        val arr = JSONArray()
        log.value.forEach { arr.put(it.toJson()) }
        sp?.edit()?.putString("log", arr.toString())?.apply()
    }

    @Synchronized
    fun updateSettings(f: (AppSettings) -> AppSettings) {
        settings.value = f(settings.value)
        sp?.edit()?.putString("settings", settings.value.toJson().toString())?.apply()
    }

    @Synchronized
    fun upsertRule(r: Rule) {
        val l = rules.value.toMutableList()
        val i = l.indexOfFirst { it.id == r.id }
        if (i >= 0) l[i] = r else l.add(r)
        rules.value = l
        persistRules()
    }

    @Synchronized
    fun deleteRule(id: String) {
        rules.value = rules.value.filter { it.id != id }
        persistRules()
    }

    @Synchronized
    fun addHit(id: String) {
        rules.value = rules.value.map { if (it.id == id) it.copy(hits = it.hits + 1) else it }
        persistRules()
    }

    @Synchronized
    fun addLog(e: LogEntry) {
        log.value = (listOf(e) + log.value).take(500)
        persistLog()
    }

    @Synchronized
    fun clearLog() {
        log.value = emptyList()
        persistLog()
    }

    private fun defaultRules(): List<Rule> = listOf(
        Rule(
            id = newId(), type = RuleType.SIMILAR, name = "Números parecidos (mesmo bloco)",
            digits = 8, count = 3, minutes = 30, action = Action.BLOCK, enabled = true
        ),
        Rule(
            id = newId(), type = RuleType.VERIFY_FAILED, name = "Verificação da operadora falhou",
            action = Action.BLOCK, enabled = true
        ),
        Rule(
            id = newId(), type = RuleType.HIDDEN, name = "Número oculto",
            action = Action.SILENCE, enabled = false
        ),
        Rule(
            id = newId(), type = RuleType.UNKNOWN, name = "Fora da agenda",
            action = Action.SILENCE, enabled = false
        ),
        Rule(
            id = newId(), type = RuleType.INTERNATIONAL, name = "Internacional",
            action = Action.BLOCK, enabled = false
        ),
        Rule(
            id = newId(), type = RuleType.PREFIX, name = "Telemarketing 0303",
            value = "0303", action = Action.BLOCK, enabled = false
        )
    )
}
