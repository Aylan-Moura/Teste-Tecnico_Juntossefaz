# Loja digital com checkout Pix

Projeto do desafio Full Stack Júnior da Juntos Se Faz. A aplicação oferecerá um catálogo de produtos digitais, checkout Pix e consulta de status do pedido. A integração usa o sandbox Juntos Se Faz, com dados fictícios e sem movimentação de dinheiro.

## Stack planejada

Java, Spring Boot e Maven no back-end. Angular e TypeScript no front-end. PostgreSQL com Flyway para persistência.

## Estrutura

- `backend/` para a API.
- `frontend/` para a aplicação Angular.
- `docs/` para arquitetura, plano e relatórios.
- `src/test/resources/gateway/` para as fixtures capturadas na T01.

## Ambiente local

Use o arquivo de exemplo para criar a configuração local.

```powershell
Copy-Item .env.example .env
```

Preencha `GATEWAY_TOKEN` com um token de staging e `DB_PASSWORD` com a senha do PostgreSQL local. O back-end usará `GATEWAY_BASE_URL` para o sandbox, `DB_URL` e `DB_USER` para o banco, `CORS_ALLOWED_ORIGIN` para a origem do front-end e `SIMULATION_ENABLED` para o painel de simulação. Mantenha o `.env` local e use dados fictícios.

O projeto ainda está na fase de preparação. Os comandos de build, teste e execução serão incluídos quando a API e a interface forem inicializadas.

## Formatação e verificação

O `.editorconfig` padroniza UTF-8, LF, indentação e nova linha final. Antes de commitar, execute `git diff --cached --check` para verificar espaços inválidos nas alterações preparadas. A configuração de lint Java e TypeScript acompanha os respectivos projetos.

## Uso de IA

O Codex auxiliou na revisão do plano, na validação do sandbox e na preparação do repositório. Consulte o [registro de uso de IA](docs/ai-usage.md) para ver as contribuições, verificações e o estado da revisão pelo candidato.
