# T03 — Persistência com PostgreSQL

Data: 29/11/2026

## Objetivo

Criar o esquema do checkout e validar a persistência de produtos, pedidos e pagamentos com PostgreSQL real.

## O que foi feito

- V1 cria products, orders e payments. V2 carrega três produtos fictícios.
- A API usa as variáveis DB_URL, DB_USER e DB_PASSWORD. Flyway aplica as migrações e Hibernate valida os mapeamentos no esquema.
- Entidades e repositórios JPA registram o preço do catálogo no pedido e o copiam para o pagamento. Os valores monetários usam valores inteiros em centavos.
- O PostgreSQL garante unicidade das chaves de idempotência e dos IDs recebidos do gateway. Um índice único parcial permite apenas um pagamento pendente por pedido. As transições de status serão implementadas na T04.
- A conexão JDBC omite detalhes de erros retornados pelo servidor, como o valor da chave de idempotência que entrou em conflito.

## Testes e resultados

O primeiro teste de integração conectou ao PostgreSQL 17.12 e falhou porque a tabela products ainda não existia. Depois da implementação, Maven clean verify passou com 10 testes, dos quais quatro de integração e zero violações de Checkstyle. A suíte de persistência conferiu as migrações e o catálogo, salvou e releu pedido e pagamento, e verificou as duas restrições de unicidade do checkout.

O JAR empacotado conectou a um banco vazio, aplicou V1 e V2 e retornou HTTP 200 com status UP no health. Uma consulta ao banco confirmou as duas versões e três produtos ativos.

A configuração padrão da suíte usa Testcontainers. A execução desta tarefa usou o PostgreSQL 17.12 local e isolado por meio de TEST_DB_* porque Docker estava indisponível neste ambiente. A inicialização do contêiner permanece por verificar.

## Próxima tarefa

T04, regras de dinheiro em centavos, máquina de estados e mapeamento de status.

## Uso de IA

Codex escreveu e executou as verificações, implementou o esquema e os repositórios e atualizou a documentação. Revisão do candidato pendente.
