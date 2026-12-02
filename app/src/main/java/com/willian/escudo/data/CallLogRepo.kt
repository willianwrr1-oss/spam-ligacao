package com.willian.escudo.data

import android.content.Context
import android.os.Bundle
import android.provider.CallLog
import android.content.ContentResolver
import com.willian.escudo.engine.PhoneUtil

/** Leitura do registro de chamadas do aparelho. */
object CallLogRepo {

    data class Registro(
        val numero: String,
        val nome: String?,
        val tipo: Int,
        val data: Long,
        val duracao: Long,
        val contaId: String? = null,
        val contaComp: String? = null,
        val recursos: Int = 0
    ) {
        /** "HD", "Wi-Fi", "HD · Wi-Fi" ou vazio, conforme o que o Android registrou na chamada. */
        fun selo(): String = CallLogRepo.seloDe(recursos)
    }

    fun seloDe(recursos: Int): String = listOfNotNull(
        if (recursos and CallLog.Calls.FEATURES_HD_CALL != 0) "HD" else null,
        if (recursos and CallLog.Calls.FEATURES_WIFI != 0) "Wi-Fi" else null
    ).joinToString(" · ")

    /** Todas as chamadas do mesmo número (compara pela forma nacional, ignorando +55, 0 e operadora). */
    fun historico(ctx: Context, numero: String, limite: Int = 3000): List<Registro> {
        val alvo = PhoneUtil.parse(numero).national
        if (alvo.isEmpty()) return emptyList()
        return recentes(ctx, limite).filter { PhoneUtil.parse(it.numero).national == alvo }
    }

    /** Data da última chamada que EU fiz para o número (0 se não houver ou sem permissão). */
    fun ultimaSaida(ctx: Context, numero: String): Long {
        val alvo = PhoneUtil.parse(numero).national
        if (alvo.length < 8) return 0L
        return try {
            val extras = Bundle().apply {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${CallLog.Calls.TYPE} = ?")
                putStringArray(
                    ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                    arrayOf(CallLog.Calls.OUTGOING_TYPE.toString())
                )
                putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${CallLog.Calls.DATE} DESC")
                putInt(ContentResolver.QUERY_ARG_LIMIT, 600)
            }
            var achada = 0L
            ctx.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.DATE),
                extras,
                null
            )?.use { c ->
                while (c.moveToNext()) {
                    if (PhoneUtil.parse(c.getString(0) ?: "").national == alvo) {
                        achada = c.getLong(1)
                        break
                    }
                }
            }
            achada
        } catch (e: Exception) {
            0L
        }
    }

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
                    CallLog.Calls.DURATION,
                    CallLog.Calls.PHONE_ACCOUNT_ID,
                    CallLog.Calls.PHONE_ACCOUNT_COMPONENT_NAME,
                    CallLog.Calls.FEATURES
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
                            duracao = c.getLong(4),
                            contaId = c.getString(5),
                            contaComp = c.getString(6),
                            recursos = c.getInt(7)
                        )
                    )
                }
            }
        } catch (e: Exception) {
        }
        return saida
    }
}
