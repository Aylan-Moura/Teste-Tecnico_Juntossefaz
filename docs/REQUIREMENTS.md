# Requisitos

## O que o desafio exige (README do juntosefaz/Testevagajunior)
- Front: interface responsiva, formulário para iniciar transação, exibição do status, tratamento de erros e feedback visual.
- Back: API, integração com gateway (Juntos Se Faz ou Pagsmile, em sandbox), criar e consultar pagamentos, banco de dados, validação, tratamento de erros, credenciais guardadas com segurança.
- Diferenciais: autenticação, histórico, webhooks (se o gateway disponibilizar), testes automatizados, Docker/Compose, deploy, segurança, documentação da API.
- Avaliação: funcionalidade 25%, integração 25%, qualidade de código 20%, segurança e validação 10%, UX 10%, documentação 10%.
- Obrigatório: documentar o uso de IA no README; NÃO fazer fork; `.env.example` sem segredos; entender todo o código.

## Requisitos funcionais
| ID | Requisito | Prioridade |
|---|---|---|
| RF01 | Listar produtos do catálogo | MVP |
| RF02 | Iniciar transação por formulário (produto, dados do pagador, método Pix) | MVP |
| RF03 | Criar o pagamento no gateway e persistir pedido e pagamento | MVP |
| RF04 | Consultar status de um pagamento, sempre do banco local (o gateway não guarda dados) | MVP |
| RF05 | Exibir status no front (pendente, aprovado, recusado, cancelado, expirado, erro) com atualização automática | MVP |
| RF06 | Mensagens de erro claras e feedback visual (loading, sucesso, falha) | MVP |
| RF07 | Receber webhook do gateway (só se o gateway enviar eventos) de forma idempotente | Diferencial |
| RF08 | Cadastro e login de usuário | Diferencial |
| RF09 | Histórico de transações do usuário logado | Diferencial |
| RF10 | Documentação interativa da API | Diferencial |
| RF11 | Painel de simulação do desfecho (só staging): aprovar, recusar, cancelar ou expirar, chamando as ações do gateway | MVP |

## Requisitos não funcionais
- RNF01 Validar toda entrada no back-end (o front valida só para UX).
- RNF02 Credenciais só em variáveis de ambiente; nada no Git; existe `.env.example`.
- RNF03 Valores em inteiros (centavos) internamente. O gateway usa decimal (ex.: 39.9): converter só no adaptador.
- RNF04 Criação de pagamento idempotente (Idempotency-Key + constraint única). O gateway não documenta idempotência: ela é nossa.
- RNF05 Webhook idempotente e tolerante a ordem trocada.
- RNF06 Erros do gateway traduzidos para um formato único (ProblemDetail).
- RNF07 Logs estruturados sem dados sensíveis.
- RNF08 Interface responsiva e acessível no básico.
- RNF09 Sobe com `docker compose up`.
- RNF10 Testes automatizados no CI a cada push/PR.
- RNF11 Timeouts e tratamento de falha nas chamadas ao gateway, respeitando 120 req/min.

## Regras de negócio
- Pedido nasce `PENDING` e só muda por transições válidas da máquina de estados.
- Pedido `PAID` nunca volta para `PENDING`.
- O valor cobrado vem do catálogo no servidor, nunca do cliente.
- No máximo um pagamento ativo por pedido.
- O status local nunca é sobrescrito pela resposta de um GET no gateway (ele responde sempre `pending`).
