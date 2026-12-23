package com.financasalice.app

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Tudo que a Alice pode falar. Quem escolhe somos nós (o usuário não troca).
 * Regras: curtinha (até 72 letras) e sem repetir em outra lista; os testes conferem.
 */
object FrasesAlice {
    // ---------- Hora do dia ----------
    val madrugada = listOf(
        "Sério? Essas horas? Vou nem perguntar.",
        "Gastando até essa hora? Vai dormir!",
        "Nem o gatinho tá acordado. E olha que ele é gato.",
        "Compra de madrugada é arrependimento de manhã.",
        "Eu devia estar dormindo. Você também.",
        "Fecha o carrinho e abre o travesseiro.",
        "Insônia ou promoção relâmpago?",
        "O saldo não muda se você ficar olhando. Já testei.",
        "Shhh... tá todo mundo dormindo. Menos o seu cartão.",
        "Se for lanche da madrugada, eu quero um pedaço.",
    )
    val manha = listOf(
        "Bom dia! Já acordou gastando?",
        "Bom dia! O café de casa é de graça, viu?",
        "Bom dia! Hoje vai ser barato. Eu acredito.",
        "Acordou cedo! O dinheiro ainda tá dormindo.",
        "Bom dia! Escovou os dentes e anotou os gastos?",
        "Bom dia! Promessa do dia: só olhar a vitrine.",
    )
    val tarde = listOf(
        "Boa tarde! O almoço foi marmita ou foi facada?",
        "Boa tarde! Cafezinho todo dia vira cafezão no mês.",
        "Boa tarde! Tá quase na hora do lanche... o meu.",
        "Boa tarde! Passou alguma coisa no cartão que eu deva saber?",
        "Boa tarde! Metade do dia já foi. E o dinheiro?",
        "Boa tarde! Anota agora que depois você esquece.",
    )
    val noite = listOf(
        "Boa noite! Bora contar o estrago de hoje?",
        "Boa noite! Jantar em casa ou o motoboy já tá vindo?",
        "Boa noite! Anota tudo antes do soninho.",
        "Boa noite! Sobrou alguma coisa pra amanhã?",
        "Boa noite! Hora da historinha: era uma vez um salário...",
        "Boa noite! Hoje você foi bonzinho com o cartão?",
    )

    // ---------- Dia da semana ----------
    fun semana(dia: DayOfWeek): List<String> = when (dia) {
        DayOfWeek.MONDAY -> listOf(
            "Semana nova, gastos poucos, tá?",
            "Segunda-feira! Coragem. E economia.",
            "Segunda é dia de começar a dieta do cartão.",
            "Segundou. O fim de semana saiu caro?",
        )
        DayOfWeek.TUESDAY -> listOf(
            "Anotou tudo do fim de semana?",
            "Pizza numa terça? Eu vi, hein.",
            "Terça-feira: dia oficial de não gastar nada.",
            "Terça! Ainda dá tempo de salvar a semana.",
        )
        DayOfWeek.WEDNESDAY -> listOf(
            "Metade da semana! Segura o saldo.",
            "Quarta-feira: nem começo, nem fim, nem dinheiro.",
            "Quarta! Falta pouco pro fim de semana e muito pro salário.",
            "Meio da semana. Meio do dinheiro também?",
        )
        DayOfWeek.THURSDAY -> listOf(
            "O fim de semana tá chegando... e o iFood sabe.",
            "Quinta não é sexta. Guarda esse cartão.",
            "Quinta-feira! Quase lá. Não estraga agora.",
            "Quinta: o ensaio geral da gastança.",
        )
        DayOfWeek.FRIDAY -> listOf(
            "Sextou! Mas com juízo.",
            "Sextou! O cartão tá tremendo de medo.",
            "Sexta-feira! Leva dinheiro contado, tá?",
            "Sextou no bolso também? Não? Então calma.",
        )
        DayOfWeek.SATURDAY -> listOf(
            "Passeio bom é o que cabe no bolso.",
            "Sábado! Parquinho é de graça. Fica a dica.",
            "Sabadou! Vai no shopping só passear, né? Né?",
            "Sábado: dia de descansar... a carteira.",
        )
        DayOfWeek.SUNDAY -> listOf(
            "Domingo: descanso do cartão também!",
            "Domingo! Almoço na vovó: delícia e zero reais.",
            "Domingo de preguiça é o mais barato que tem.",
            "Domingou! Bora ver como foi a semana?",
        )
    }

