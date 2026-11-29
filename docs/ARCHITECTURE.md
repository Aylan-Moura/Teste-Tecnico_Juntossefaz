# Arquitetura

## 1. Stack
| Camada | Escolha |
|---|---|
| Back-end | Java (LTS atual) + Spring Boot (Web, Validation, Security, Data JPA, Actuator), Maven |
| Validação | Jakarta Bean Validation |
| Banco | PostgreSQL + Spring Data JPA + Flyway |
| Chamadas ao gateway | RestClient do Spring com timeouts |
| Front-end | Angular (estável atual) + TypeScript, Angular Material ou Tailwind |
| Testes | JUnit 5, Mockito, MockMvc, Testcontainers, WireMock; testes de componente Angular; Playwright opcional |
| Docs da API | springdoc-openapi (Swagger UI) |
| Container | Docker + Docker Compose (API, banco, front via Nginx) |
| CI/CD | GitHub Actions |

Confira as versões mais recentes no Spring Initializr e no Angular CLI ao criar o projeto.
Angular foi escolhido por trazer formulários reativos, HttpClient e roteamento embutidos. React é alternativa válida se você tiver mais prática: a arquitetura não muda.

## 2. Visão geral
```mermaid
flowchart LR
  U[Usuário] --> F[Front-end Angular]
  F -->|HTTPS JSON| A[API Spring Boot]
  A --> D[(PostgreSQL)]
  A -->|HTTPS, Bearer token no servidor| G[Gateway Juntos Se Faz, staging]
  G -.->|Webhook, a confirmar| A
```
Só o back-end fala com o gateway. O token nunca chega ao navegador.

## 3. Organização do back-end (package by feature, estilo Ports and Adapters)
```
src/main/java/br/com/seuprojeto/
  config/        # @ConfigurationProperties validadas, SecurityConfig, CorsConfig, OpenApiConfig
  product/       # Controller, Service, Repository, entidade, DTO
  order/         # OrderController, OrderService, OrderRepository, Order, CreateOrderRequest
  payment/       # PaymentService, Payment, PaymentRepository, PaymentStatus (enum + transições)
  webhook/       # (condicional) WebhookController, WebhookService, WebhookEvent
  auth/          # opcional: AuthController, User, UserDetailsService
  gateway/
    PaymentGateway.java       # interface: createPayment e simulateAction
    JuntosSeFazGateway.java   # adaptador real (RestClient)
    FakePaymentGateway.java   # para testes
  shared/        # exceções, @RestControllerAdvice (ProblemDetail), Money, MDC com request-id
src/main/resources/
  application.yml, application-dev.yml
  db/migration/  # Flyway
src/test/java/   # espelha main
```
Fluxo: controller (@Valid) → serviço (regra de negócio) → repositório e gateway (porta). Controllers não têm regra de negócio. Entidades JPA nunca saem na API: use DTOs (records).

## 4. Modelo de dados (inicial)
| Tabela | Campos |
|---|---|
| accounts | id, email único, password_hash |
| products | id, name, description, price_cents, active |
| orders | id (UUID), owner_id (nulo se anônimo), product_id, amount_cents, currency, status, created_at, updated_at |
| payments | id, order_id, gateway, gateway_payment_id (único), idempotency_key (único), method, status, amount_cents, pix_code, raw_response (JSON sem dados sensíveis), expires_at (nosso), created_at, updated_at |
| webhook_events (condicional) | id, gateway_event_id (único), payload, signature_valid, processed_at, created_at |

## 5. Máquina de estados
Mapeamento implementado na T04 com base no contrato documentado. A T01 confirmou pending e approved no sandbox.

| Status do gateway | Origem | Status interno |
|---|---|---|
| pending | criação ou ação retry | PENDING |
| approved, captured, confirmed | criação ou ações approve, capture, confirm | PAID |
| declined, failed | criação ou ação decline | FAILED |
| cancelled (dois l) | ação cancel | CANCELED |
| expired | ação expire | EXPIRED |
| refunded | ação refund | REFUNDED |
| updated, deleted | PUT, PATCH, DELETE | ignorar, nunca usar |
| qualquer outro | fora da lista | manter status atual e logar |

