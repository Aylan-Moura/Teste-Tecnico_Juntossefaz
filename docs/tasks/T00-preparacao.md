# T00 — Preparação do repositório

Data: 29/11/2026

## Objetivo

Preparar o repositório independente para receber a API e o front-end.

## Entregáveis

- Pastas versionadas backend/ e frontend/.
- .gitignore para credenciais, dependências e arquivos gerados.
- .editorconfig e regras de espaços do Git para formatação inicial.
- README.md inicial com setup, estrutura e registro de IA.

## Verificação

O teste de git check-ignore identificou que .env não era protegido antes da mudança. Após o ajuste, .env, variantes locais e saídas de build foram ignorados e .env.example continuou versionado. A verificação git diff --cached --check passou.

## Próxima tarefa

T02, fundação do back-end. Os linters de Java e TypeScript serão conectados ao inicializar os respectivos projetos. As fixtures da T01 permanecem no caminho já documentado.

## Uso de IA

Codex criou a estrutura, as regras de Git e o README inicial, e executou as verificações. Revisão do candidato pendente.