    // ---------- Qualquer hora ----------
    val gerais = listOf(
        "Oi! Vim ver se você tá se comportando.",
        "Eu não sei ler ainda, mas sei que tem número demais aí.",
        "Precisa mesmo ou só quer? Pensa aí, eu espero.",
        "Dinheiro não dá em árvore. Eu procurei.",
        "Se eu guardar um real por dia, fico rica quando?",
        "O gatinho pediu aumento de sachê. Tem no orçamento?",
        "Era promoção ou você só achou bonito?",
        "Quem anota não chora. Chora menos.",
        "Você de novo? Já tava com saudade.",
        "Meu cofrinho tá mais cheio que o seu?",
        "Tô de olho em você. O gatinho também.",
        "Parcelar em 12 vezes não deixa mais barato, tá?",
        "Eu troco esse gasto aí por um abraço. De graça.",
        "Conselho de criança: tem brinquedo em casa já.",
        "Hoje eu tô boazinha. Aproveita e anota tudo.",
        "Cadê a notinha? Eu quero ver a notinha.",
        "Só um docinho não faz mal. Dez já é outra conversa.",
        "Pode gastar... elogio à vontade.",
    )

    // ---------- O que está acontecendo com o dinheiro ----------
    val semLancamento = listOf(
        "Ainda não anotou nada esse mês!",
        "Mês sem gasto nenhum? Conta outra.",
        "Tá tudo vazio aqui. Ou você não gastou ou tá me enrolando.",
        "Bora anotar o primeiro gasto? É só tocar no +.",
        "Mês novinho! Vamos estrear sem fazer besteira.",
    )
    val sumiu = listOf(
        "Sumiu, hein? Não gastou nada ou esqueceu de mim?",
        "Quanto tempo! Tem gasto escondido aí, eu sei.",
        "Voltou! Anota tudo que eu finjo que não vi a demora.",
        "Faz dias que você não anota. O gatinho tá anotando isso.",
    )
    val atrasada = listOf(
        "Tem conta atrasada! Paga antes que o gatinho veja.",
        "Conta vencida não some se você não olhar. Já tentei.",
        "Ei! Tem conta atrasada fazendo aniversário aí.",
        "Juros é tipo castigo, só que mais caro. Paga logo!",
        "Tem conta te esperando. E ela não é paciente igual eu.",
    )
    val venceHoje = listOf(
        "Tem conta vencendo hoje! Corre, corre, corre!",
        "É hoje! Paga a conta e depois a gente brinca.",
        "Hoje vence conta. Não me faz ligar pro gatinho.",
    )
    val venceAmanha = listOf(
        "Amanhã vence uma conta. Tô avisando com carinho.",
        "Amanhã tem conta pra pagar. Depois não diz que não avisei.",
        "Conta vence amanhã! Faz um nó no dedo.",
    )
    val fatura = listOf(
        "A fatura do cartão tá chegando. Respira fundo.",
        "Fatura vencendo! Segura na minha mão.",
        "O cartão mandou a conta. Ele nunca esquece, né?",
    )
    val vermelho = listOf(
        "Mês no vermelho... hoje só olha, não compra!",
        "Gastou mais do que ganhou. Até eu sei fazer essa conta.",
        "O saldo tá triste. Dá um abraço nele.",
        "Vermelho é bonito no batom, não na conta.",
        "Acabou o dinheiro ou acabou o mês? Um dos dois veio antes.",
    )
    val sobrando = listOf(
        "Tá sobrando dinheiro! Me dá um sorvete?",
        "Olha só, sobrou! Quem é você e o que fez com o gastador?",
        "Fim do mês com dinheiro? Vou contar pra todo mundo!",
        "Sobrou! Guarda numa meta antes que ele fuja.",
        "Que orgulho! Merece um beijo. O beijo é de graça.",
    )
    val dinheiroHoje = listOf(
        "Caiu dinheiro hoje! Agora não deixa ele cair fora.",
        "Dia de receber! Eu recebo quando?",
        "Entrou dinheiro! Finge que não viu e guarda.",
    )
    val metaQuase = listOf(
        "Tem uma meta quase batendo! Não estraga agora.",
        "Falta pouquinho pra sua meta. Eu tô torcendo aqui!",
        "Quase lá na meta! Já posso preparar a festinha?",
    )
    val gatinhoContou = listOf(
        "O gatinho me contou dos seus gastos. Que vergonha.",
        "O gatinho tá bravo. Eu só tô decepcionada.",
        "Levou bronca do gatinho, né? Eu ouvi daqui.",
        "Passou do limite de novo? O gatinho perdeu a paciência.",
    )

