package com.financasalice.app

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Onde os dados ficam guardados. No app: arquivo no celular. Nos testes: memória. */
interface Armazenamento {
    fun ler(): String?

    /** Erro (celular sem espaço, por exemplo): o que já estava gravado continua inteiro. */
    fun gravar(texto: String)

    /** Na última leitura havia dados, mas nenhum arquivo abriu (os originais ficam em [ilegiveis]). */
    val perdeu: Boolean get() = false

    /** Arquivos que o app não conseguiu abrir, do mais novo para o mais antigo. Nunca são apagados sozinhos. */
    fun ilegiveis(): List<String> = emptyList()
    fun descartarIlegiveis() {}

    /** Os dados de antes da última troca (restaurar backup), para dar para voltar atrás. */
    fun guardar(texto: String) {}
    fun guardado(): String? = null
    fun guardadoEm(): LocalDate? = null

    /** Cópias automáticas: como os dados estavam no começo de cada dia de uso. */
    fun copias(): List<LocalDate> = emptyList()
    fun copia(dia: LocalDate): String? = null

    /** Apaga as cópias de segurança (usado no "Apagar tudo"). */
    fun apagarCopias() {}
}

/**
 * Arquivo interno do app (só o app lê). Grava num temporário e só depois troca, para nunca corromper;
 * o anterior vira a cópia.
 */
class ArmazenamentoArquivo(private val pasta: File, private val hoje: () -> LocalDate = { LocalDate.now() }) : Armazenamento {
    private val arquivo get() = File(pasta, "dados.json")
    private val copia get() = File(pasta, "dados.anterior.json")
    private val temporario get() = File(pasta, "dados.tmp")
    private val antes get() = File(pasta, "dados.antes-de-restaurar.json")

    override var perdeu = false
        private set

    override fun ler(): String? {
        perdeu = false
        // O celular desligou no meio da troca de arquivos: o temporário já está completo
        if (!arquivo.exists() && temporario.exists() && lido(temporario) != null) temporario.renameTo(arquivo)
        val hora = System.currentTimeMillis()
        for (f in listOf(arquivo, copia)) {
            if (!f.exists()) continue
            lido(f)?.let { perdeu = false; return it }
            // Não abriu: sai do caminho, para a próxima gravação não passar por cima dele
            f.renameTo(File(pasta, "$ILEGIVEL$hora-${f.name}"))
            perdeu = true
        }
        return null
    }

    /** Lê sem mexer em nada: um arquivo que não abre continua no lugar, para o app avisar quando for aberto. */
    fun espiar(): Dados? = listOf(arquivo, copia).firstNotNullOfOrNull { f -> runCatching { Json.ler(f.readText()) }.getOrNull() }

    private fun lido(f: File): String? = runCatching { f.readText().also { Json.ler(it) } }.getOrNull()

    @Synchronized
    override fun gravar(texto: String) {
        escrever(temporario, texto)
        guardarCopiaDoDia()
        if (arquivo.exists()) arquivo.renameTo(copia)
        if (!temporario.renameTo(arquivo)) throw IOException("Não foi possível trocar o arquivo de dados")
    }

    /** Primeira mudança do dia: guarda como estava antes dela. Falhar aqui não impede de salvar. */
    private fun guardarCopiaDoDia() {
        val doDia = arquivoDoDia(hoje())
        if (doDia.exists() || !arquivo.exists()) return
        runCatching {
            val novo = File(pasta, "dados.dia.tmp")
            escrever(novo, arquivo.readText())
            novo.renameTo(doDia)
            copias().drop(MAXIMO_DE_COPIAS).forEach { arquivoDoDia(it).delete() }
        }
    }
    private fun arquivoDoDia(dia: LocalDate) = File(pasta, "$DIA$dia.json")
    override fun copias() = pasta.list().orEmpty().filter { it.startsWith(DIA) && it.endsWith(".json") }
        .mapNotNull { n -> runCatching { LocalDate.parse(n.removePrefix(DIA).removeSuffix(".json")) }.getOrNull() }.sortedDescending()
    override fun copia(dia: LocalDate) = arquivoDoDia(dia).takeIf { it.exists() }?.let(::lido)

    /** Só termina quando está mesmo no disco. Falhou: não deixa arquivo pela metade. */
    private fun escrever(f: File, texto: String) = try {
        FileOutputStream(f).use { it.write(texto.toByteArray()); it.fd.sync() }
    } catch (e: IOException) {
        f.delete()
        throw e
    }

    private fun arquivosIlegiveis() = pasta.listFiles { f -> f.name.startsWith(ILEGIVEL) }.orEmpty()
        .sortedWith(compareByDescending<File> { it.name.removePrefix(ILEGIVEL).substringBefore("-") }.thenBy { it.name.length })

    override fun ilegiveis() = arquivosIlegiveis().mapNotNull { f -> runCatching { f.readText() }.getOrNull() }
    override fun descartarIlegiveis() = arquivosIlegiveis().forEach { it.delete() }

    override fun guardar(texto: String) {
        val novo = File(pasta, "dados.guardar.tmp")
        escrever(novo, texto)
        if (!novo.renameTo(antes)) throw IOException("Não foi possível guardar os dados atuais")
    }
    override fun guardado() = antes.takeIf { it.exists() }?.let(::lido)
    override fun guardadoEm(): LocalDate? =
        antes.takeIf { it.exists() }?.let { Instant.ofEpochMilli(it.lastModified()).atZone(ZoneId.systemDefault()).toLocalDate() }

    override fun apagarCopias() { copia.delete(); antes.delete(); copias().forEach { arquivoDoDia(it).delete() }; descartarIlegiveis() }

    private companion object {
        const val ILEGIVEL = "ilegivel-"
        const val DIA = "copia-"
        const val MAXIMO_DE_COPIAS = 10
    }
}

class ArmazenamentoMemoria(var texto: String? = null) : Armazenamento {
    private var antes: String? = null
    override fun ler() = texto
    override fun gravar(texto: String) { this.texto = texto }
    override fun guardar(texto: String) { antes = texto }
    override fun guardado() = antes
    override fun guardadoEm(): LocalDate? = antes?.let { LocalDate.now() }
    override fun apagarCopias() { antes = null }
}
