package com.financasalice.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

/** Onde os dados ficam guardados. No app: arquivo no celular. Nos testes: memória. */
interface Armazenamento {
    fun ler(): String?
    fun gravar(texto: String)
}

/** Arquivo interno do app (só o app lê). Grava num temporário e troca, para nunca corromper. */
class ArmazenamentoArquivo(private val pasta: File) : Armazenamento {
    private val arquivo get() = File(pasta, "dados.json")
    private val copia get() = File(pasta, "dados.anterior.json")

    override fun ler(): String? = listOf(arquivo, copia).firstNotNullOfOrNull { f ->
        f.takeIf { it.exists() }?.readText()?.takeIf { t -> runCatching { Json.ler(t) }.isSuccess }
    }

    @Synchronized
    override fun gravar(texto: String) {
        val tmp = File(pasta, "dados.tmp")
        tmp.writeText(texto)
        if (arquivo.exists()) arquivo.copyTo(copia, overwrite = true)
        if (!tmp.renameTo(arquivo)) { arquivo.writeText(texto); tmp.delete() }
    }
}

class ArmazenamentoMemoria(var texto: String? = null) : Armazenamento {
    override fun ler() = texto
    override fun gravar(texto: String) { this.texto = texto }
}

/** Todos os dados do app, em memória (a tela se redesenha sozinha) e gravados a cada mudança. */
class Repositorio(private val armazenamento: Armazenamento, private val hoje: () -> LocalDate = { LocalDate.now() }) {
    var dados by mutableStateOf(armazenamento.ler()?.let { runCatching { Json.ler(it) }.getOrNull() } ?: Dados.inicial())
        private set

    init {
        garantirFixas(YearMonth.from(hoje()))
    }

    private fun mudar(f: (Dados) -> Dados) {
        dados = f(dados)
        armazenamento.gravar(Json.escrever(dados))
    }

    private fun Dados.comId(): Pair<Long, Dados> = proximoId to copy(proximoId = proximoId + 1)

    /** Lança as contas fixas até [mes] (não passa de um ano à frente). */
    fun garantirFixas(mes: YearMonth) {
        val limite = YearMonth.from(hoje()).plusMonths(12)
        val ate = if (mes.isAfter(limite)) limite else maxOf(mes, YearMonth.from(hoje()))
        val novo = Calculos.gerarFixas(dados, ate)
        if (novo !== dados) mudar { novo }
    }

    // ---------------- Lançamentos ----------------

    /** Novo lançamento. Despesa no cartão com [parcelas] > 1 vira uma parcela por mês. */
    fun adicionar(l: Lancamento, parcelas: Int = 1) = mudar { d ->
        val novos = Calculos.parcelar(l, parcelas, d.proximoId)
        d.copy(lancamentos = d.lancamentos + novos, proximoId = d.proximoId + novos.size)
    }

    /** Lançamento que se repete todo mês: vira conta fixa, e este é o primeiro mês dela. */
    fun adicionarRecorrente(l: Lancamento) = mudar { d ->
        val fixaId = d.proximoId
        val mes = YearMonth.from(l.data)
        val fixa = ContaFixa(
            id = fixaId, descricao = l.descricao, valor = l.valor, dia = l.data.dayOfMonth,
            despesa = l.tipo == Tipo.DESPESA, categoriaId = l.categoriaId, contaId = l.contaId,
            inicio = mes, geradoAte = mes,
        )
        d.copy(
            fixas = d.fixas + fixa,
            lancamentos = d.lancamentos + l.copy(id = fixaId + 1, fixaId = fixaId),
            proximoId = fixaId + 2,
        )
    }.also { garantirFixas(YearMonth.from(hoje())) }

    fun salvar(l: Lancamento) = mudar { d -> d.copy(lancamentos = d.lancamentos.map { if (it.id == l.id) l else it }) }

    fun excluir(l: Lancamento, todasAsParcelas: Boolean = false) = mudar { d ->
        d.copy(lancamentos = d.lancamentos.filterNot { it.id == l.id || (todasAsParcelas && l.grupo != null && it.grupo == l.grupo) })
    }

    fun marcarPago(l: Lancamento, pago: Boolean) = salvar(l.copy(pago = pago))

    fun pagarFatura(cartao: Cartao, mes: YearMonth, valor: Centavos, contaId: Long, data: LocalDate) = mudar { d ->
        val (id, d2) = d.comId()
        d2.copy(
            lancamentos = d2.lancamentos + Lancamento(
                id = id, tipo = Tipo.PAGAMENTO_FATURA, valor = valor,
                descricao = "Fatura ${cartao.nome} ${Formato.mesCurto(mes)}", data = data,
                contaId = contaId, cartaoId = cartao.id, faturaRef = mes,
            ),
        )
    }

    // ---------------- Cadastros ----------------

