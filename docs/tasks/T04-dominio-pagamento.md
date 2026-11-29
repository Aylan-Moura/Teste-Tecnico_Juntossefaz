# T04 — Domínio de pagamentos

Data: 29/11/2026

## Objetivo

Manter o valor do catálogo em centavos e aplicar as mesmas regras de transição a pedidos e pagamentos.

## O que foi feito

- Pedido e pagamento usam long em centavos. O pedido rejeita preços de catálogo iguais a zero ou negativos e o pagamento copia o total do pedido.
- A máquina permite sair de PENDING para PAID, FAILED, CANCELED ou EXPIRED e sair de PAID para REFUNDED. Outras tentativas mantêm o estado atual.
- O mapeador traduz os status documentados do gateway. Status desconhecidos geram um aviso que omite o conteúdo externo. updated e deleted são ignorados.
- Os mapeamentos JPA gravam os nomes do enum nas colunas de texto da T03. A matriz de transições é compartilhada por pedido e pagamento.

## Testes e resultado

Na primeira execução, os testes falharam na compilação porque o enum, o mapeador e a API de transição ainda não existiam. Depois da implementação, clean verify passou com 70 testes e zero violações de Checkstyle, incluindo 36 combinações entre estados e quatro testes em PostgreSQL 17.12 local. O teste de persistência conferiu a gravação e a releitura de PENDING e PAID nas duas entidades.

## Próxima tarefa

T05, com RestClient, fake e testes de contrato em WireMock. O adaptador converterá centavos para decimal na chamada ao gateway. Os fluxos de aplicação deverão persistir mudanças de pedido e pagamento dentro da mesma transação.

## Uso de IA

Codex criou e executou os testes, implementou as regras e atualizou a documentação. Revisão do candidato pendente.
