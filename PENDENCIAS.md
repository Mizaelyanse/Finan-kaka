# Pendências do Finanças Digital

## Imagens dos gatinhos
Já no app: óculos (Alimentação e categorias sem imagem própria), moto (Transporte), controle (Assinaturas).

Faltam (mandar a imagem e dizer qual é qual):
- [ ] Lazer: gato de chapéu de festa, cansado
- [ ] Compras: gato cheio de sacolas
- [ ] Mercado: gato dentro do carrinho
- [ ] Saúde: gato de máscara / termômetro
- [ ] Contas da casa: gato desligando a luz
- [ ] Pets: gato fofo, cara de pidão
- [ ] Nível 2 e 3 de cada gatinho (opcional): ex. tirando os óculos, desmaiado
- [ ] Gatinhos de elogio: troféu (meta batida), terno (sobrou dinheiro), joinha (fatura em dia), cofrinho

## Ideias para depois
- [x] (feito) "Gasto evitável" sem IA: reconhecer por palavras (ifood, uber, shopee...),
      comparar com coisas reais ("R$ 1.200 em fast food = um celular"), card Raio-X na Principal.
- [ ] Outros avisos: compra grande de uma vez, saldo negativo, conta atrasada, fatura vence amanhã.
- [ ] Plataforma de suporte (com Supabase): nós controlamos as falas da Alice, as figurinhas
      dos gatinhos e as brincadeiras, sem precisar publicar versão nova. O usuário não escolhe as frases.

## Melhorias da auditoria (versão 22)
Os erros foram corrigidos na versão seguinte. Ficaram para depois, na ordem que for escolhida:
- [x] (feito) Conta fixa no cartão de crédito (streaming, academia).
- [x] (feito) Notificação de vencimento, mesmo com o app fechado.
- [x] (feito) "Desfazer" depois de tocar em Pagar e ao excluir.
- [ ] Botão "Receber" para receitas pendentes.
- [x] (feito) Metas: guardar dinheiro tira do saldo da conta; retirar devolve.
- [ ] Juntar os dois limites (o do Planejamento e o do gatinho).
- [ ] Bloqueio por digital ou senha.
- [ ] "Ver todas" das contas a pagar mostrar também as atrasadas de outros meses.
- [ ] Seta de voltar da fatura e botão voltar do celular levarem ao mesmo lugar.

## Play Store (app pago) e login
- [ ] Decidir: login obrigatório (Google / e-mail e senha) com sincronização pelo Supabase, ou só backup.
- [ ] Antes de publicar: chave de assinatura nova e secreta, repositório privado, tirar o atualizador próprio,
      política de privacidade, exclusão de conta (se houver login).
- [ ] A versão da loja não instala por cima da versão do GitHub: salvar backup antes de trocar.
