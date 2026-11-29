# Loja digital com checkout Pix

Loja de produtos digitais criada para o desafio Full Stack Júnior da Juntos Se Faz. O objetivo é demonstrar o fluxo de uma compra, da seleção do produto à confirmação do pagamento, usando dados fictícios e Pix simulado. [Enunciado do desafio](https://github.com/juntosefaz/Testevagajunior)

## Funcionalidades

- Catálogo responsivo e checkout Pix com validação dos dados, feedback de carregamento e mensagens de erro.
- Exibição do código Pix simulado e atualização do status a cada três segundos enquanto o pedido estiver pendente.
- Painel de sandbox para aprovar, recusar, cancelar ou expirar pagamentos pendentes.
- Compra como visitante ou com conta. Usuários autenticados podem consultar seu histórico paginado.
- API com documentação interativa no Swagger UI.

## Tecnologias

- **Front-end** com Angular 22 e TypeScript 6.
- **Back-end** com Java 25, Spring Boot 4.2.0, Spring Security, Spring Data JPA, Maven Wrapper e springdoc-openapi.
- **Banco e execução** com PostgreSQL 17, Flyway, Docker Compose e Nginx.
- **Testes e CI** com JUnit, WireMock, Testcontainers, Vitest e GitHub Actions.

## Rodar com Docker Compose

Com Docker em execução e Docker Compose disponível, copie o arquivo de exemplo na raiz do repositório. No PowerShell, use `Copy-Item .env.example .env`. No Linux ou macOS, use `cp .env.example .env`.

Preencha `GATEWAY_TOKEN` com o token de staging e escolha uma senha para `DB_PASSWORD`. Obtenha o token em **Minha conta** no portal do gateway. Mantenha o `.env` local. [Portal do gateway Juntos Se Faz](https://www.juntosefaz.com.br/gateway)

```powershell
docker compose up --build --wait
```

Abra [a loja em localhost:8080](http://localhost:8080) e confira [a saúde da API](http://localhost:8080/actuator/health). O Nginx serve o Angular e encaminha as chamadas de API na mesma origem. A porta publicada fica restrita à máquina local. Use `docker compose logs -f` para acompanhar os serviços e `docker compose down` para encerrá-los. O volume nomeado preserva o banco entre execuções.

### Experimentar o fluxo

1. Abra a loja, escolha um produto e preencha o checkout com nome e e-mail fictícios.
2. Gere o Pix de teste. O pedido aparece como pendente quando o sandbox retorna `pending`.
3. Use **Aprovar** no painel de simulação para conferir a atualização para pago. O `.env.example` habilita o painel. Para experimentar outro desfecho, faça uma nova compra.
4. Abra **Minha conta**, cadastre-se, entre e crie outro pedido para conferir o histórico da conta.

## Variáveis de ambiente

| Variável | Uso |
| --- | --- |
| `GATEWAY_TOKEN` | Token de staging obrigatório. Fica no back-end. |
| `GATEWAY_BASE_URL` | URL HTTPS do gateway. O padrão é `https://www.juntosefaz.com.br/gateway/api/v1`. |
| `DB_PASSWORD` | Senha do usuário do PostgreSQL. Obrigatória no Compose. |
| `DB_USER` | Usuário do banco. O padrão é `loja`. |
| `DB_URL` | URL JDBC na execução direta. O Compose define `jdbc:postgresql://db:5432/loja` automaticamente. |
| `SIMULATION_ENABLED` | Ativa o painel com `true` e a URL oficial do sandbox. A aplicação usa `false` por padrão. |
| `CORS_ALLOWED_ORIGIN` | Origem exata opcional na execução direta em origens separadas. O Compose e o proxy Angular já disponibilizam a API na mesma origem. |

## Integração com o gateway

O gateway escolhido é a **Juntos Se Faz**, em staging. O Spring Boot calcula o preço pelo catálogo e reserva o pedido no PostgreSQL com uma chave de idempotência. O adaptador `JuntosSeFazGateway` converte centavos para decimal, envia o token Bearer e chama `POST /payments`. A API registra o ID, o código Pix simulado e o status recebido.

O sandbox devolve respostas simuladas sem persistência. O Angular consulta a API local para acompanhar o pedido, e o PostgreSQL é a fonte do status. Quando habilitado, o painel solicita uma ação ao sandbox e a API grava o desfecho após a confirmação esperada. A entrega de webhooks do sandbox segue sem confirmação. [Achados e respostas observadas](docs/gateway-findings.md)

## Estrutura do repositório

- `backend/` contém a API, as migrações Flyway e os testes do gateway.
- `frontend/` contém a loja Angular e a configuração do Nginx.
- `docs/` reúne a arquitetura, as decisões e os relatórios de tarefas.

## Rodar o back-end sem Docker

Com o JDK 25 no PATH, crie um banco PostgreSQL 17 vazio e um usuário com permissão para criar tabelas nele. Execute na raiz do repositório.

```powershell
Set-Location backend
$env:DB_URL = 'jdbc:postgresql://localhost:5432/loja'
$env:DB_USER = 'loja'
$env:DB_PASSWORD = Read-Host 'Senha do PostgreSQL' -MaskInput
$env:GATEWAY_TOKEN = Read-Host 'Token de staging' -MaskInput
.\mvnw.cmd spring-boot:run
```

Em Linux ou macOS, use `./mvnw` e exporte as mesmas variáveis no ambiente do processo. A aplicação lê as variáveis do ambiente. O arquivo `.env` serve como referência local e precisa ser carregado pelo ambiente de execução.

Na inicialização, o Flyway cria as tabelas e carrega três produtos de exemplo. Com a API rodando, abra `http://localhost:8080/actuator/health` para conferir o status `UP`.

## API de checkout

- `GET /api/products` lista os produtos ativos e seus preços em centavos.
- `POST /api/orders` recebe `productId`, `payerName`, `payerEmail` e `method` igual a `pix`. Envie `Idempotency-Key` com um UUID v4 aleatório e use dados fictícios. O preço vem do catálogo.
- `GET /api/orders/{id}` retorna os dados do pedido a partir do PostgreSQL. Em compras anônimas, envie a mesma chave usada na criação e mantenha-a privada.
- `POST /api/orders/{id}/simulate` recebe `action` com um dos valores `approve`, `decline`, `cancel` ou `expire`. Envie a chave original. A API devolve o pedido atualizado em caso de sucesso, `404` se a simulação estiver desabilitada e `409` se o pagamento estiver em um estado incompatível.

A criação retorna `201` e a repetição concluída retorna `200` com a representação atual do mesmo pedido. A chave usada com outros dados ou com um processamento ainda em andamento retorna `409`. Uma falha registrada do gateway é devolvida novamente para a mesma chave. O código Pix retornado é simulado.

## Conta e histórico

Em **Minha conta**, cadastre um e-mail fictício e uma senha de teste com pelo menos 12 caracteres e até 72 bytes. Entre e crie um pedido para vê-lo no histórico. Os pedidos são vinculados à sessão no momento da criação. Compras anônimas continuam disponíveis pela chave original do checkout.

- `GET /api/auth/session` informa o e-mail da sessão ou `null` e disponibiliza o cookie `XSRF-TOKEN`.
- `POST /api/auth/register` e `POST /api/auth/login` recebem `email` e `password`. O cadastro responde `201`. O login responde `200` e inicia a sessão.
- `POST /api/auth/logout` invalida a sessão e responde `204`.
- `GET /api/orders?page=0` exige sessão e retorna até 20 transações da conta, da mais recente para a mais antiga. Use `hasNext` para consultar a próxima página.
- `GET /api/orders/{id}` consulta pedidos autenticados pela sessão do dono. Para simular um desfecho, mantenha também a chave original. Envie `X-Account-Checkout: true` para exigir uma sessão ativa ao criar um pedido.

O navegador usa o cookie de sessão `HttpOnly` e envia o valor de `XSRF-TOKEN` no cabeçalho `X-XSRF-TOKEN` nas requisições de escrita autenticadas e nos endpoints de conta. Sirva o front-end e a API na mesma origem para usar essa integração. O proxy Angular faz isso no ambiente local.

## Documentação interativa da API

Com a API na porta 8080, diretamente ou pelo Compose, abra o [Swagger UI](http://localhost:8080/swagger-ui.html) ou consulte o contrato [OpenAPI em JSON](http://localhost:8080/v3/api-docs) e [em YAML](http://localhost:8080/v3/api-docs.yaml).

Para testar a conta pelo Swagger UI, execute `GET /api/auth/session` antes de cadastrar ou entrar. Use credenciais fictícias. O navegador guarda a sessão e o Swagger UI envia o token CSRF do cookie nas requisições à API. Consulte a sessão novamente após sair, antes de cadastrar ou entrar de novo. No checkout, gere uma chave UUID v4 para cada nova compra e guarde a original para consultar o pedido anônimo ou simular um desfecho.

## Testes do back-end

No diretório `backend/`, rode `.\mvnw.cmd test` para os testes HTTP e de configuração. Para a suíte completa, rode `.\mvnw.cmd verify` com Docker em execução. O Testcontainers inicia um PostgreSQL 17.12 para as migrações e os testes de persistência. Os testes usam valores fictícios e rodam sem acesso ao gateway.

Para rodar a suíte completa com PostgreSQL local, configure `TEST_DB_URL`, `TEST_DB_USER` e `TEST_DB_PASSWORD` com as credenciais de um banco descartável. A suíte cria um esquema isolado por execução, que permanece nesse banco após os testes. Use `./mvnw` no Linux ou macOS.

## Rodar o front-end sem Docker

Com Node.js 24.15 ou mais recente na linha 24 e o back-end em execução na porta 8080, rode os comandos abaixo a partir da raiz.

```powershell
Set-Location frontend
npm ci
npm start
```

Abra `http://localhost:4200`, escolha um produto e use nome e e-mail fictícios para gerar um Pix de teste. O servidor de desenvolvimento encaminha `/api` para a porta 8080. A confirmação exibe o código Pix e atualiza o status automaticamente a cada três segundos enquanto o pedido estiver pendente.

Para testar os quatro desfechos pelo painel, inicie o back-end com `SIMULATION_ENABLED=true` e use a URL padrão do sandbox. A simulação é desativada por padrão e o painel fica visível somente em pedidos pendentes quando a API indica que o recurso está disponível.

No diretório `frontend/`, use `npm test -- --watch=false` para os testes do checkout, `npm run lint` para o ESLint, `npm run format:check` para a formatação e `npm run build` para o build de produção.

O GitHub Actions roda a cada push e pull request. Ele verifica Maven, Angular e o histórico com Gitleaks. Também sobe o Compose e confere a loja, a saúde da API, o catálogo e o Swagger UI pelo Nginx. O CI usa valores fictícios e dispensa acesso ao sandbox. [Execuções do CI](https://github.com/Aylan-Moura/Teste-Tecnico_Juntossefaz/actions)

## Formatação e verificação

O `.editorconfig` padroniza UTF-8, LF, indentação e nova linha final. Antes de commitar, execute `git diff --cached --check` para verificar espaços inválidos nas alterações preparadas. O Checkstyle Java roda no `verify` do Maven.

## Verificações de segurança

Por padrão, sirva o Angular e a API na mesma origem. Se precisar permitir CORS, configure `CORS_ALLOWED_ORIGIN` com a origem exata do front-end, como `http://localhost:4200`, sem barra final. Por endereço e por instância, os limites padrão são de 10 escritas de conta por minuto (cadastro e login) e 30 de checkout por minuto (criação e simulação). Ao receber `429`, aguarde os segundos indicados em `Retry-After`. Atrás de um proxy, a API usa o endereço da conexão recebida. A configuração do proxy deve preservar a origem da requisição e tratar o endereço do cliente na borda. Se o proxy terminar TLS e falar por HTTP com a API, configure a origem pública em `CORS_ALLOWED_ORIGIN`, use cookie de sessão `Secure` e aplique HSTS na borda.

Na raiz, execute `gitleaks git --redact` para verificar o histórico e `gitleaks git --pre-commit --staged --redact` para verificar as alterações preparadas. Execute `npm audit` em `frontend/`.

Em `backend/`, configure `NVD_API_KEY` no ambiente e rode `.\mvnw.cmd -Psecurity-audit verify`. O perfil produz relatórios em `backend/target/` e falha ao encontrar CVSS igual ou superior a 7 nas dependências da aplicação. Para incluir também as dependências de teste, acrescente `'-Dsecurity.audit.skip-test-scope=false'`. Consulte o relatório T11 para ver os achados conhecidos desse modo ampliado. Para usar os arquivos JSON da NVD, acrescente `'-DnvdDatafeedUrl=https://nvd.nist.gov/feeds/json/cve/2.0/nvdcve-2.0-{0}.json.gz'`. O perfil normal de testes continua disponível sem a auditoria.

## Uso de IA

Foi usado **OpenAI Codex** para revisar o plano, preparar o repositório, validar a integração em staging, implementar e testar o fluxo de compra e preparar a documentação de entrega. O objetivo foi acelerar tarefas de implementação e registrar como reproduzir as verificações.

As contribuições incluem o adaptador do gateway, as migrações e a persistência, o checkout idempotente, o formulário Angular, a tela de status, a simulação, a conta e o histórico, a configuração de segurança, Docker Compose, CI e OpenAPI.

A validação registrada inclui criação e aprovação de um Pix no sandbox, testes de contrato com WireMock, testes com PostgreSQL, testes do Angular e verificação da pilha no CI. O registro por tarefa identifica as verificações feitas com o Codex e o estado da revisão pelo candidato, que ainda está pendente no registro. [Registro de uso de IA](docs/ai-usage.md)
