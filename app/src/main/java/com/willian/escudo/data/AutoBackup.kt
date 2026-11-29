package com.willian.escudo.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Backup automático diário (0h00) na pasta escolhida pelo usuário. */
object AutoBackup {

    private const val PREFS = "auto_backup"
    private const val PREFIX = "ChamadasPRO-auto-"
    private const val MANTER = 7

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ativo(ctx: Context): Boolean = prefs(ctx).getBoolean("ativo", false) && pasta(ctx) != null
    fun pasta(ctx: Context): Uri? = prefs(ctx).getString("pasta", null)?.let { Uri.parse(it) }
    fun nomePasta(ctx: Context): String {
        val u = pasta(ctx) ?: return ""
        val id = try { DocumentsContract.getTreeDocumentId(u) } catch (e: Exception) { return u.toString() }
        return id.substringAfter(':', id).ifEmpty { "Armazenamento interno" }
    }
    fun ultimo(ctx: Context): String = prefs(ctx).getString("ultimo", "") ?: ""

    fun definirPasta(ctx: Context, uri: Uri) {
        try {
            ctx.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) { }
        prefs(ctx).edit().putString("pasta", uri.toString()).putBoolean("ativo", true).apply()
        agendar(ctx)
    }

    fun definirAtivo(ctx: Context, ativo: Boolean) {
        prefs(ctx).edit().putBoolean("ativo", ativo).apply()
        if (ativo) agendar(ctx) else cancelar(ctx)
    }

    private fun pendente(ctx: Context): PendingIntent {
        val i = Intent(ctx, AutoBackupReceiver::class.java).setAction("com.willian.escudo.AUTO_BACKUP")
        return PendingIntent.getBroadcast(ctx, 7001, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Agenda para a próxima 0h00. */
    fun agendar(ctx: Context) {
        if (!ativo(ctx)) return
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, 1)
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pendente(ctx))
    }

    fun cancelar(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendente(ctx))
    }

    private fun hoje(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    /**
     * Faz o backup do dia. Sem [forcar], pula se já houve um hoje (cobre o caso de o aparelho
     * estar desligado à meia-noite: o backup sai na primeira oportunidade do dia seguinte).
     * Devolve null se deu certo, ou a mensagem de erro.
     */
    @Synchronized
    fun executar(ctx: Context, forcar: Boolean = false): String? {
        val app = ctx.applicationContext
        val tree = pasta(app) ?: return "Nenhuma pasta escolhida"
        if (!forcar && (!ativo(app) || ultimo(app).startsWith(hoje()))) return null
        return try {
            val cr = app.contentResolver
            val pai = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val nome = PREFIX + hoje() + ".json"
            val existentes = listar(app, tree)
            existentes.filter { it.first == nome }.forEach {
                try { DocumentsContract.deleteDocument(cr, it.second) } catch (e: Exception) { }
            }
            val novo = DocumentsContract.createDocument(cr, pai, "application/json", nome)
                ?: return "Não consegui criar o arquivo na pasta"
            cr.openOutputStream(novo)?.use { it.write(BackupRepo.exportar().toByteArray(Charsets.UTF_8)) }
                ?: return "Não consegui gravar o arquivo"
            // mantém só os últimos
            val antigos = listar(app, tree).filter { it.first != nome && it.first.startsWith(PREFIX) }
                .sortedBy { it.first }
            val sobra = antigos.size - (MANTER - 1)
            if (sobra > 0) antigos.take(sobra).forEach {
                try { DocumentsContract.deleteDocument(cr, it.second) } catch (e: Exception) { }
            }
            prefs(app).edit().putString("ultimo", hoje() + " " + SimpleDateFormat("HH:mm", Locale.US).format(Date())).apply()
            null
        } catch (e: Exception) {
            "Falha no backup automático: " + (e.message ?: "erro")
        }
    }

    private fun listar(ctx: Context, tree: Uri): List<Pair<String, Uri>> {
        val saida = ArrayList<Pair<String, Uri>>()
        val filhos = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        ctx.contentResolver.query(
            filhos,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null
        )?.use { c ->
            while (c.moveToNext()) {
                val id = c.getString(0)
                val nome = c.getString(1) ?: continue
                saida.add(Pair(nome, DocumentsContract.buildDocumentUriUsingTree(tree, id)))
            }
        }
        return saida
    }
}

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pr = goAsync()
        Thread {
            try {
                if (intent?.action == "com.willian.escudo.AUTO_BACKUP") AutoBackup.executar(context)
                AutoBackup.agendar(context)
            } finally {
                pr.finish()
            }
        }.start()
    }
}
