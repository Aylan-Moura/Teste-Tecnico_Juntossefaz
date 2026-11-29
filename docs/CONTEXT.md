# Contexto do projeto (atualize ao fim de cada tarefa)

Projeto: mini loja de produtos digitais com checkout Pix, para o desafio técnico Full Stack Júnior (juntosefaz/Testevagajunior).
Gateway: Juntos Se Faz (staging). Sandbox sem persistência. Base: https://www.juntosefaz.com.br/gateway/api/v1
Stack: Java (LTS) + Spring Boot, Angular, PostgreSQL, Flyway, Docker Compose, GitHub Actions.
Prazo do desafio: 3 dias úteis. Repositório novo e independente (NÃO é fork).

## Estado atual
- T01: criação e aprovação de Pix validadas; fixtures registradas.
- T00: estrutura, proteção do ambiente, formatação e README inicial concluídos.

## Decisões importantes
- Persistir status localmente e aplicar a transição PENDING → PAID após aprovação no sandbox.

## Pegadinhas já descobertas
- Ver docs/gateway-findings.md (resumo aqui quando houver)

## Como rodar e testar
- A aplicação ainda não foi inicializada. O relatório da T01 registra os testes do sandbox.

## Próxima tarefa
- T02: iniciar a fundação do back-end.

## Riscos abertos
- Webhooks do gateway: não confirmado se existe entrega real (validar na T01)
