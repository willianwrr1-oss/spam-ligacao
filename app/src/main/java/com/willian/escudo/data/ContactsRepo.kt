package com.willian.escudo.data

import android.accounts.Account
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.os.Bundle
import android.net.Uri
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Nickname
import android.provider.ContactsContract.CommonDataKinds.Note
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website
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
        // Tenta o número como veio e, se não achar, a forma nacional e com 0 na frente
        // (contatos salvos como 035999462921, com o 0 da operadora).
        val nac = com.willian.escudo.engine.PhoneUtil.parse(numero).national
        val variantes = listOf(numero, nac, if (nac.isNotEmpty()) "0$nac" else "").filter { it.isNotBlank() }.distinct()
        for (v in variantes) {
            val n = try {
                val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(v))
                ctx.contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            } catch (e: Exception) {
                null
            }
            if (n != null) return n
        }
        return null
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

    // ---- Edição completa dentro do app ----

    /** Valor com tipo (celular, casa, trabalho...) e rótulo próprio quando o tipo é 0 (personalizado). */
    data class Rotulado(val valor: String, val tipo: Int, val rotulo: String = "")

    data class ContatoCompleto(
        val contatoId: Long,
        val lookup: String,
        val rawId: Long,
        val conta: String,
        val outrosCadastros: Int,
        val prefixo: String,
        val nome: String,
        val meio: String,
        val sobrenome: String,
        val sufixo: String,
        val apelido: String,
        val empresa: String,
        val cargo: String,
        val nota: String,
        val aniversario: String,
        val telefones: List<Rotulado>,
        val emails: List<Rotulado>,
        val enderecos: List<Rotulado>,
        val sites: List<Rotulado>,
        val favorito: Boolean,
        val toque: String?,
        val idsGerenciados: List<Long>
    )

    private val MENSAGEIROS = listOf(
        "whatsapp", "telegram", "signal", "viber", "facebook", "instagram",
        "twitter", "linkedin", "skype", "messenger"
    )

    private fun dataParaTela(s: String): String {
        val a = Regex("""^(\d{4})-(\d{2})-(\d{2})""").find(s)
        if (a != null) return "${a.groupValues[3]}/${a.groupValues[2]}/${a.groupValues[1]}"
        val b = Regex("""^--(\d{2})-(\d{2})""").find(s)
        if (b != null) return "${b.groupValues[2]}/${b.groupValues[1]}"
        return s
    }

    private fun dataParaBanco(s: String): String? {
        val t = s.trim()
        val a = Regex("""^(\d{1,2})/(\d{1,2})/(\d{4})""" + "$").find(t)
        if (a != null) {
            val d = a.groupValues[1].toInt()
            val m = a.groupValues[2].toInt()
            val y = a.groupValues[3].toInt()
            if (m !in 1..12 || d !in 1..31) return null
            return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d)
        }
        val b = Regex("""^(\d{1,2})/(\d{1,2})""" + "$").find(t)
        if (b != null) {
            val d = b.groupValues[1].toInt()
            val m = b.groupValues[2].toInt()
            if (m !in 1..12 || d !in 1..31) return null
            return String.format(java.util.Locale.US, "--%02d-%02d", m, d)
        }
        return null
    }

    fun dataValida(s: String): Boolean = dataParaBanco(s) != null

    /**
     * Lê o cadastro completo de um contato. Se houver vários cadastros unidos (ex.: aparelho + Google),
     * edita o do Google; senão o do aparelho; ignora contas de mensageiros (somente leitura).
     * Retorna null se não houver cadastro editável.
     */
    fun carregar(ctx: Context, contatoId: Long): ContatoCompleto? {
        try {
            data class Raw(val id: Long, val tipo: String?, val nome: String?)
            val raws = ArrayList<Raw>()
            ctx.contentResolver.query(
                RawContacts.CONTENT_URI,
                arrayOf(RawContacts._ID, RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME),
                "${RawContacts.CONTACT_ID}=? AND ${RawContacts.DELETED}=0",
                arrayOf(contatoId.toString()), null
            )?.use { c ->
                while (c.moveToNext()) raws.add(Raw(c.getLong(0), c.getString(1), c.getString(2)))
            }
            val editaveis = raws.filter { r ->
                val t = (r.tipo ?: "").lowercase()
                MENSAGEIROS.none { t.contains(it) }
            }
            val raw = editaveis.firstOrNull { classificar(it.tipo) == Origem.GOOGLE }
                ?: editaveis.firstOrNull { classificar(it.tipo) == Origem.APARELHO }
                ?: editaveis.firstOrNull()
                ?: return null
            val conta = when (classificar(raw.tipo)) {
                Origem.GOOGLE -> "Google · ${raw.nome ?: ""}"
                Origem.APARELHO -> "Só neste aparelho"
                Origem.SIM -> "Chip (SIM)"
                Origem.OUTRA -> raw.nome ?: raw.tipo ?: "Outra conta"
            }

            var prefixo = ""; var nome = ""; var meio = ""; var sobrenome = ""; var sufixo = ""
            var apelido = ""; var empresa = ""; var cargo = ""; var aniversario = ""
            val notas = ArrayList<String>()
            val telefones = ArrayList<Rotulado>()
            val emails = ArrayList<Rotulado>()
            val enderecos = ArrayList<Rotulado>()
            val sites = ArrayList<Rotulado>()
            val ids = ArrayList<Long>()
            var temNome = false; var temOrg = false; var temApelido = false; var temNiver = false
            var temNota = false

            ctx.contentResolver.query(
                Data.CONTENT_URI,
                arrayOf(Data._ID, Data.MIMETYPE, Data.DATA1, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA5, Data.DATA6),
                "${Data.RAW_CONTACT_ID}=?",
                arrayOf(raw.id.toString()), null
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val mime = c.getString(1) ?: continue
                    val d1 = c.getString(2) ?: ""
                    val d2 = c.getString(3) ?: ""
                    val d3 = c.getString(4) ?: ""
                    val d4 = c.getString(5) ?: ""
                    val d5 = c.getString(6) ?: ""
                    val d6 = c.getString(7) ?: ""
                    val tipo = d2.toIntOrNull() ?: 7
                    when (mime) {
                        StructuredName.CONTENT_ITEM_TYPE -> if (!temNome) {
                            temNome = true
                            ids.add(id)
                            nome = d2; sobrenome = d3; prefixo = d4; meio = d5; sufixo = d6
                            if (nome.isBlank() && sobrenome.isBlank()) nome = d1
                        }
                        Phone.CONTENT_ITEM_TYPE -> if (d1.isNotBlank()) {
                            ids.add(id); telefones.add(Rotulado(d1, tipo, d3))
                        }
                        Email.CONTENT_ITEM_TYPE -> if (d1.isNotBlank()) {
                            ids.add(id); emails.add(Rotulado(d1, tipo, d3))
                        }
                        StructuredPostal.CONTENT_ITEM_TYPE -> if (d1.isNotBlank()) {
                            ids.add(id); enderecos.add(Rotulado(d1, tipo, d3))
                        }
                        Website.CONTENT_ITEM_TYPE -> if (d1.isNotBlank()) {
                            ids.add(id); sites.add(Rotulado(d1, tipo, ""))
                        }
                        Organization.CONTENT_ITEM_TYPE -> if (!temOrg) {
                            temOrg = true; ids.add(id); empresa = d1; cargo = d4
                        }
                        Nickname.CONTENT_ITEM_TYPE -> if (!temApelido) {
                            temApelido = true; ids.add(id); apelido = d1
                        }
                        Note.CONTENT_ITEM_TYPE -> if (!temNota) {
                            temNota = true; ids.add(id); notas.add(d1)
                        }
                        Event.CONTENT_ITEM_TYPE -> if (!temNiver && tipo == Event.TYPE_BIRTHDAY) {
                            temNiver = true; ids.add(id); aniversario = dataParaTela(d1)
                        }
                    }
                }
            }

            var favorito = false
            var toque: String? = null
            var lookup = ""
            ctx.contentResolver.query(
                Contacts.CONTENT_URI,
                arrayOf(Contacts.STARRED, Contacts.CUSTOM_RINGTONE, Contacts.LOOKUP_KEY),
                "${Contacts._ID}=?", arrayOf(contatoId.toString()), null
            )?.use { c ->
                if (c.moveToFirst()) {
                    favorito = c.getInt(0) == 1
                    toque = c.getString(1)
                    lookup = c.getString(2) ?: ""
                }
            }

            return ContatoCompleto(
                contatoId = contatoId, lookup = lookup, rawId = raw.id, conta = conta,
                outrosCadastros = raws.size - 1,
                prefixo = prefixo, nome = nome, meio = meio, sobrenome = sobrenome, sufixo = sufixo,
                apelido = apelido, empresa = empresa, cargo = cargo, nota = notas.joinToString("\n"),
                aniversario = aniversario,
                telefones = telefones, emails = emails, enderecos = enderecos, sites = sites,
                favorito = favorito, toque = toque, idsGerenciados = ids
            )
        } catch (e: Exception) {
            return null
        }
    }

    /**
     * Grava as alterações no cadastro: apaga só as linhas que o editor mostrou e grava as novas
     * (foto, grupos e dados que o editor não mostra ficam como estão). Tudo em uma transação.
     */
    fun salvarCompleto(ctx: Context, orig: ContatoCompleto, e: ContatoCompleto): Boolean {
        return try {
            val ops = ArrayList<ContentProviderOperation>()
            if (orig.idsGerenciados.isNotEmpty()) {
                val lista = orig.idsGerenciados.joinToString(",")
                ops.add(
                    ContentProviderOperation.newDelete(Data.CONTENT_URI)
                        .withSelection(
                            "${Data._ID} IN ($lista) AND ${Data.RAW_CONTACT_ID}=?",
                            arrayOf(orig.rawId.toString())
                        )
                        .build()
                )
            }
            fun inserir(mime: String, valores: Map<String, Any?>) {
                val b = ContentProviderOperation.newInsert(Data.CONTENT_URI)
                    .withValue(Data.RAW_CONTACT_ID, orig.rawId)
                    .withValue(Data.MIMETYPE, mime)
                valores.forEach { (k, v) -> b.withValue(k, v) }
                ops.add(b.build())
            }
            fun vazioNulo(s: String): String? = s.trim().ifBlank { null }

            if (listOf(e.prefixo, e.nome, e.meio, e.sobrenome, e.sufixo).any { it.isNotBlank() }) {
                inserir(
                    StructuredName.CONTENT_ITEM_TYPE,
                    mapOf(
                        StructuredName.PREFIX to vazioNulo(e.prefixo),
                        StructuredName.GIVEN_NAME to vazioNulo(e.nome),
                        StructuredName.MIDDLE_NAME to vazioNulo(e.meio),
                        StructuredName.FAMILY_NAME to vazioNulo(e.sobrenome),
                        StructuredName.SUFFIX to vazioNulo(e.sufixo)
                    )
                )
            }
            if (e.empresa.isNotBlank() || e.cargo.isNotBlank()) {
                inserir(
                    Organization.CONTENT_ITEM_TYPE,
                    mapOf(
                        Organization.COMPANY to vazioNulo(e.empresa),
                        Organization.TITLE to vazioNulo(e.cargo),
                        Organization.TYPE to Organization.TYPE_WORK
                    )
                )
            }
            e.telefones.filter { it.valor.isNotBlank() }.forEach {
                inserir(
                    Phone.CONTENT_ITEM_TYPE,
                    mapOf(
                        Phone.NUMBER to it.valor.trim(), Phone.TYPE to it.tipo,
                        Phone.LABEL to (if (it.tipo == 0) vazioNulo(it.rotulo) else null)
                    )
                )
            }
            e.emails.filter { it.valor.isNotBlank() }.forEach {
                inserir(
                    Email.CONTENT_ITEM_TYPE,
                    mapOf(
                        Email.ADDRESS to it.valor.trim(), Email.TYPE to it.tipo,
                        Email.LABEL to (if (it.tipo == 0) vazioNulo(it.rotulo) else null)
                    )
                )
            }
            e.enderecos.filter { it.valor.isNotBlank() }.forEach {
                inserir(
                    StructuredPostal.CONTENT_ITEM_TYPE,
                    mapOf(
                        StructuredPostal.FORMATTED_ADDRESS to it.valor.trim(), StructuredPostal.TYPE to it.tipo,
                        StructuredPostal.LABEL to (if (it.tipo == 0) vazioNulo(it.rotulo) else null)
                    )
                )
            }
            e.sites.filter { it.valor.isNotBlank() }.forEach {
                inserir(Website.CONTENT_ITEM_TYPE, mapOf(Website.URL to it.valor.trim(), Website.TYPE to it.tipo))
            }
            if (e.apelido.isNotBlank()) {
                inserir(
                    Nickname.CONTENT_ITEM_TYPE,
                    mapOf(Nickname.NAME to e.apelido.trim(), Nickname.TYPE to Nickname.TYPE_DEFAULT)
                )
            }
            if (e.nota.isNotBlank()) {
                inserir(Note.CONTENT_ITEM_TYPE, mapOf(Note.NOTE to e.nota.trim()))
            }
            val niver = if (e.aniversario.isBlank()) null else dataParaBanco(e.aniversario)
            if (niver != null) {
                inserir(
                    Event.CONTENT_ITEM_TYPE,
                    mapOf(Event.START_DATE to niver, Event.TYPE to Event.TYPE_BIRTHDAY)
                )
            }
            ctx.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)

            try {
                val cv = ContentValues()
                cv.put(Contacts.STARRED, if (e.favorito) 1 else 0)
                if (e.toque == null) cv.putNull(Contacts.CUSTOM_RINGTONE) else cv.put(Contacts.CUSTOM_RINGTONE, e.toque)
                ctx.contentResolver.update(
                    Uri.withAppendedPath(Contacts.CONTENT_URI, orig.contatoId.toString()), cv, null, null
                )
            } catch (x: Exception) {
                // favorito e toque são extras; o cadastro já foi gravado
            }
            true
        } catch (x: Exception) {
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
