# T13 — Documentação interativa da API

Data de implementação 29/11/2026.

## Entrega

- Swagger UI em `/swagger-ui.html` e contrato OpenAPI em `/v3/api-docs` e `/v3/api-docs.yaml`, tanto na API direta quanto pelo Nginx do Compose.
- O contrato cobre catálogo, checkout Pix, consulta, histórico, simulação e conta. Documenta a chave de idempotência, sessão, CSRF e respostas ProblemDetail com exemplos. A rota de logout é descrita explicitamente porque é atendida por um filtro do Spring Security.
- O Swagger UI usa os cookies da mesma origem. A política de conteúdo do Swagger permite seus scripts locais e estilos. A API e o contrato OpenAPI mantêm a política restritiva.
- O README inclui os endereços e o procedimento para testar com dados fictícios.

## Verificação

O teste HTTP começou com falha 404 na página do Swagger. Após a integração, validou a página, um arquivo JavaScript, a configuração do Swagger, o contrato e as políticas de conteúdo. O CI também verifica a documentação pelo Nginx da pilha do Compose.

## Próxima etapa

T14 para finalizar o README de entrega.

## Uso de IA

O Codex implementou a documentação e as verificações. A revisão pelo candidato está pendente.
