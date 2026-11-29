# T08 — Acompanhamento do pedido e simulação

Data da tarefa — 29/11/2026

## Implementação

- A confirmação do checkout exibe o status e consulta o pedido no back-end a cada três segundos enquanto ele estiver pendente. As consultas usam a chave original, evitam requisições sobrepostas e param quando o pedido chega a um estado final ou o usuário sai da tela.
- O painel permite simular aprovação, recusa, cancelamento e expiração. O back-end exige `SIMULATION_ENABLED=true`, a URL oficial do sandbox, a chave original e um pagamento pendente com identificador no gateway.
- A simulação mantém um bloqueio por pagamento durante a requisição ao sandbox. O desfecho confirmado atualiza pedido e pagamento na mesma transação. Respostas inesperadas e falhas de comunicação preservam o status local.

## Testes

Antes da implementação, o teste Angular falhou porque o componente de status ainda não existia. Os testes HTTP da simulação também falharam com `404` enquanto o endpoint estava ausente.

O Maven `clean verify` passou com 105 testes, PostgreSQL 17.12 e zero violações de Checkstyle. O front-end passou com oito testes, ESLint, Prettier, verificação de tipos e build de produção.

No Edge, o fluxo foi testado com Angular, Spring e PostgreSQL locais em 360 e 1440 pixels. O gateway fake permitiu verificar a aprovação pelo botão e a detecção de expiração pelo polling. A T08 usou o fake e as fixtures para validar o comportamento do gateway.

## Próxima tarefa

A T09 depende da confirmação de entrega de webhooks pelo sandbox.

## Uso de IA

O Codex escreveu os testes, implementou a tela, o endpoint e as transições, e executou as verificações locais. Revisão do candidato pendente.