Transições válidas: PENDING→PAID, PENDING→FAILED, PENDING→EXPIRED, PENDING→CANCELED, PAID→REFUNDED. Nova tentativa após falha = novo pagamento.
A máquina preserva o estado atual em transições inválidas e registra a tentativa em DEBUG. Status desconhecidos geram um aviso sem incluir o valor recebido. Ao integrar o fluxo, aplique as mudanças em pedido e pagamento na mesma transação.

## 6. Endpoints (rascunho)
| Método | Rota | Função |
|---|---|---|
| GET | /api/products | Lista produtos |
| POST | /api/orders | Cria pedido e inicia pagamento (header Idempotency-Key) |
| GET | /api/orders/:id | Consulta status no banco local pela sessão do dono ou, no fluxo anônimo, pela Idempotency-Key |
| GET | /api/orders?page=0 | Histórico paginado da conta autenticada |
| POST | /api/orders/:id/simulate | Só staging: aplica approve, decline, cancel ou expire no gateway e atualiza o status pela máquina de estados |
| POST | /api/webhooks/:gateway | Condicional: só se o gateway enviar eventos |
| GET, POST | /api/auth/session, /register, /login, /logout | Consulta da sessão, cadastro, login e logout |
| GET | /actuator/health | Saúde (expor só health) |

O back-end grava o dono a partir da sessão no momento da criação. Pedidos antigos e novos pedidos anônimos mantêm `owner_id` nulo. O histórico usa o identificador da conta da sessão e devolve apenas os dados de resumo. O login renova a identificação da sessão e o token CSRF.

## 7. Fluxo de pagamento
```mermaid
sequenceDiagram
  participant U as Usuário
  participant F as Front Angular
  participant A as API Spring Boot
  participant D as Banco
  participant G as Gateway staging
  U->>F: Preenche o formulário
  F->>A: POST /api/orders (Idempotency-Key)
  A->>A: Valida entrada, busca preço no catálogo
  A->>D: Cria order e payment PENDING
  A->>G: POST /payments (amount decimal, method pix, reference = id do pedido)
  G-->>A: 201 (id, status, pix_code simulado)
  A->>D: Salva id do gateway, pix_code e status
  A-->>F: 201 com os dados do Pix
  U->>F: Escolhe simular (aprovar, recusar, cancelar, expirar)
  F->>A: POST /api/orders/:id/simulate
  A->>G: POST /payments/:id/approve
  G-->>A: 200 (status approved)
  A->>D: Aplica a transição se a máquina de estados permitir
  F->>A: GET /api/orders/:id (polling, só banco local)
  A-->>F: Status atual
```
A criação reserva o pedido e a chave no banco antes da chamada externa. O cliente guarda a chave UUID v4 para repetir a criação e consultar seu pedido. A API guarda a chave em hash e uma impressão dos dados validados para detectar reutilização com outro conteúdo. O polling lê só o nosso banco. O GET do gateway não serve: o sandbox não guarda dados e responde sempre `pending`.

O painel fica ativo com `SIMULATION_ENABLED=true` e a URL oficial do sandbox. O POST de simulação exige a chave original. O back-end bloqueia a linha do pagamento durante a chamada ao sandbox para serializar desfechos concorrentes. A confirmação esperada atualiza pedido e pagamento na mesma transação. Respostas inesperadas ou erros preservam o status local.

## 8. Segurança (OWASP Top 10, ASVS nível 1, API Security Top 10)
| Área | Prática |
|---|---|
| Segredos | Token Bearer do gateway só no servidor. Variáveis de ambiente via @ConfigurationProperties (falha ao subir se faltar). .env fora do Git, .env.example versionado, gitleaks no CI |
| Validação | Bean Validation em todo DTO de entrada. Nunca receber entidade JPA. Limites de tamanho |
| Injeção | Spring Data JPA, consultas parametrizadas |
| Autenticação | Spring Security, BCrypt ou Argon2, cookie HttpOnly/Secure/SameSite. Com cookie, manter CSRF ligado (Angular suporta XSRF). Mensagem de login genérica |
| Autorização | Todo acesso a pedido verifica o dono (IDOR). UUID |
| Webhook | Só se o gateway enviar eventos. Endpoint sem sessão, com validação de assinatura. Idempotente |
| Dinheiro | Preço do servidor. long em centavos, nunca double/float |
| Headers e CORS | Cabeçalhos do Spring Security e políticas explícitas de conteúdo, referência e permissões na API. CORS habilitado para uma origem exata opcional. HSTS em HTTPS |
| Abuso | Limite por endereço e instância de 10 escritas de conta e de 30 escritas de checkout por minuto. O gateway mantém o limite separado de 120 chamadas por minuto |
| Erros | @RestControllerAdvice com ProblemDetail (RFC 9457), sem stack trace, log com request-id |
| Logs | Sem token, credencial ou dados de pagamento. Mascarar CPF e e-mail |
| Dependências | Perfil Maven security-audit para OWASP Dependency-Check e npm audit no Angular. Actuator expõe apenas health |
| Container | Imagem enxuta (JRE), usuário não root |

