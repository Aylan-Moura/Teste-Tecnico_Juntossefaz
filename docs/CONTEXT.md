# Contexto do projeto (atualize ao fim de cada tarefa)

Projeto: mini loja de produtos digitais com checkout Pix, para o desafio técnico Full Stack Júnior (juntosefaz/Testevagajunior).
Gateway: Juntos Se Faz (staging). Sandbox sem persistência. Base: https://www.juntosefaz.com.br/gateway/api/v1
Stack: Java (LTS) + Spring Boot, Angular, PostgreSQL, Flyway, Docker Compose, GitHub Actions.
Prazo do desafio: 3 dias úteis. Repositório novo e independente (NÃO é fork).

## Estado atual
- T18: identidade Loja Moura e imagem de fundo responsiva na tela de login e cadastro.
- T17: login obrigatório antes do catálogo e carrinho com checkout Pix único para os itens.
- T16: interface redesenhada com abas responsivas para Catálogo, Checkout Pix e Minha conta.
- T15: revisão final registrada com evidências por critério. Deploy opcional e revisão pessoal do candidato seguem pendentes.
- T14: README de entrega revisado contra o enunciado do desafio, com roteiro de avaliação, configuração, integração e uso de IA.
- T13: documentação interativa com springdoc-openapi e Swagger UI, disponível na API e pelo Nginx do Compose.
- T12: Docker Compose com PostgreSQL, API Spring Boot e Angular servido por Nginx. Workflow do GitHub Actions para testes, lint, build, Gitleaks e smoke test da pilha.
- T11: cabeçalhos de segurança, CORS por origem exata, limites por endereço e verificações de dependências e segredos. Consulte o relatório da tarefa.
- T10: cadastro, login e logout com Spring Security, histórico paginado e autorização dos pedidos pelo dono da conta. O checkout anônimo segue disponível.
- T09: revisão documental concluída. A implementação do receptor fica condicionada à confirmação de entrega de eventos pelo sandbox.
- T08: MVP com acompanhamento automático do pedido e painel de simulação habilitado apenas para o sandbox.
- T07: catálogo responsivo e checkout Pix em Angular, com formulário reativo, feedback de carregamento e exibição do Pix simulado.
- T06: catálogo, criação idempotente e consulta protegida de pedidos no banco local.
- T05: adaptador RestClient, fake e contrato do gateway com WireMock.
- T04: centavos em long, máquina de estados e mapeamento de status implementados.
- T03: migrações Flyway, catálogo inicial e repositórios JPA em PostgreSQL.
- T02: fundação Spring Boot, configuração validada, logs com request ID, ProblemDetail e health.
- T01: criação e aprovação de Pix validadas; fixtures registradas.
- T00: estrutura, proteção do ambiente, formatação e README inicial concluídos.

## Decisões importantes
- A sessão usa cookie HttpOnly e proteção CSRF. O pedido recebe o ID da conta autenticada na criação. O histórico consulta somente os pedidos dessa conta.
- Persistir status localmente e aplicar a transição PENDING → PAID após aprovação no sandbox.
- O front usa URLs relativas e proxy local para a API. O checkout reutiliza a chave para os mesmos dados enquanto a página permanece aberta.
- A simulação exige a chave original e serializa operações concorrentes sobre o mesmo pagamento. O status só muda após a confirmação esperada do sandbox.

## Pegadinhas já descobertas
- Ver docs/gateway-findings.md (resumo aqui quando houver)

## Como rodar e testar
- Na raiz, preencha o `.env` a partir do exemplo e use `docker compose up --build --wait`. A loja fica em `http://localhost:8080`.
- Em backend, use o Maven Wrapper com verify para compilar, rodar Checkstyle e testar a persistência. Use Docker ou as variáveis TEST_DB_* conforme o README.

## Próxima tarefa
- Revisão pessoal do candidato e entrega do link do repositório. Retomar a T09 se houver confirmação de entrega e contrato de assinatura.

## Riscos abertos
- A auditoria ampliada da T11 identificou componentes vulneráveis embutidos em ferramentas de teste. Os achados estão no [relatório da T11](tasks/T11-seguranca.md).
- Entrega e assinatura de webhooks seguem sem confirmação. Ver os achados da T09.
