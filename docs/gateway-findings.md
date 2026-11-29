# Achados do gateway

Validação autenticada em 29/11/2026 no staging, com dados fictícios e sem movimentação financeira.

| Operação | Resultado observado | Fixture |
|---|---|---|
| Criar Pix com valor 39,90 BRL, método pix e referência fictícia | HTTP 201, status pending, amount 39.9, ID no formato payments_ seguido de 16 dígitos hexadecimais neste teste, timestamp UTC e pix_code simulado | [create-pix-201.json](../backend/src/test/resources/gateway/create-pix-201.json) |
| Aprovar o Pix pelo ID retornado na criação | HTTP 200, status approved, mesmo ID e timestamp UTC da ação | [approve-payment-200.json](../backend/src/test/resources/gateway/approve-payment-200.json) |

Os arquivos registram os campos selecionados das respostas observadas. A resposta de aprovação registrada contém ID e status. O adaptador pode usar esses campos para aplicar a transição PENDING → PAID. O valor de 39.9 na criação equivale a 3990 centavos.

A documentação do sandbox descreve operações sem persistência e limite de 120 requisições por minuto por IP. A consulta de status da aplicação usará o banco local. [Referência oficial](https://www.juntosefaz.com.br/gateway/docs)

## Pontos em aberto

- Na T09, a referência oficial descreveu `POST /webhooks` como criação de uma resposta simulada sem persistência. A referência lista `url` como campo genérico, sem descrever o registro de um destino, a entrega de eventos de pagamento ou a assinatura. A entrega segue sem confirmação. [Documentação oficial](https://www.juntosefaz.com.br/gateway/docs)
- Recusa, cancelamento, expiração, erros HTTP e timeouts permanecem sem observação ao vivo. A T05 cobriu esses casos com respostas simuladas do WireMock.
- Para o MVP, usar apenas Pix. A aplicação deve informar que o código retornado é de teste.
