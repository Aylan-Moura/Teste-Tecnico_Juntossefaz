# T12 — Docker Compose e CI

Data de implementação 29/11/2026.

## Entrega

- `compose.yaml` reúne PostgreSQL 17.12, Spring Boot e Nginx, com volume para o banco e verificações de saúde para ordenar a inicialização.
- Os Dockerfiles compilam a aplicação em estágios separados. As imagens finais servem o Angular e executam a API com usuários sem privilégios de root. Os contextos de compilação incluem apenas os arquivos necessários.
- O Nginx publica a loja em `localhost:8080`, preserva o host nos pedidos da API e resolve o endereço interno do back-end novamente quando o container é recriado. O navegador usa a mesma origem para a loja e a API, inclusive para os cookies de sessão e CSRF.
- O workflow roda em push e pull request. O back-end usa Maven Verify com Checkstyle e Testcontainers. O front-end roda lint, formatação, testes e build. A verificação com Gitleaks cobre o histórico disponível.

## Testes

O smoke test confere o HTML do Angular, o status `UP` da API e os três produtos carregados pelo Flyway, sempre pelo Nginx. O teste foi definido antes da configuração dos serviços. A checagem inicial confirmou que a definição do Compose ainda faltava. O smoke usa credenciais fictícias e não cria pagamentos.

A configuração passou em `docker compose config` e o workflow passou no `actionlint`. A máquina Windows estava sem daemon Docker. No GitHub Actions, os três jobs passaram, incluindo a subida da pilha e o smoke test pelo Nginx. [Execução do CI](https://github.com/Aylan-Moura/Teste-Tecnico_Juntossefaz/actions/runs/46303943798)

No Windows, o checkout do Git aplicava CRLF no front-end, causando falha de formatação. O `.gitattributes` passou a exigir os finais de linha LF que o Prettier já usava.

## Próxima etapa

T13 para documentação interativa da API.

## Uso de IA

O Codex escreveu e revisou a configuração e os testes da infraestrutura. A revisão pelo candidato está pendente.
