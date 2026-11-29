# T09 — Webhooks

Data da revisão — 29/11/2026

## Resultado

A referência oficial descreve o sandbox como um ambiente sem persistência. O `POST /webhooks` retorna um exemplo de recurso simulado. A API aceita `url` como campo genérico, mas a documentação pública não descreve cadastro de destinos, entrega de eventos de pagamento, identificador de evento ou verificação de assinatura. [Referência oficial da API](https://www.juntosefaz.com.br/gateway/docs)

A T01 observou as respostas síncronas de criação e aprovação de Pix. A T09 foi uma revisão documental, sem ensaio autenticado de entrega. A condição de implementação do plano permanece sem confirmação. O fluxo da T08 continua usando a resposta do sandbox para aplicar o desfecho e o PostgreSQL para consultar o estado.

## Retomada

Retomar a implementação quando o provedor confirmar a entrega e fornecer o formato do evento e a regra de assinatura. O próximo item do plano é a T10.

## Verificação

Revisão da documentação e dos registros do projeto. Alteração restrita à documentação.
