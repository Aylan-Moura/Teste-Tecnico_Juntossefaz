# T16 — Redesign da Loja Pix

## Entrega

O catálogo ganhou uma apresentação ilustrada em CSS, navegação direta, cartões de produto e um estado explícito de seleção. O checkout exibe o total antes do formulário e diferencia os estados de pagamento com texto e cor. A área da conta usa o mesmo sistema visual e adapta a disposição dos campos e do histórico à largura da tela.

Catálogo, Checkout Pix e Minha conta têm abas próprias. Ao escolher um produto, a loja abre o checkout e move o foco para o título. Alternar as abas preserva o formulário e o acompanhamento do pedido. As setas, Home e End navegam entre as abas.

## Verificação

Os testes verificam seleção, total, foco, navegação por teclado e preservação do formulário. O teste de navegação falhou no layout anterior pela ausência de abas. A suíte Angular, o lint, a formatação e o build foram executados. O fluxo de seleção, criação e aprovação simulada foi testado no Edge em 360 e 1440 pixels com respostas controladas da API.

## Uso de IA

O Codex implementou a interface e as verificações. A revisão pelo candidato segue pendente.
