package com.willian.escudo.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.willian.escudo.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Calendar

/**
 * Update pelas Releases do GitHub. O endereço fica fixo aqui. Nada é baixado nem instalado sem o
 * usuário tocar em "Atualizar agora".
 *
 * Formato da tag: v<versionName>-<versionCode> (ex.: v1.36.0-70). Há versão nova quando o versionCode
 * da tag é maior que o do app instalado. O APK precisa ser assinado com a MESMA chave (app/escudo.jks).
 */
object Updater {
    const val REPO = "willianwrr1-oss/spam-ligacao"
    const val APK_NOME = "ChamadasPRO.apk"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"
    private const val ARQ = "update_prefs"

    data class Versao(
        val nome: String,
        val codigo: Int,
        val data: String,
        val notas: String,
        val apkUrl: String,
        val tamanho: Long
    )

    data class Estado(
        val versao: Versao? = null,
        val verificando: Boolean = false,
        val erro: String? = null,
        val ultimaVerificacao: Long = 0L,
        val ignorada: Int = 0,
        /** 0 = só quando eu pedir, 1 = ao abrir o app, 2 = uma vez por dia, 3 = uma vez por semana. */
        val frequencia: Int = 0,
        val hora: Int = 9,
        val baixando: Boolean = false,
        val progresso: Long = 0L,
        val total: Long = 0L,
        val erroInstalacao: String? = null,
        val aviso: String? = null
    )

    val estado = MutableStateFlow(Estado())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(ARQ, Context.MODE_PRIVATE)

    fun init(ctx: Context) {
        val p = prefs(ctx)
        var v: Versao? = null
        try {
            val j = p.getString("versao", null)
            if (j != null) {
                val o = JSONObject(j)
                v = Versao(
                    o.getString("nome"), o.getInt("codigo"), o.optString("data"), o.optString("notas"),
                    o.getString("apkUrl"), o.optLong("tamanho")
                )
            }
        } catch (e: Exception) {
        }
        estado.value = Estado(
            versao = v,
            ultimaVerificacao = p.getLong("ultima", 0L),
            ignorada = p.getInt("ignorada", 0),
            frequencia = p.getInt("frequencia", 0),
            hora = p.getInt("hora", 9)
        )
        limpar(ctx)
    }

    /**
     * Apaga o APK baixado (cache/update/). Só roda sem download em andamento. O Android não deixa apagar
     * durante a instalação, então a limpeza acontece na abertura seguinte do app (vale para instalação
     * concluída e para desistência).
     */
    fun limpar(ctx: Context) {
        if (estado.value.baixando) return
        try {
            File(ctx.applicationContext.cacheDir, "update").deleteRecursively()
        } catch (e: Exception) {
        }
    }

    fun temNova(e: Estado = estado.value): Boolean = e.versao != null && e.versao.codigo > BuildConfig.VERSION_CODE

    /** Selo no menu: há versão nova e ela não foi ignorada. */
    fun mostrarSelo(e: Estado = estado.value): Boolean = temNova(e) && e.versao!!.codigo != e.ignorada

    fun definirFrequencia(ctx: Context, f: Int) {
        prefs(ctx).edit().putInt("frequencia", f).apply()
        estado.update { it.copy(frequencia = f) }
    }

    fun definirHora(ctx: Context, h: Int) {
        prefs(ctx).edit().putInt("hora", h).apply()
        estado.update { it.copy(hora = h) }
    }

    fun ignorar(ctx: Context, codigo: Int) {
        prefs(ctx).edit().putInt("ignorada", codigo).apply()
        estado.update { it.copy(ignorada = codigo) }
    }

    fun voltarAAvisar(ctx: Context) = ignorar(ctx, 0)