    fun salvarConta(c: Conta) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(contas = d2.contas + c.copy(id = id)) }
        else d.copy(contas = d.contas.map { if (it.id == c.id) c else it })
    }

    /** Só dá para apagar conta sem lançamentos; com lançamentos, ela é arquivada. */
    fun excluirConta(c: Conta) = mudar { d ->
        val usada = d.lancamentos.any { it.contaId == c.id || it.contaDestinoId == c.id }
        if (usada) d.copy(contas = d.contas.map { if (it.id == c.id) it.copy(arquivada = true) else it })
        else d.copy(contas = d.contas.filterNot { it.id == c.id })
    }

    fun salvarCartao(c: Cartao) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(cartoes = d2.cartoes + c.copy(id = id)) }
        else d.copy(cartoes = d.cartoes.map { if (it.id == c.id) c else it })
    }

    fun excluirCartao(c: Cartao) = mudar { d ->
        val usado = d.lancamentos.any { it.cartaoId == c.id }
        if (usado) d.copy(cartoes = d.cartoes.map { if (it.id == c.id) it.copy(arquivado = true) else it })
        else d.copy(cartoes = d.cartoes.filterNot { it.id == c.id })
    }

    fun salvarCategoria(c: Categoria) = mudar { d ->
        if (c.id == 0L) d.comId().let { (id, d2) -> d2.copy(categorias = d2.categorias + c.copy(id = id)) }
        else d.copy(categorias = d.categorias.map { if (it.id == c.id) c else it })
    }

    /** Lançamentos da categoria apagada ficam sem categoria ("Sem categoria"). */
    fun excluirCategoria(c: Categoria) = mudar { d ->
        d.copy(
            categorias = d.categorias.filterNot { it.id == c.id },
            lancamentos = d.lancamentos.map { if (it.categoriaId == c.id) it.copy(categoriaId = null) else it },
            fixas = d.fixas.map { if (it.categoriaId == c.id) it.copy(categoriaId = null) else it },
            orcamentos = d.orcamentos.filterNot { it.categoriaId == c.id },
            avisos = d.avisos.filterNot { it.categoriaId == c.id },
        )
    }

    fun salvarFixa(f: ContaFixa) {
        mudar { d ->
            if (f.id == 0L) d.comId().let { (id, d2) -> d2.copy(fixas = d2.fixas + f.copy(id = id)) }
            else d.copy(fixas = d.fixas.map { if (it.id == f.id) f.copy(geradoAte = it.geradoAte) else it })
        }
        garantirFixas(YearMonth.from(hoje()))
    }

    /** Apaga a conta fixa e os lançamentos dela que ainda não foram pagos. */
    fun excluirFixa(f: ContaFixa) = mudar { d ->
        d.copy(
            fixas = d.fixas.filterNot { it.id == f.id },
            lancamentos = d.lancamentos.filterNot { it.fixaId == f.id && !it.pago },
        )
    }

    fun salvarMeta(m: Meta) = mudar { d ->
        if (m.id == 0L) d.comId().let { (id, d2) -> d2.copy(metas = d2.metas + m.copy(id = id)) }
        else d.copy(metas = d.metas.map { if (it.id == m.id) m else it })
    }

    fun excluirMeta(m: Meta) = mudar { d -> d.copy(metas = d.metas.filterNot { it.id == m.id }) }

    fun salvarOrcamento(categoriaId: Long, limite: Centavos) = mudar { d ->
        val resto = d.orcamentos.filterNot { it.categoriaId == categoriaId }
        d.copy(orcamentos = if (limite > 0) resto + Orcamento(categoriaId, limite) else resto)
    }

    fun salvarAviso(a: AvisoGato) = mudar { d -> d.copy(avisos = d.avisos.filterNot { it.categoriaId == a.categoriaId } + a) }

    /** Acrescenta as broncas padrão que faltam (sem mexer nas que já existem). */
    fun completarAvisosPadrao() {
        val novo = dados.comAvisosPadrao()
        if (novo != dados) mudar { novo }
    }

    fun excluirAviso(categoriaId: Long) = mudar { d -> d.copy(avisos = d.avisos.filterNot { it.categoriaId == categoriaId }) }

    /** Troca [antiga] pela [nova] (ou só acrescenta, se não havia). */
    fun salvarComparacao(antiga: Comparacao?, nova: Comparacao) = mudar { d -> d.copy(comparacoes = d.comparacoes.filterNot { it == antiga || it.nome == nova.nome } + nova) }

    fun excluirComparacao(c: Comparacao) = mudar { d -> d.copy(comparacoes = d.comparacoes - c) }

    // ---------------- Backup ----------------

    fun exportar(): String = Json.escrever(dados)

    /** Troca tudo pelos dados do backup. Erro (arquivo errado) não mexe em nada. */
    fun importar(texto: String) {
        val novo = Json.ler(texto)
        mudar { novo }
        garantirFixas(YearMonth.from(hoje()))
    }

    fun apagarTudo() = mudar { Dados.inicial() }

    /** Planilha (CSV, abre no Excel/Sheets) com todos os lançamentos. */
    fun planilha(): String {
        val d = dados
        val linhas = d.lancamentos.sortedBy { it.data }.map { l ->
            listOf(
                Formato.data(l.data), l.tipo.rotulo, l.descricao, d.categoria(l.categoriaId)?.nome.orEmpty(),
                d.conta(l.contaId)?.nome ?: d.cartao(l.cartaoId)?.nome.orEmpty(), d.conta(l.contaDestinoId)?.nome.orEmpty(),
                Formato.numero(l.valor), if (l.pago) "Sim" else "Não",
                if (l.parcelas > 1) "${l.parcela}/${l.parcelas}" else "", if (l.evitavel) "Sim" else "",
            ).joinToString(";") { "\"" + it.replace("\"", "\"\"") + "\"" }
        }
        return "\uFEFF" + (listOf("Data;Tipo;Descrição;Categoria;Conta/Cartão;Conta destino;Valor;Pago;Parcela;Evitável") + linhas).joinToString("\r\n")
    }

    companion object {
        @Volatile private var instancia: Repositorio? = null
        fun doApp(ctx: Context): Repositorio = instancia ?: synchronized(this) {
            instancia ?: Repositorio(ArmazenamentoArquivo(ctx.applicationContext.filesDir)).also { instancia = it }
        }
        internal fun usarNosTestes(r: Repositorio) { instancia = r }
    }
}
