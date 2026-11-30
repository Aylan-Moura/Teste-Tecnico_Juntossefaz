# T17 — Login e carrinho

O acesso inicial mostra o formulário de login e a opção de cadastro. O cadastro exige login em seguida. Com sessão ativa, o usuário acessa o catálogo, adiciona até 20 produtos distintos, revisa ou remove itens no carrinho e gera um Pix para o pedido.

O back-end exige sessão no catálogo e na criação, aceita um ID ou uma lista de IDs e calcula o valor em centavos pelos preços cadastrados. A migração V5 mantém os itens com nome e preço por pedido e preenche a tabela para pedidos existentes. A chave de idempotência mantém o resultado quando a lista é enviada em outra ordem.

Os testes de interface exercitam cadastro, login, navegação, remoção e total. O teste de integração verifica acesso anônimo, itens inválidos, valor do servidor, um único pagamento, repetição e histórico. O relatório de validação faz parte do PR.
