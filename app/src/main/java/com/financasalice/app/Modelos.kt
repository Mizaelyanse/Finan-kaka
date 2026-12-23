package com.financasalice.app

import java.time.LocalDate
import java.time.YearMonth

/** Valores sempre em centavos (Long): nada de erro de arredondamento com Double. */
typealias Centavos = Long

enum class Tipo(val rotulo: String) {
    RECEITA("Receita"),
    DESPESA("Despesa"),
    DESPESA_CARTAO("Despesa cartão"),
    TRANSFERENCIA("Transferência"),
    PAGAMENTO_FATURA("Pagamento de fatura"),
}

data class Conta(
    val id: Long,
    val nome: String,
    val saldoInicial: Centavos = 0,
    val arquivada: Boolean = false,
)

data class Cartao(
    val id: Long,
    val nome: String,
    val limite: Centavos,
    val diaFechamento: Int, // compras a partir deste dia vão para a fatura seguinte
    val diaVencimento: Int,
    val arquivado: Boolean = false,
)

data class Categoria(
    val id: Long,
    val nome: String,
    val despesa: Boolean, // false = categoria de receita
    val cor: Long, // ARGB
)

data class Lancamento(
    val id: Long,
    val tipo: Tipo,
    val valor: Centavos, // sempre positivo; o tipo diz se entra ou sai
    val descricao: String,
    val data: LocalDate,
    val categoriaId: Long? = null,
    val contaId: Long? = null, // origem (despesa, transferência, pagamento) ou destino (receita)
    val contaDestinoId: Long? = null, // só transferência
    val cartaoId: Long? = null, // despesa cartão e pagamento de fatura
    val pago: Boolean = true, // despesa/receita: já saiu/entrou da conta?
    val parcela: Int = 1,
    val parcelas: Int = 1,
    val grupo: Long? = null, // parcelas da mesma compra
    val fixaId: Long? = null, // gerado por uma conta fixa
    val faturaRef: YearMonth? = null, // pagamento de fatura: qual fatura (mês do vencimento)
    val observacao: String = "",
    val evitavel: Boolean = false, // dava para não ter gastado (ver Evitavel)
)

/** Conta fixa (aluguel, luz, salário...): o app cria o lançamento de cada mês sozinho. */
data class ContaFixa(
    val id: Long,
    val descricao: String,
    val valor: Centavos,
    val dia: Int,
    val despesa: Boolean,
    val categoriaId: Long?,
    val contaId: Long?,
    val inicio: YearMonth,
    val ativa: Boolean = true,
    val geradoAte: YearMonth? = null, // último mês já lançado (apagar um lançamento não faz ele voltar)
)

data class Meta(
    val id: Long,
    val nome: String,
    val alvo: Centavos,
    val guardado: Centavos = 0,
    val prazo: LocalDate? = null,
)

/** Bronca do gatinho: passou de [limite] na categoria no mês, aparece o pop-up. */
data class AvisoGato(val categoriaId: Long, val limite: Centavos, val ativo: Boolean = true)

/** Limite de gasto por categoria, todo mês. */
data class Orcamento(val categoriaId: Long, val limite: Centavos)

data class Dados(
    val contas: List<Conta> = emptyList(),
    val cartoes: List<Cartao> = emptyList(),
    val categorias: List<Categoria> = emptyList(),
    val lancamentos: List<Lancamento> = emptyList(),
    val fixas: List<ContaFixa> = emptyList(),
    val metas: List<Meta> = emptyList(),
    val orcamentos: List<Orcamento> = emptyList(),
    val avisos: List<AvisoGato> = emptyList(),
    val comparacoes: List<Comparacao> = emptyList(),
    val proximoId: Long = 1,
) {
    fun conta(id: Long?) = contas.firstOrNull { it.id == id }
    fun cartao(id: Long?) = cartoes.firstOrNull { it.id == id }
    fun categoria(id: Long?) = categorias.firstOrNull { it.id == id }

    /** Broncas padrão: comida acima de R$ 300, transporte acima de R$ 300 e assinaturas acima de R$ 100. */
    fun comAvisosPadrao(): Dados {
        val padrao = listOf("Alimentação" to 30_000L, "Transporte" to 30_000L, "Assinaturas" to 10_000L)
        val novos = padrao.mapNotNull { (nome, limite) ->
            val c = categorias.firstOrNull { it.despesa && it.nome == nome } ?: return@mapNotNull null
            if (avisos.any { it.categoriaId == c.id }) null else AvisoGato(c.id, limite)
        }
        return copy(avisos = avisos + novos)
    }

    companion object {
        /** Primeira abertura: contas e categorias prontas para usar. */
        fun inicial(): Dados {
            var id = 1L
            val contas = listOf(Conta(id++, "Carteira"), Conta(id++, "Banco"))
            val desp = listOf(
                "Moradia" to 0xFF8E8E93, "Mercado" to 0xFF6FA287, "Alimentação" to 0xFFC9A66B,
                "Transporte" to 0xFF6C8EBF, "Contas da casa" to 0xFFB07AA1, "Saúde" to 0xFFC96F6F,
                "Lazer" to 0xFF7FB3B3, "Educação" to 0xFF9C8FCF, "Compras" to 0xFFD08A5C,
                "Pets" to 0xFFA3A36B, "Assinaturas" to 0xFF5F7A8C, "Outros" to 0xFF5C5C61,
            )
            val rec = listOf(
                "Salário" to 0xFF6FA287, "Renda extra" to 0xFF7FB3B3, "Presente" to 0xFFC9A66B,
                "Rendimentos" to 0xFF6C8EBF, "Outros" to 0xFF5C5C61,
            )
            val categorias = desp.map { Categoria(id++, it.first, true, it.second) } +
                rec.map { Categoria(id++, it.first, false, it.second) }
            return Dados(contas = contas, categorias = categorias, comparacoes = Evitavel.comparacoesPadrao, proximoId = id).comAvisosPadrao()
        }
    }
}
