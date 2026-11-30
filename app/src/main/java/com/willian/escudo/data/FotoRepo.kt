package com.willian.escudo.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import com.willian.escudo.engine.PhoneUtil

/** Foto do contato (quando o número está salvo na agenda e tem foto). */
object FotoRepo {
    private val cache = LruCache<String, Bitmap>(80)
    private val semFoto = HashSet<String>()

    fun foto(ctx: Context, numero: String?): Bitmap? {
        if (numero.isNullOrBlank()) return null
        val chave = PhoneUtil.parse(numero).national.ifEmpty { numero }
        cache.get(chave)?.let { return it }
        synchronized(semFoto) { if (chave in semFoto) return null }
        var bmp: Bitmap? = null
        try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(numero))
            ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.PHOTO_URI), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val foto = c.getString(0)
                    if (!foto.isNullOrEmpty()) {
                        ctx.contentResolver.openInputStream(Uri.parse(foto))?.use { bmp = BitmapFactory.decodeStream(it) }
                    }
                }
            }
        } catch (e: Exception) {
        }
        val r = bmp
        if (r != null) cache.put(chave, r) else synchronized(semFoto) { semFoto.add(chave) }
        return r
    }
}
