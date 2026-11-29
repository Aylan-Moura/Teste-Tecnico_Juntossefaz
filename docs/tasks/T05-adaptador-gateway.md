# T05 — Adaptador do gateway

Data: 29/11/2026

## Objetivo

Implementar a chamada ao gateway de staging e disponibilizar um fake para os testes do fluxo de pagamentos.

## O que foi feito

- A interface PaymentGateway oferece criação de Pix e as ações de simulação approve, decline, cancel e expire.
- JuntosSeFazGateway usa RestClient e autenticação Bearer. Converte long em centavos para BigDecimal com duas casas na requisição ao gateway.
- O adaptador tem timeout de conexão de dois segundos e de leitura de cinco segundos. Ele faz uma tentativa por operação. Um limitador em memória aceita até 120 tentativas em uma janela móvel de 60 segundos por instância.
- A API traduz erros do gateway para ProblemDetail com request ID. Falhas de autenticação, rejeições e respostas inválidas retornam 502. Indisponibilidade e limite retornam 503. Timeout retorna 504.
- O FakePaymentGateway fica nas fontes de teste e simula os quatro desfechos sem rede. As fixtures da T01 ficam nas fontes de recursos de teste do módulo backend.

## Testes e resultado

A primeira execução falhou na compilação porque os tipos do adaptador ainda não existiam. Depois da implementação, Maven clean verify passou com 93 testes e zero violações de Checkstyle. Os testes WireMock conferiram as requisições de Pix e simulação com as fixtures da T01. Também cobriram 401, 422, 429, 503, timeout, respostas incompletas, ID divergente e status desconhecido com respostas simuladas. As demais verificações cobriram o fake, o limite por instância e o ProblemDetail da API.

A integração com PostgreSQL rodou em uma instância local 17.12. Os testes desta tarefa usaram WireMock e o fake para o gateway. As observações ao vivo disponíveis seguem sendo as registradas na T01.

## Próxima tarefa

T06, com catálogo, criação idempotente e consulta local de pedidos. O controle do painel de simulação entra na T08. Webhooks dependem da confirmação de entrega de eventos.

## Uso de IA

Codex implementou o adaptador e o fake, criou e executou os testes e registrou os resultados. Revisão do candidato pendente.
