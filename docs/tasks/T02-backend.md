# T02 — Fundação do back-end

Data: 29/11/2026

## Objetivo

Inicializar a API e estabelecer o contrato de configuração, saúde e tratamento de erros.

## O que foi feito

- Criado o módulo Maven em backend com Spring Initializr, Spring Boot 4.2.0, Java 25 e Maven Wrapper.
- Validadas as propriedades do gateway na inicialização. A URL deve usar HTTPS e o token deve ser preenchido no ambiente do processo.
- Criado um UUID de correlação a cada requisição. Ele aparece no cabeçalho X-Request-Id, nos logs JSON e nos erros ProblemDetail. Erros inesperados retornam uma mensagem genérica.
- Publicado apenas o health no Actuator, com detalhes internos desabilitados. Configurado Checkstyle no Maven verify.

## Testes e resultados

A primeira execução teve seis testes, com quatro falhas de asserção e um erro de cabeçalho ausente. Os resultados mostraram que ainda faltavam as validações, o formato ProblemDetail e o identificador de requisição. Após a implementação, a suíte passou com seis testes. O Checkstyle encontrou um arquivo em CRLF. Após normalizar para LF, a verificação completa passou.

O JAR empacotado foi iniciado com token fictício e retornou HTTP 200 e UP em /actuator/health. O mesmo request ID foi observado no cabeçalho e no log JSON.

## Próxima tarefa

T03, com PostgreSQL, migrações Flyway e testes de integração. O health da T02 verifica somente o processo da API.

## Uso de IA

Codex gerou a base, escreveu e executou os testes, implementou a configuração e documentou o módulo. Revisão do candidato pendente.
