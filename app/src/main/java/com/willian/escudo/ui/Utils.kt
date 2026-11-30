package com.willian.escudo.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.willian.escudo.data.SimRepo

fun temPermissao(ctx: Context, p: String): Boolean =
    ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

fun papelRetido(ctx: Context, papel: String): Boolean = try {
    ctx.getSystemService(RoleManager::class.java).isRoleHeld(papel)
} catch (e: Exception) {
    false
}

fun intentPapel(ctx: Context, papel: String): Intent? = try {
    ctx.getSystemService(RoleManager::class.java).createRequestRoleIntent(papel)
} catch (e: Exception) {
    null
}

/** Mantém só dígitos e os símbolos de discagem. */
/** Forma para o teclado: nacional (sem +55/0/operadora) para número brasileiro; com + para internacional. */
fun numeroParaTeclado(numero: String): String {
    val p = com.willian.escudo.engine.PhoneUtil.parse(numero)
    return if (!p.international && p.national.isNotEmpty()) p.national else limparNumero(numero)
}

fun limparNumero(s: String): String = s.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }

/** Faz a ligação pelo Telecom (precisa da permissão CALL_PHONE). */
fun ligar(ctx: Context, numero: String) {
    if (numero.isBlank()) return
    try {
        val extras = Bundle()
        SimRepo.escolhido(ctx)?.let { extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) }
        ctx.getSystemService(TelecomManager::class.java)
            .placeCall(Uri.fromParts("tel", numero, null), extras)
    } catch (e: SecurityException) {
        Toast.makeText(ctx, "Permita fazer ligações para continuar", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(ctx, "Não foi possível ligar", Toast.LENGTH_SHORT).show()
    }
}

/** Liga pelo chip indicado; sem chip, usa o escolhido no teclado. */
fun ligarCom(ctx: Context, numero: String, handle: android.telecom.PhoneAccountHandle?) {
    if (numero.isBlank()) return
    try {
        val extras = Bundle()
        (handle ?: SimRepo.escolhido(ctx))?.let { extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) }
        ctx.getSystemService(TelecomManager::class.java)
            .placeCall(Uri.fromParts("tel", numero, null), extras)
    } catch (e: SecurityException) {
        Toast.makeText(ctx, "Permita fazer ligações para continuar", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(ctx, "Não foi possível ligar", Toast.LENGTH_SHORT).show()
    }
}

fun abrirMensagem(ctx: Context, numero: String) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(numero)))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
    }
}


/** Número só com dígitos e DDI, no formato que o WhatsApp espera (assume Brasil quando não há +). */
fun numeroParaZap(numero: String): String {
    val t = numeroParaTeclado(numero)
    val d = t.filter { it.isDigit() }
    return if (t.startsWith("+")) d else "55$d"
}

private val PACOTES_ZAP = listOf("com.whatsapp", "com.whatsapp.w4b")

fun temWhatsApp(ctx: Context): Boolean = PACOTES_ZAP.any {
    try {
        ctx.packageManager.getPackageInfo(it, 0); true
    } catch (e: Exception) {
        false
    }
}

/** Abre a conversa do WhatsApp com o número. */
fun abrirConversaZap(ctx: Context, numero: String) {
    val uri = Uri.parse("https://wa.me/" + numeroParaZap(numero))
    for (pacote in PACOTES_ZAP + listOf<String?>(null)) {
        try {
            val i = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pacote != null) i.setPackage(pacote)
            ctx.startActivity(i)
            return
        } catch (e: Exception) {
        }
    }
    android.widget.Toast.makeText(ctx, "WhatsApp não encontrado", android.widget.Toast.LENGTH_SHORT).show()
}

/**
 * Chamada de voz ou vídeo pelo WhatsApp. Usa a linha do contato que o próprio WhatsApp cria na agenda;
 * se o contato não estiver ligado ao WhatsApp, abre a conversa.
 */
fun chamarPeloZap(ctx: Context, contatoId: Long, numero: String, video: Boolean) {
    val mime = if (video) "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    else "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
    try {
        ctx.contentResolver.query(
            android.provider.ContactsContract.Data.CONTENT_URI,
            arrayOf(android.provider.ContactsContract.Data._ID),
            android.provider.ContactsContract.Data.CONTACT_ID + "=? AND " +
                android.provider.ContactsContract.Data.MIMETYPE + "=?",
            arrayOf(contatoId.toString(), mime),
            null
        )?.use { c ->
            if (c.moveToFirst()) {
                val uri = android.content.ContentUris.withAppendedId(
                    android.provider.ContactsContract.Data.CONTENT_URI, c.getLong(0)
                )
                for (pacote in PACOTES_ZAP) {
                    try {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW)
                                .setDataAndType(uri, mime)
                                .setPackage(pacote)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        return
                    } catch (e: Exception) {
                    }
                }
            }
        }
    } catch (e: Exception) {
    }
    android.widget.Toast.makeText(
        ctx, "Este contato não está ligado ao WhatsApp; abrindo a conversa", android.widget.Toast.LENGTH_LONG
    ).show()
    abrirConversaZap(ctx, numero)
}
