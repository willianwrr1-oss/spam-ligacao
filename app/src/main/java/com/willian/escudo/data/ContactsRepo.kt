package com.willian.escudo.data

import android.accounts.Account
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.Context
import android.os.Bundle
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.RawContacts

/** Acesso à agenda do aparelho (inclui contatos sincronizados com a conta Google). */
object ContactsRepo {

    /** Onde o contato está guardado: só quem está no Google tem backup na nuvem do Google. */
    enum class Origem { GOOGLE, APARELHO, SIM, OUTRA }

    data class Contato(
        val id: Long,
        val lookup: String,
        val nome: String,
        val favorito: Boolean,
        val origem: Origem = Origem.APARELHO,
        val rotuloOrigem: String = ""
    )
    data class Numero(val numero: String, val tipo: String)
    data class Conta(val nome: String, val tipo: String)
    data class Existente(val id: Long, val lookup: String, val nome: String, val porNumero: Boolean)

    /** Procura um contato com o mesmo número (prioridade) ou com o mesmo nome. */
    fun buscarExistente(ctx: Context, nome: String, telefone: String): Existente? {
        try {
            if (telefone.count { it.isDigit() } >= 3) {
                val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(telefone))
                ctx.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.PhoneLookup._ID,
                        ContactsContract.PhoneLookup.LOOKUP_KEY,
                        ContactsContract.PhoneLookup.DISPLAY_NAME
                    ),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        return Existente(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "", true)
                    }
                }
            }
        } catch (e: Exception) {
        }
        try {
            if (nome.isNotBlank()) {
                ctx.contentResolver.query(
                    Contacts.CONTENT_URI,
                    arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY),
                    "${Contacts.DISPLAY_NAME_PRIMARY} LIKE ?",
                    arrayOf(nome.trim()),
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        return Existente(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "", false)
                    }
                }
            }
        } catch (e: Exception) {
        }
        return null
    }

    private fun classificar(tipo: String?): Origem {
        val t = (tipo ?: "").lowercase()
        return when {
            t == "com.google" -> Origem.GOOGLE
            t.isBlank() || t.contains("local") || t.endsWith(".phone") || t.contains("device") -> Origem.APARELHO
            t.contains("sim") -> Origem.SIM
            else -> Origem.OUTRA
        }
    }

    /** Para cada contato, onde ele está guardado. Se há uma cópia no Google, vale o Google. */
    private fun origens(ctx: Context): Map<Long, Pair<Origem, String>> {
        val m = HashMap<Long, Pair<Origem, String>>()
        try {
            ctx.contentResolver.query(
                RawContacts.CONTENT_URI,
                arrayOf(RawContacts.CONTACT_ID, RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME),
                "${RawContacts.DELETED}=0",
                null, null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val tipo = c.getString(1)
                    val nome = c.getString(2)
                    val o = classificar(tipo)
                    val rotulo = when (o) {
                        Origem.GOOGLE -> "Google · ${nome ?: ""}"
                        Origem.APARELHO -> "Só no aparelho"
                        Origem.SIM -> "Chip (SIM)"
                        Origem.OUTRA -> nome ?: tipo ?: "Outra conta"
                    }
                    val atual = m[id]
                    if (atual == null || (o == Origem.GOOGLE && atual.first != Origem.GOOGLE)) {
                        m[id] = o to rotulo
                    }
                }
            }
        } catch (e: Exception) {
        }
        return m
    }

    fun listar(ctx: Context): List<Contato> {
        val saida = ArrayList<Contato>()
        val origem = origens(ctx)
        try {
            ctx.contentResolver.query(
                Contacts.CONTENT_URI,
                arrayOf(Contacts._ID, Contacts.LOOKUP_KEY, Contacts.DISPLAY_NAME_PRIMARY, Contacts.STARRED),
                "${Contacts.HAS_PHONE_NUMBER}=1",
                null,
                "${Contacts.DISPLAY_NAME_PRIMARY} COLLATE LOCALIZED ASC"
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val o = origem[id]
                    saida.add(
                        Contato(
                            id = id,
                            lookup = c.getString(1) ?: "",
                            nome = c.getString(2) ?: "",
                            favorito = c.getInt(3) == 1,
                            origem = o?.first ?: Origem.APARELHO,
                            rotuloOrigem = o?.second ?: "Só no aparelho"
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
        try {
            android.accounts.AccountManager.get(ctx).getAccountsByType("com.google")
                .forEach { a -> conjunto.add(Conta(a.name, "com.google")) }
        } catch (e: Exception) {
            // sem permissão de contas: segue só com o que o provedor de contatos mostrou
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

    // ---- Backup na conta Google ----

    private val TIPOS_COPIA = setOf(
        StructuredName.CONTENT_ITEM_TYPE,
        Phone.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Nickname.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Website.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Event.CONTENT_ITEM_TYPE
    )

    /**
     * Copia contatos que não estão no Google para a [conta] (nome, telefones, e-mails, endereço,
     * empresa, notas...). Os originais continuam onde estão; o Android junta os repetidos na lista.
     * Depois o próprio Google sincroniza. Retorna quantos foram copiados.
     */
    fun copiarParaGoogle(ctx: Context, contatoIds: List<Long>, conta: Conta): Int {
        var copiados = 0
        for (cid in contatoIds) {
            try {
                val raws = ArrayList<Pair<Long, Int>>()
                ctx.contentResolver.query(
                    RawContacts.CONTENT_URI,
                    arrayOf(RawContacts._ID, RawContacts.STARRED, RawContacts.ACCOUNT_TYPE),
                    "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0",
                    arrayOf(cid.toString()), null
                )?.use { c ->
                    while (c.moveToNext()) {
                        if (c.getString(2) != conta.tipo) raws.add(c.getLong(0) to c.getInt(1))
                    }
                }
                for ((rawId, estrela) in raws) {
                    val ops = ArrayList<ContentProviderOperation>()
                    ops.add(
                        ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                            .withValue(RawContacts.ACCOUNT_TYPE, conta.tipo)
                            .withValue(RawContacts.ACCOUNT_NAME, conta.nome)
                            .withValue(RawContacts.STARRED, estrela)
                            .build()
                    )
                    var linhas = 0
                    ctx.contentResolver.query(
                        Data.CONTENT_URI, null,
                        "${Data.RAW_CONTACT_ID}=?", arrayOf(rawId.toString()), null
                    )?.use { c ->
                        val iMime = c.getColumnIndex(Data.MIMETYPE)
                        while (c.moveToNext()) {
                            val mime = c.getString(iMime) ?: continue
                            if (mime !in TIPOS_COPIA) continue
                            val b = ContentProviderOperation.newInsert(Data.CONTENT_URI)
                                .withValueBackReference(Data.RAW_CONTACT_ID, 0)
                                .withValue(Data.MIMETYPE, mime)
                            for (i in 1..13) {
                                val idx = c.getColumnIndex("data$i")
                                if (idx >= 0 && !c.isNull(idx)) b.withValue("data$i", c.getString(idx))
                            }
                            ops.add(b.build())
                            linhas++
                        }
                    }
                    if (linhas > 0) {
                        ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                        copiados++
                    }
                }
            } catch (e: Exception) {
                // segue para o próximo contato
            }
        }
        return copiados
    }

    /** Sincronização de contatos ligada (geral do aparelho + desta conta)? */
    fun sincLigada(conta: Conta): Boolean = try {
        ContentResolver.getMasterSyncAutomatically() &&
            ContentResolver.getSyncAutomatically(Account(conta.nome, conta.tipo), ContactsContract.AUTHORITY)
    } catch (e: Exception) {
        false
    }

    fun sincGeralLigada(): Boolean = try {
        ContentResolver.getMasterSyncAutomatically()
    } catch (e: Exception) {
        true
    }

    /** Liga a sincronização de contatos desta conta (a geral, se estiver desligada, é o usuário quem liga). */
    fun ativarSinc(conta: Conta) {
        try {
            ContentResolver.setSyncAutomatically(Account(conta.nome, conta.tipo), ContactsContract.AUTHORITY, true)
        } catch (e: Exception) {
        }
    }

    /** Pede ao Android para sincronizar agora; o envio ao Google acontece em segundo plano. */
    fun sincronizarAgora(conta: Conta) {
        try {
            val b = Bundle()
            b.putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
            b.putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
            ContentResolver.requestSync(Account(conta.nome, conta.tipo), ContactsContract.AUTHORITY, b)
        } catch (e: Exception) {
        }
    }

    fun excluir(ctx: Context, lookup: String): Boolean = try {
        val uri = Uri.withAppendedPath(Contacts.CONTENT_LOOKUP_URI, lookup)
        ctx.contentResolver.delete(uri, null, null) > 0
    } catch (e: Exception) {
        false
    }
}
