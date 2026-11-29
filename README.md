# Loja digital com checkout Pix

Projeto do desafio Full Stack Júnior da Juntos Se Faz. A aplicação oferece um catálogo de produtos digitais, checkout Pix e acompanhamento do pedido. A integração usa o sandbox Juntos Se Faz, com dados fictícios e sem movimentação de dinheiro.

## Stack

Java 25, Spring Boot 4.2.0 e Maven Wrapper no back-end. PostgreSQL 17 e Flyway cuidam da persistência. O front-end usa Angular 22 e TypeScript 6.

## Estrutura

- `backend/` para a API.
- `frontend/` para a aplicação Angular.
- `docs/` para arquitetura, plano e relatórios.
- `backend/src/test/resources/gateway/` para as fixtures capturadas na T01.

## Ambiente local

Use o arquivo de exemplo para criar a configuração local.

```powershell
Copy-Item .env.example .env
```

Preencha `GATEWAY_TOKEN` com um token de staging e `DB_PASSWORD` com a senha do PostgreSQL local. O back-end usará `GATEWAY_BASE_URL` para o sandbox, `DB_URL` e `DB_USER` para o banco, `CORS_ALLOWED_ORIGIN` para a origem do front-end e `SIMULATION_ENABLED` para o painel de simulação. Mantenha o `.env` local e use dados fictícios.

## Rodar com Docker Compose

Com Docker e Compose disponíveis, copie o `.env.example` como indicado acima. Preencha `GATEWAY_TOKEN` com o token de staging e escolha uma senha para `DB_PASSWORD`. O Compose define o endereço interno do banco automaticamente.

```powershell
docker compose up --build --wait
```

Abra [a loja em localhost:8080](http://localhost:8080) e confira [a saúde da API](http://localhost:8080/actuator/health). O Nginx serve o Angular e encaminha as chamadas de API na mesma origem. A porta publicada fica restrita à máquina local. Use `docker compose logs -f` para acompanhar os serviços e `docker compose down` para encerrá-los. O volume nomeado preserva o banco entre execuções.

O GitHub Actions roda a cada push e pull request. Ele executa as verificações do Maven e do Angular, verifica o histórico com Gitleaks e confere a página inicial, a saúde da API e o catálogo na pilha do Compose. Essa verificação usa valores fictícios e dispensa acesso ao sandbox.

## Rodar e testar o back-end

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

## Rodar e testar o front-end

Com Node.js 24.15 ou mais recente na linha 24 e o back-end em execução na porta 8080, rode os comandos abaixo a partir da raiz.

```powershell
Set-Location frontend
npm ci
npm start
```

Abra `http://localhost:4200`, escolha um produto e use nome e e-mail fictícios para gerar um Pix de teste. O servidor de desenvolvimento encaminha `/api` para a porta 8080. A confirmação exibe o código Pix e atualiza o status automaticamente a cada três segundos enquanto o pedido estiver pendente.

Para testar os quatro desfechos pelo painel, inicie o back-end com `SIMULATION_ENABLED=true` e use a URL padrão do sandbox. A simulação é desativada por padrão e o painel fica visível somente em pedidos pendentes quando a API indica que o recurso está disponível.

No diretório `frontend/`, use `npm test -- --watch=false` para os testes do checkout, `npm run lint` para o ESLint, `npm run format:check` para a formatação e `npm run build` para o build de produção.

## Formatação e verificação

O `.editorconfig` padroniza UTF-8, LF, indentação e nova linha final. Antes de commitar, execute `git diff --cached --check` para verificar espaços inválidos nas alterações preparadas. O Checkstyle Java roda no `verify` do Maven.

## Verificações de segurança

Por padrão, sirva o Angular e a API na mesma origem. Se precisar permitir CORS, configure `CORS_ALLOWED_ORIGIN` com a origem exata do front-end, como `http://localhost:4200`, sem barra final. Por endereço e por instância, os limites padrão são de 10 escritas de conta por minuto (cadastro e login) e 30 de checkout por minuto (criação e simulação). Ao receber `429`, aguarde os segundos indicados em `Retry-After`. Atrás de um proxy, a API usa o endereço da conexão recebida. A configuração do proxy deve preservar a origem da requisição e tratar o endereço do cliente na borda. Se o proxy terminar TLS e falar por HTTP com a API, configure a origem pública em `CORS_ALLOWED_ORIGIN`, use cookie de sessão `Secure` e aplique HSTS na borda.

Na raiz, execute `gitleaks git --redact` para verificar o histórico e `gitleaks git --pre-commit --staged --redact` para verificar as alterações preparadas. Execute `npm audit` em `frontend/`.

Em `backend/`, configure `NVD_API_KEY` no ambiente e rode `.\mvnw.cmd -Psecurity-audit verify`. O perfil produz relatórios em `backend/target/` e falha ao encontrar CVSS igual ou superior a 7 nas dependências da aplicação. Para incluir também as dependências de teste, acrescente `'-Dsecurity.audit.skip-test-scope=false'`. Consulte o relatório T11 para ver os achados conhecidos desse modo ampliado. Para usar os arquivos JSON da NVD, acrescente `'-DnvdDatafeedUrl=https://nvd.nist.gov/feeds/json/cve/2.0/nvdcve-2.0-{0}.json.gz'`. O perfil normal de testes continua disponível sem a auditoria.

## Uso de IA

O Codex auxiliou na revisão do plano, na validação do sandbox, na preparação do repositório e na implementação do back-end. Consulte o [registro de uso de IA](docs/ai-usage.md) para ver as contribuições, verificações e o estado da revisão pelo candidato.
