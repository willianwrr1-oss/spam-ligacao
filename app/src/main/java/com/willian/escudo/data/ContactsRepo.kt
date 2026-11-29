package com.willian.escudo.data

import android.content.ContentProviderOperation
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts

/** Acesso à agenda do aparelho (inclui contatos sincronizados com a conta Google). */
object ContactsRepo {

    data class Contato(val id: Long, val lookup: String, val nome: String, val favorito: Boolean)
    data class Numero(val numero: String, val tipo: String)
    data class Conta(val nome: String, val tipo: String)

    fun listar(ctx: Context): List<Contato> {
        val saida = ArrayList<Contato>()
        try {
            ctx.contentResolver.query(
                Contacts.CONTENT_URI,
                arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY, Contacts.STARRED),
                "${Contacts.HAS_PHONE_NUMBER}=1",
                null,
                "${Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC"
            )?.use { c ->
                while (c.moveToNext()) {
                    saida.add(
                        Contato(
                            id = c.getLong(0),
                            lookup = c.getString(1) ?: "",
                            nome = c.getString(2) ?: "",
                            favorito = c.getInt(3) == 1
                        )
                    )
                }
            }
        } catch (e: Exception) {
            // sem permissão ou provedor indisponível
        }
        return saida
    }

    fun numeros(ctx: Context, contatoId: Long): List<Numero> {
        val saida = ArrayList<Numero>()
        try {
            ctx.contentResolver.query(
                Phone.CONTENT_URI,
                arrayOf(Phone.NUMBER, Phone.TYPE, Phone.LABEL),
                "${Phone.CONTACT_ID}=?",
                arrayOf(contatoId.toString()),
                null
            )?.use { c ->
                while (c.moveToNext()) {
                    val numero = c.getString(0) ?: continue
                    val rotulo = Phone.getTypeLabel(ctx.resources, c.getInt(1), c.getString(2)).toString()
                    saida.add(Numero(numero, rotulo))
                }
            }
        } catch (e: Exception) {
        }
        return saida.distinctBy { it.numero.filter { ch -> ch.isDigit() } }
    }

    /** Nome do contato para um número, ou null se não estiver na agenda. */
    fun nomePara(ctx: Context, numero: String?): String? {
        if (numero.isNullOrBlank()) return null
        return try {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(numero))
            ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) {
            null
        }
    }

    /** Até 3 sugestões (nome, número) para o que foi digitado no teclado. */
    fun sugestoes(ctx: Context, texto: String): List<Pair<String, String>> {
        val saida = ArrayList<Pair<String, String>>()
        try {
            val uri = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(texto))
            ctx.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)
                ?.use { c ->
                    while (c.moveToNext() && saida.size < 3) {
                        val nome = c.getString(0) ?: continue
                        val num = c.getString(1) ?: continue
                        saida.add(nome to num)
                    }
                }
        } catch (e: Exception) {
        }
        return saida
    }

    /** Contas Google com contatos sincronizados neste aparelho. */
    fun contasGoogle(ctx: Context): List<Conta> {
        val conjunto = LinkedHashSet<Conta>()
        try {
            ctx.contentResolver.query(
                ContactsContract.Settings.CONTENT_URI,
                arrayOf(ContactsContract.Settings.ACCOUNT_NAME, ContactsContract.Settings.ACCOUNT_TYPE),
                null, null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val n = c.getString(0)
                    val t = c.getString(1)
                    if (!n.isNullOrBlank() && t == "com.google") conjunto.add(Conta(n, t))
                }
            }
        } catch (e: Exception) {
        }
        if (conjunto.isEmpty()) {
            try {
                ctx.contentResolver.query(
                    RawContacts.CONTENT_URI,
                    arrayOf(RawContacts.ACCOUNT_NAME, RawContacts.ACCOUNT_TYPE),
                    "${RawContacts.DELETED}=0",
                    null, null
                )?.use { c ->
                    while (c.moveToNext()) {
                        val n = c.getString(0)
                        val t = c.getString(1)
                        if (!n.isNullOrBlank() && t == "com.google") conjunto.add(Conta(n, t))
                    }
                }
            } catch (e: Exception) {
            }
        }
        return conjunto.toList()
    }

    /**
     * Cria o contato. Com [conta] Google, o Android sincroniza com o Gmail/Contatos Google
     * sozinho; com conta nula, fica só no aparelho.
     */
    fun salvar(ctx: Context, nome: String, telefone: String, conta: Conta?): Boolean {
        return try {
            val ops = ArrayList<ContentProviderOperation>()
            ops.add(
                ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                    .withValue(RawContacts.ACCOUNT_TYPE, conta?.tipo)
                    .withValue(RawContacts.ACCOUNT_NAME, conta?.nome)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, StructuredName.CONTENT_ITEM_TYPE)
                    .withValue(StructuredName.DISPLAY_NAME, nome)
                    .build()
            )
            ops.add(
                ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                    .withValue(Data.MIMETYPE, Phone.CONTENT_ITEM_TYPE)
                    .withValue(Phone.NUMBER, telefone)
                    .withValue(Phone.TYPE, Phone.TYPE_MOBILE)
                    .build()
            )
            ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun excluir(ctx: Context, lookup: String): Boolean = try {
        val uri = Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, lookup)
        ctx.contentResolver.delete(uri, null, null) > 0
    } catch (e: Exception) {
        false
    }
}
