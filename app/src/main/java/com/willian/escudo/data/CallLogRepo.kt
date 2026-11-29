package com.willian.escudo.data

import android.content.Context
import android.os.Bundle
import android.provider.CallLog
import android.content.ContentResolver

/** Leitura do registro de chamadas do aparelho. */
object CallLogRepo {

    data class Registro(
        val numero: String,
        val nome: String?,
        val tipo: Int,
        val data: Long,
        val duracao: Long
    )

    fun recentes(ctx: Context, limite: Int = 200): List<Registro> {
        val saida = ArrayList<Registro>()
        try {
            val extras = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${CallLog.Calls.DATE} DESC")
                putInt(ContentResolver.QUERY_ARG_LIMIT, limite)
            }
            ctx.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(
                    CallLog.Calls.NUMBER,
                    CallLog.Calls.CACHED_NAME,
                    CallLog.Calls.TYPE,
                    CallLog.Calls.DATE,
                    CallLog.Calls.DURATION
                ),
                extras,
                null
            )?.use { c ->
                while (c.moveToNext()) {
                    saida.add(
                        Registro(
                            numero = c.getString(0) ?: "",
                            nome = c.getString(1)?.takeIf { it.isNotBlank() },
                            tipo = c.getInt(2),
                            data = c.getLong(3),
                            duracao = c.getLong(4)
                        )
                    )
                }
            }
        } catch (e: Exception) {
        }
        return saida
    }
}