    val evitaveis = listOf(
        "Anda gastando com besteirinha, né? Eu somei.",
        "Tem gasto aí que dava pra evitar. Quer que eu mostre?",
        "Comida de casa é boa também, tá?",
        "Ir a pé é de graça. E ainda dá pra ver passarinho.",
    )

    // ---------- Datas especiais ----------
    fun data(d: LocalDate): List<String> {
        val blackFriday = d.monthValue == 11 && d.dayOfWeek == DayOfWeek.FRIDAY && d.dayOfMonth in 23..29
        return when {
            d.monthValue == 12 && d.dayOfMonth in 18..23 -> listOf(
                "Natal chegando! Presente feito à mão também vale.",
                "Já comprou meu presente? Pode ser parcelado.",
                "Amigo secreto tem limite de valor. Respeita!",
            )
            d.monthValue == 12 && d.dayOfMonth == 24 -> listOf(
                "Véspera de Natal! O Papai Noel aceita Pix?",
                "Hoje tem ceia! Amanhã a gente vê a conta.",
            )
            d.monthValue == 12 && d.dayOfMonth == 25 -> listOf(
                "Feliz Natal! Hoje eu não reclamo de nada.",
                "Feliz Natal! O melhor presente é boleto pago.",
            )
            d.monthValue == 12 && d.dayOfMonth in 29..31 -> listOf(
                "Ano novo chegando! Promessa: gastar menos. De novo.",
                "Pula sete ondinhas e sete promoções, tá?",
            )
            d.monthValue == 1 && d.dayOfMonth in 1..2 -> listOf(
                "Feliz ano novo! Conta nova, juízo novo.",
                "Ano novo! Esse ano vai. Eu falei isso ano passado?",
            )
            d.monthValue == 4 && d.dayOfMonth == 1 -> listOf(
                "Você tá rico! Primeiro de abril!",
                "Hoje suas contas sumiram! Mentira. Primeiro de abril.",
            )
            d.monthValue == 6 && d.dayOfMonth == 12 -> listOf(
                "Dia dos Namorados! Carta de amor é baratinha.",
                "Hoje é dia de amor. E de jantar caro, pelo visto.",
            )
            d.monthValue == 6 && d.dayOfMonth in 23..24 -> listOf(
                "É São João! Olha a cobra! Olha a fatura!",
                "Festa junina: pipoca pode, quinze barraquinhas não.",
            )
            d.monthValue == 10 && d.dayOfMonth == 12 -> listOf(
                "Hoje é Dia das Crianças! Hoje pode gastar. Comigo.",
                "Dia das Crianças! Cadê meu presente? Tô esperando.",
            )
            blackFriday -> listOf(
                "Black Friday! Tudo pela metade do dobro.",
                "Black Friday: economiza 100% quem não compra nada.",
            )
            else -> emptyList()
        }
    }

    /** Todas, para os testes conferirem tamanho e repetição. */
    fun todas(): List<String> = listOf(
        madrugada, manha, tarde, noite, gerais, semLancamento, sumiu, atrasada, venceHoje, venceAmanha, fatura,
        vermelho, sobrando, dinheiroHoje, metaQuase, gatinhoContou, evitaveis,
    ).flatten() + DayOfWeek.entries.flatMap(::semana) +
        (0L..365L).flatMap { data(LocalDate.of(2027, 1, 1).plusDays(it)) }.distinct()
}