    /** Chamado ao abrir o app/voltar ao primeiro plano: busca só se a frequência escolhida pedir. */
    fun verificarSeDevido(ctx: Context) {
        val e = estado.value
        if (e.verificando || e.baixando) return
        val agora = System.currentTimeMillis()
        val devido = when (e.frequencia) {
            1 -> agora - e.ultimaVerificacao > 5 * 60_000L
            2, 3 -> {
                // Última ocorrência do horário escolhido.
                val c = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, e.hora); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                if (c.timeInMillis > agora) c.add(Calendar.DAY_OF_YEAR, -1)
                val alvo = c.timeInMillis
                if (e.frequencia == 2) e.ultimaVerificacao < alvo
                else e.ultimaVerificacao < alvo - 6L * 86_400_000L
            }
            else -> false
        }
        if (devido) verificar(ctx)
    }

    fun verificar(ctx: Context) {
        if (estado.value.verificando) return
        val app = ctx.applicationContext
        estado.update { it.copy(verificando = true, erro = null, aviso = null) }
        scope.launch {
            try {
                val (codigo, corpo) = get(API)
                when {
                    codigo == 404 -> throw IOException("Ainda não há nenhuma versão publicada nas Releases do GitHub.")
                    codigo == 403 || codigo == 429 ->
                        throw IOException("O GitHub limitou as consultas por agora. Tente de novo em alguns minutos.")
                    codigo !in 200..299 -> throw IOException("O GitHub respondeu com erro $codigo.")
                }
                val v = ler(corpo)
                prefs(app).edit()
                    .putLong("ultima", System.currentTimeMillis())
                    .putString(
                        "versao",
                        JSONObject().put("nome", v.nome).put("codigo", v.codigo).put("data", v.data)
                            .put("notas", v.notas).put("apkUrl", v.apkUrl).put("tamanho", v.tamanho).toString()
                    )
                    .apply()
                estado.update {
                    it.copy(versao = v, verificando = false, erro = null, ultimaVerificacao = System.currentTimeMillis())
                }
            } catch (e: java.net.UnknownHostException) {
                estado.update { it.copy(verificando = false, erro = "Sem internet no momento.") }
            } catch (e: java.net.SocketTimeoutException) {
                estado.update { it.copy(verificando = false, erro = "A conexão demorou demais. Tente de novo.") }
            } catch (e: Exception) {
                estado.update { it.copy(verificando = false, erro = e.message ?: "Não consegui verificar.") }
            }
        }
    }

    private fun get(url: String): Pair<Int, String> {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "ChamadasPRO-Update")
            val codigo = c.responseCode
            val txt = (if (codigo in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            return codigo to txt
        } finally {
            c.disconnect()
        }
    }

    private fun ler(corpo: String): Versao {
        val o = JSONObject(corpo)
        val tag = o.optString("tag_name")
        val m = Regex("^v?(.+)-(\\d+)$").find(tag)
            ?: throw IOException("A última Release tem a tag \"$tag\", fora do formato v<versão>-<código>.")
        var apk: JSONObject? = null
        val assets = o.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val nome = a.optString("name")
                if (nome == APK_NOME) { apk = a; break }
                if (apk == null && nome.endsWith(".apk", ignoreCase = true)) apk = a
            }
        }
        if (apk == null) throw IOException("A Release ${m.groupValues[1]} não tem o arquivo APK anexado.")
        val data = o.optString("published_at").take(10).split("-").let {
            if (it.size == 3) "${it[2]}/${it[1]}/${it[0]}" else ""
        }
        val notas = o.optString("body").lines()
            .filterNot { it.trim().startsWith("versionCode:", ignoreCase = true) }
            .joinToString("\n").trim()
        return Versao(
            m.groupValues[1], m.groupValues[2].toInt(), data, notas,
            apk.getString("browser_download_url"), apk.optLong("size")
        )
    }

    /** Baixa o APK dentro do app e abre o instalador do Android. */
    fun atualizarAgora(ctx: Context) {
        val app = ctx.applicationContext
        val e = estado.value
        val v = e.versao ?: return
        if (e.baixando) return
        if (!app.packageManager.canRequestPackageInstalls()) {
            estado.update {
                it.copy(
                    erroInstalacao = null,
                    aviso = "Ative \"Permitir desta fonte\" para o Chamadas PRO na tela que vai abrir, volte aqui e toque em Atualizar agora de novo."
                )
            }
            try {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + app.packageName))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (ex: Exception) {
            }
            return
        }
        estado.update { it.copy(baixando = true, progresso = 0L, total = v.tamanho, erroInstalacao = null, aviso = null) }
        scope.launch {
            try {
                val f = baixar(app, v)
                try {
                    conferir(app, f, v)
                } catch (ex: Exception) {
                    f.delete()
                    throw ex
                }
                estado.update { it.copy(baixando = false) }
                val uri = FileProvider.getUriForFile(app, app.packageName + ".updates", f)
                app.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (ex: Exception) {
                estado.update {
                    it.copy(baixando = false, erroInstalacao = ex.message ?: ex.javaClass.simpleName)
                }
            }
        }
    }

    private fun baixar(app: Context, v: Versao): File {
        val dir = File(app.cacheDir, "update").apply { deleteRecursively(); mkdirs() }
        val parcial = File(dir, "$APK_NOME.part")
        var url = v.apkUrl
        var c: HttpURLConnection? = null
        // O GitHub redireciona para outro domínio: segue manualmente, só por https.
        for (i in 0 until 6) {
            if (!url.startsWith("https://")) throw IOException("Endereço de download não seguro (só https é aceito).")
            val x = URL(url).openConnection() as HttpURLConnection
            x.instanceFollowRedirects = false
            x.connectTimeout = 20_000
            x.readTimeout = 30_000
            x.setRequestProperty("User-Agent", "ChamadasPRO-Update")
            val codigo = x.responseCode
            if (codigo in 300..399 && codigo != 304) {
                val destino = x.getHeaderField("Location") ?: throw IOException("Redirecionamento sem destino.")
                x.disconnect()
                url = URL(URL(url), destino).toString()
                continue
            }
            if (codigo !in 200..299) {
                x.disconnect()
                throw IOException("O download respondeu com erro $codigo.")
            }
            c = x
            break
        }
        if (c == null) throw IOException("Redirecionamentos demais ao baixar.")
        try {
            val total = c.contentLengthLong.takeIf { it > 0 } ?: v.tamanho
            estado.update { it.copy(total = total) }
            var feito = 0L
            var ultimo = 0L
            c.inputStream.use { entrada ->
                parcial.outputStream().use { saida ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        feito += n
                        val agora = System.currentTimeMillis()
                        if (agora - ultimo > 250) {
                            ultimo = agora
                            estado.update { it.copy(progresso = feito) }
                        }
                    }
                }
            }
            estado.update { it.copy(progresso = feito) }
            if (total > 0 && feito != total) throw IOException("Download incompleto ($feito de $total bytes).")
        } finally {
            c.disconnect()
        }
        val pronto = File(dir, APK_NOME)
        if (!parcial.renameTo(pronto)) throw IOException("Não consegui salvar o arquivo baixado.")
        return pronto
    }

    /** Confere tamanho, pacote, versão e assinatura antes de chamar o instalador. */
    @Suppress("DEPRECATION")
    private fun conferir(app: Context, f: File, v: Versao) {
        if (f.length() < 1_000_000L) throw IOException("O arquivo baixado é pequeno demais para ser o aplicativo.")
        val pm = app.packageManager
        val novo = pm.getPackageArchiveInfo(f.path, PackageManager.GET_SIGNING_CERTIFICATES)
            ?: throw IOException("O arquivo baixado não é um APK válido.")
        if (novo.packageName != app.packageName) {
            throw IOException("O APK é de outro aplicativo (${novo.packageName}).")
        }
        if (novo.longVersionCode <= BuildConfig.VERSION_CODE) {
            throw IOException("O APK baixado (código ${novo.longVersionCode}) não é mais novo que o instalado (${BuildConfig.VERSION_CODE}).")
        }
        val atual = pm.getPackageInfo(app.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val a = assinaturas(atual.signingInfo?.apkContentsSigners)
        val n = assinaturas(novo.signingInfo?.apkContentsSigners)
        if (a.isNotEmpty() && n.isNotEmpty() && a != n) {
            throw IOException("A assinatura do APK é diferente da do app instalado, e o Android recusaria a atualização. É preciso usar sempre a mesma chave (app/escudo.jks).")
        }
    }

    private fun assinaturas(s: Array<android.content.pm.Signature>?): Set<String> {
        if (s == null) return emptySet()
        return s.map { sig ->
            MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }
}
