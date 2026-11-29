# Loja digital com checkout Pix

Projeto do desafio Full Stack Júnior da Juntos Se Faz. A aplicação oferecerá um catálogo de produtos digitais, checkout Pix e consulta de status do pedido. A integração usa o sandbox Juntos Se Faz, com dados fictícios e sem movimentação de dinheiro.

## Stack planejada

Java 25, Spring Boot 4.2.0 e Maven Wrapper no back-end. PostgreSQL 17 e Flyway cuidam da persistência. O plano prevê Angular e TypeScript no front-end.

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

## Testes do back-end

No diretório `backend/`, rode `.\mvnw.cmd test` para os testes HTTP e de configuração. Para a suíte completa, rode `.\mvnw.cmd verify` com Docker em execução. O Testcontainers inicia um PostgreSQL 17.12 para as migrações e os testes de persistência. Os testes usam valores fictícios e rodam sem acesso ao gateway.

Para rodar a suíte completa com PostgreSQL local, configure `TEST_DB_URL`, `TEST_DB_USER` e `TEST_DB_PASSWORD` com as credenciais de um banco descartável. A suíte cria um esquema isolado por execução, que permanece nesse banco após os testes. Use `./mvnw` no Linux ou macOS.

## Formatação e verificação

O `.editorconfig` padroniza UTF-8, LF, indentação e nova linha final. Antes de commitar, execute `git diff --cached --check` para verificar espaços inválidos nas alterações preparadas. O Checkstyle Java roda no `verify` do Maven. O lint TypeScript será configurado quando o front-end for inicializado.

## Uso de IA

O Codex auxiliou na revisão do plano, na validação do sandbox, na preparação do repositório e na implementação do back-end. Consulte o [registro de uso de IA](docs/ai-usage.md) para ver as contribuições, verificações e o estado da revisão pelo candidato.
