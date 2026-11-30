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