## 9. Testes e CI
- Unitários: JUnit 5 + Mockito (dinheiro, máquina de estados, mapeamento de status).
- Integração: @SpringBootTest + MockMvc, PostgreSQL via Testcontainers, FakePaymentGateway. Cobrir sucesso, entrada inválida, gateway fora do ar, acesso a pedido de outro usuário (e webhook duplicado, se existir).
- Contrato do gateway: WireMock com fixtures do sandbox. Inclua 401, 422, 429, 503 e timeout.
- Front: testes de componente Angular. E2E opcional com Playwright.
- CI (GitHub Actions): `mvn verify` (testes + Spotless/Checkstyle), `ng lint`/`ng test`/`ng build`, OWASP Dependency-Check, gitleaks.
- Repositório: Conventional Commits, branches curtas por tarefa, PR mesmo trabalhando sozinho.
- Deploy (opcional): back-end como container + banco gerenciado; front em Vercel/Netlify. JVM pode exigir limitar memória (-Xmx) em planos gratuitos.

## 10. Gateway Juntos Se Faz: o que a documentação diz e a consequência
Fonte: [documentação oficial do sandbox](https://www.juntosefaz.com.br/gateway/docs). A T09 revisou a seção de webhooks e registrou a decisão em [T09 — Webhooks](tasks/T09-webhooks.md).

| # | Fato | Consequência |
|---|---|---|
| 1 | Base `/gateway/api/v1`, só staging, `Authorization: Bearer <token>`, JSON | Sem troca de ambiente. URL e token em variáveis de ambiente. Token em “Minha conta” após cadastro |
| 2 | Sandbox não grava dados; GET /payments/:id devolve o ID pedido, sempre `pending` | Nosso banco é a fonte da verdade. Nunca atualizar status com GET |
| 3 | `amount` é decimal (39.9), não centavos | long em centavos; BigDecimal só no adaptador |
| 4 | Nenhum campo obrigatório; campos desconhecidos ignorados; só `amount` (se enviado) é validado: positivo e finito, senão 422 `invalid_amount` | Corpo por DTO tipado; conferir que a resposta devolve o valor enviado |
| 5 | Na criação: status `pending`, `approved`, `declined` ou `failed`; outro vira `pending` | Dá para forçar desfecho na criação (testes) |
| 6 | Ações approve, decline, cancel, capture, refund, expire, retry, confirm (POST /payments/:id/<ação>) sem checar estado anterior | Máquina de estados é a única proteção; alimentam o painel de simulação |
| 7 | Status incluem `cancelled` (dois l), captured, confirmed, refunded, expired; PUT/PATCH → `updated`, DELETE → `deleted` | Mapeamento explícito; nunca usar PUT/PATCH/DELETE |
| 8 | `pix_code` simulado, não pagável | Mostrar com aviso de teste |
| 9 | Todos os recursos respondem do mesmo jeito genérico | Usar só /payments com method "pix" |
| 10 | Erros: 401 invalid_token, 503 sandbox_unavailable, 404 endpoint_not_found, 422 invalid_amount; 400, 413 (>32 KB), 500 → request_error; 429 sem formato | Tratar pelo status HTTP; traduzir para ProblemDetail |
| 11 | 120 requisições por minuto por IP | Polling só no nosso banco; testes com WireMock/Fake |
| 12 | Usar dados fictícios | Avisar no formulário e README |
