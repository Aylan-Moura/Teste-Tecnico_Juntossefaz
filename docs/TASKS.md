# Plano de tarefas (uma tarefa = um chat = um relatório)

| ID | Tarefa | Entregável |
|---|---|---|
| T00 | Preparação: repositório novo (sem fork), estrutura de pastas, AGENTS.md, docs, lint/formatação, .gitignore, .env.example | Repositório pronto |
| T01 | Gateway: criar conta no Juntos Se Faz, gerar token, testar com cURL (roteiro em docs/gateway-findings.md), gravar fixtures | gateway-findings.md preenchido + fixtures reais |
| T02 | Fundação do back-end: Spring Initializr, @ConfigurationProperties validadas, logging com request-id, @RestControllerAdvice, /actuator/health | API sobe e testa |
| T03 | Banco: migrações Flyway, seed de produtos, entidades JPA e repositórios | Tabelas + testes (Testcontainers) |
| T04 | Domínio de pagamento: dinheiro (long em centavos), máquina de estados, mapeamento de status | Testes unitários fortes |
| T05 | Adaptador do gateway (RestClient) + FakePaymentGateway + testes de contrato com WireMock | Interface PaymentGateway implementada |
| T06 | POST /api/orders (validação, preço do servidor, idempotência, criação no gateway) e GET /api/orders/{id} | Fluxo MVP no back-end |
| T07 | Front Angular: catálogo, formulário reativo de checkout, validação, loading e erro | Telas navegáveis |
| T08 | Tela de status com polling (RxJS), painel de simulação (endpoint simulate, só staging, + botões), integração front-API | **MVP ponta a ponta** |
| T09 | Webhook (SÓ se a T01 confirmar envio de eventos): recepção, assinatura, idempotência | Status atualiza sozinho |
| T10 | Autenticação (Spring Security) e histórico de transações, com checagem de autorização | Diferenciais |
| T11 | Segurança: headers, CORS, rate limit, checklist OWASP, gitleaks, Dependency-Check | Relatório de segurança |
| T12 | Docker, Docker Compose (API, banco, front) e CI no GitHub Actions | docker compose up + pipeline verde |
| T13 | Documentação da API (springdoc-openapi / Swagger UI) | Docs acessíveis |
| T14 | README final (todos os itens da seção 10 do desafio, incluindo uso de IA) | README completo |
| T15 | Deploy (se houver tempo) e revisão final contra os critérios de avaliação | Link publicado |

Marco: ao fim da T08 há um MVP entregável. Se o prazo apertar, entregue T08 + T12 + T14 (+ T09 se aplicável).

## Cronograma sugerido
- Dia 1: T00 a T05 (T01 primeiro: pode revelar surpresas)
- Dia 2: T06 a T09
- Dia 3: T10 a T15

## Prompt para abrir qualquer chat novo
Você está ajudando a construir um projeto de teste técnico Full Stack (pagamentos com gateway em sandbox).
Leia os arquivos anexos: AGENTS.md, docs/CONTEXT.md, docs/ARCHITECTURE.md, docs/REQUIREMENTS.md, docs/TASKS.md.
Tarefa de hoje: <ID e descrição>.
Siga o ciclo: planejar, testes primeiro, implementar, refatorar, revisar assertividade, registrar.
Não avance para outras tarefas. Se algo sobre a API do gateway não estiver confirmado, diga e proponha como verificar.
Ao final, entregue o relatório da tarefa e o CONTEXT.md atualizado.
