# Uso de IA (base para a seção obrigatória do README)

O desafio exige: ferramentas usadas, etapas, trechos gerados, finalidade e como o código foi revisado, validado e testado.

| Tarefa | Ferramenta | O que a IA fez | O que eu revisei/alterei | Como validei |
|---|---|---|---|---|
| Planejamento | (ex.: Claude) | Arquitetura, requisitos, plano de tarefas | Escolhi stack e escopo | Revisão do documento |
| T01 | Codex | Consultou documentação, executou testes no sandbox e registrou fixtures | Revisão do candidato pendente | Respostas HTTP 201 e 200 observadas e campos das fixtures conferidos |
| T00 | Codex | Preparou pastas, regras Git, formatação e README | Revisão do candidato pendente | Verificou arquivos ignorados e espaços inválidos no diff |
| T02 | Codex | Gerou a base no Spring Initializr e implementou testes, validação, logs, erros e health | Revisão do candidato pendente | Verificou falhas iniciais, Maven verify e health local |
| T03 | Codex | Escreveu migrações, entidades JPA, repositórios e testes de integração | Revisão do candidato pendente | Confirmou a falha inicial e executou Maven verify com PostgreSQL local 17.12 |
| T04 | Codex | Implementou validação dos centavos, transições e mapeamento de status | Revisão do candidato pendente | Executou testes de domínio e validou a persistência no PostgreSQL 17.12 |
| T05 | Codex | Implementou a interface, os adaptadores, a tradução de erros e os testes WireMock | Revisão do candidato pendente | Testou com fixtures da T01, respostas simuladas e PostgreSQL local |
| T06 | Codex | Implementou catálogo, checkout, idempotência e consulta protegida | Revisão do candidato pendente | Testou a API HTTP com PostgreSQL local e gateway simulado, incluindo concorrência e timeout |
| T07 | Codex | Implementou o front Angular, o catálogo, o formulário de checkout e os testes | Revisão do candidato pendente | Executou testes, lint, verificação de tipos e build. Conferiu o fluxo no Edge com uma API simulada e o proxy local |
| T08 | Codex | Implementou o acompanhamento do pedido, o painel de simulação e a persistência dos desfechos | Revisão do candidato pendente | Executou Maven com PostgreSQL, testes Angular e um fluxo completo no Edge com o gateway fake |
| T09 | Codex | Revisou a documentação do sandbox e registrou a decisão sobre webhooks | Revisão do candidato pendente | Conferiu as operações do recurso e a ausência de um contrato público de entrega e assinatura |
| T10 | Codex | Implementou cadastro, sessão e histórico de pedidos com autorização | Revisão do candidato pendente | Executou Maven com PostgreSQL, testes e verificações Angular, e o fluxo de conta no Edge com gateway fake |
| T11 | Codex | Implementou cabeçalhos, CORS, rate limit e perfil de auditoria | Revisão do candidato pendente | Executou testes, scanners e verificação de conta pelo proxy Angular |
| T12 | Codex | Criou as imagens, a configuração do Nginx e do Compose, o workflow e o smoke test | Revisão do candidato pendente | Validou o modelo do Compose e o workflow com actionlint e configurou o smoke test no GitHub Actions |
| T13 | Codex | Gerou o contrato OpenAPI, integrou o Swagger UI e documentou autenticação e erros | Revisão do candidato pendente | Criou o teste HTTP de documentação e acrescentou verificações pelo Nginx ao CI |
| T14 | Codex | Revisou o README para a equipe avaliadora e consolidou as instruções de uso e o registro de IA | Revisão do candidato pendente | Conferiu o conteúdo contra as seções 8 e 10 do desafio e comparou a configuração com o código e o `.env.example` |
| T15 | Codex | Consolidou a revisão final por critério e registrou as pendências de entrega | Revisão do candidato pendente | Conferiu os três jobs do CI, as suítes existentes e as evidências das tarefas anteriores |
| T16 | Codex | Redesenhou a loja Angular e organizou catálogo, checkout e conta em abas | Revisão do candidato pendente | Executou testes, lint, formatação e build. Conferiu o checkout no Edge em 360 e 1440 pixels com respostas simuladas |
| T17 | Codex | Implementou autenticação obrigatória, carrinho e armazenamento dos itens do pedido | Revisão do candidato pendente | Acrescentou testes de login, carrinho, total do servidor, idempotência e histórico |
| T18 | Codex e ImageGen | Aplicaram o nome Loja Moura e criaram a imagem de fundo da tela de acesso | Revisão do candidato pendente | Conferiu a tela de login e cadastro no navegador e executou as verificações do Angular |
