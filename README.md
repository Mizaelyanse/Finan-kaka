# Finanças Digital

App Android de controle de gastos da casa. Criado por **BLVCK BLOC**.

- Sem login: abre direto no app.
- Dados guardados **só no celular** (com backup em arquivo e backup automático do Android).
- Fundo cinza clarinho, cards e barras brancos, verde só nos botões. Modo noturno (sol e lua em Mais opções).

## Instalar

Baixe o `financas-digital.apk` na versão mais nova em **Releases** e instale no celular
(libere "instalar apps desta fonte" quando o Android pedir). As próximas versões o próprio
app avisa e instala por cima, sem perder os dados.

## O que tem

- **Principal**: saldo atual em contas (com olho para esconder), receitas e despesas do mês,
  previsto para o fim do mês, contas, cartões, contas a pagar, despesas por categoria e últimas transações.
- **Botão +**: receita, despesa, despesa no cartão (parcelada ou não) e transferência.
- **Transações**: mês a mês, por dia, com busca, filtros (receitas, despesas, cartão, a pagar) e filtro pela cor da categoria.
- **Planejamento**: limite de gasto por categoria e gráfico dos últimos 6 meses.
- **Mais → Gerenciar**: contas, cartões (fatura, pagamento, limite), metas, categorias, contas fixas
  (lançadas sozinhas todo mês), backup/restaurar e planilha (CSV para Excel).
- **Mais → Acompanhar**: gráficos por categoria, gastos evitáveis, balanço mensal (12 meses) e calendário.
- **Gastos evitáveis**: reconhece iFood, Uber, Shopee... pela descrição, aprende com o que for marcado e compara com coisas reais.

## Telas

| | | |
|---|---|---|
| <img src="docs/prints/03_principal.png" width="250"> | <img src="docs/prints/04_menu_mais.png" width="250"> | <img src="docs/prints/06_transacoes.png" width="250"> |
| <img src="docs/prints/07_planejamento.png" width="250"> | <img src="docs/prints/08_mais_gerenciar.png" width="250"> | <img src="docs/prints/10_graficos.png" width="250"> |
| <img src="docs/prints/11_calendario.png" width="250"> | <img src="docs/prints/12_metas.png" width="250"> | <img src="docs/prints/13_fatura.png" width="250"> |

## Desenvolvimento

Kotlin + Jetpack Compose. Cada push no GitHub roda os testes e gera o APK (aba Actions);
no ramo `main` também publica a versão em Releases.

```
gradle testDebugUnitTest assembleDebug
# prints das telas (sem emulador):
gradle testDebugUnitTest -Dprints=/pasta/prints --tests "*PrintsTest*"
```
