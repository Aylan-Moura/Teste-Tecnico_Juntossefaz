# Contexto do projeto (atualize ao fim de cada tarefa)

Projeto: mini loja de produtos digitais com checkout Pix, para o desafio técnico Full Stack Júnior (juntosefaz/Testevagajunior).
Gateway: Juntos Se Faz (staging). Sandbox sem persistência. Base: https://www.juntosefaz.com.br/gateway/api/v1
Stack: Java (LTS) + Spring Boot, Angular, PostgreSQL, Flyway, Docker Compose, GitHub Actions.
Prazo do desafio: 3 dias úteis. Repositório novo e independente (NÃO é fork).

## Estado atual
- T06: catálogo, criação idempotente e consulta protegida de pedidos no banco local.
- T05: adaptador RestClient, fake e contrato do gateway com WireMock.
- T04: centavos em long, máquina de estados e mapeamento de status implementados.
- T03: migrações Flyway, catálogo inicial e repositórios JPA em PostgreSQL.
- T02: fundação Spring Boot, configuração validada, logs com request ID, ProblemDetail e health.
- T01: criação e aprovação de Pix validadas; fixtures registradas.
- T00: estrutura, proteção do ambiente, formatação e README inicial concluídos.

## Decisões importantes
- Persistir status localmente e aplicar a transição PENDING → PAID após aprovação no sandbox.

## Pegadinhas já descobertas
- Ver docs/gateway-findings.md (resumo aqui quando houver)

## Como rodar e testar
- Em backend, use o Maven Wrapper com verify para compilar, rodar Checkstyle e testar a persistência. Use Docker ou as variáveis TEST_DB_* conforme o README.

## Próxima tarefa
- T07: integrar o catálogo e o formulário de checkout no Angular.

## Riscos abertos
- Webhooks do gateway: não confirmado se existe entrega real (validar na T01)
