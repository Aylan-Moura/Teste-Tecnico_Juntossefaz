# AGENTS.md — regras permanentes para a IA

Projeto: teste técnico Full Stack Júnior (pagamentos com gateway em sandbox).
Stack: Java + Spring Boot (back-end), Angular (front-end), PostgreSQL, Docker Compose.
Gateway: Juntos Se Faz (staging, sem persistência). Detalhes em `docs/ARCHITECTURE.md` e `docs/gateway-findings.md`.

## Antes de qualquer ação
1. Leia `docs/CONTEXT.md`, `docs/ARCHITECTURE.md`, `docs/REQUIREMENTS.md` e `docs/TASKS.md`.
2. Trabalhe em **uma tarefa por vez** (ver `docs/TASKS.md`). Não antecipe tarefas futuras.

## Regras de trabalho
3. **Testes primeiro.** Escreva os testes, rode e confirme que falham pelo motivo certo. Implemente o mínimo para passar. Refatore. Mostre o resultado dos testes antes de dar a tarefa por concluída.
4. Nunca coloque segredos no código ou no Git. Use variáveis de ambiente e atualize `.env.example`.
5. Valores monetários sempre em centavos, como `long` (nunca `double` ou `float`). O preço vem sempre do servidor, nunca do cliente.
6. Toda chamada ao gateway passa pela interface `PaymentGateway`. O adaptador real converte centavos para decimal (ex.: 39.90) só na fronteira.
7. Não invente detalhes da API do gateway. Se não estiver confirmado em `docs/gateway-findings.md`, teste no sandbox e registre. O sandbox não guarda dados: **nunca atualize o status local a partir de um GET no gateway**.
8. Status só muda por transições válidas da máquina de estados (`docs/ARCHITECTURE.md`, seção 5).
9. Entidades JPA nunca saem na API: use DTOs (records) e Bean Validation.
10. Explique as decisões em linguagem simples. O desenvolvedor precisa defender o código em entrevista.
11. Commits no padrão Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `chore:`), pequenos e frequentes.

## Ao terminar cada tarefa (Definition of Done)
- Testes escritos e passando, lint e tipos limpos, sem segredos.
- Relatório em `docs/tasks/Txx-nome.md` (modelo em `docs/tasks/_TEMPLATE.md`).
- `docs/CONTEXT.md` atualizado (estado atual, decisões, próxima tarefa).
- Linha nova em `docs/ai-usage.md` (vira a seção de IA do README exigida pelo desafio).
- Commit feito.
