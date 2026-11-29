# T06 — Checkout e consulta de pedidos

Data: 29/11/2026

## Objetivo

Entregar o catálogo e o fluxo HTTP de criação e consulta de pedidos Pix.

## O que foi feito

- GET /api/products lista o catálogo ativo e os preços em centavos.
- POST /api/orders valida produto, nome, e-mail e método Pix. O preço vem do catálogo. A criação devolve 201 e o Location do pedido.
- A reserva da chave e do pedido é confirmada no banco antes da chamada externa. A chave UUID v4 é armazenada em hash, junto com uma impressão do conteúdo validado. O nome e o e-mail ficam fora dos registros de checkout e da requisição ao gateway.
- Repetir uma chave concluída devolve 200 com o pedido atual. Dados diferentes e processamento pendente retornam 409. Uma falha conhecida do gateway é registrada e devolvida em futuras requisições com a mesma chave.
- GET /api/orders/{id} lê do PostgreSQL e exige a chave original. A consulta devolve 404 quando o pedido ou a chave são incompatíveis.
- A migração V3 registra o resultado do checkout. Pedido e pagamento mudam de estado na mesma transação.

## Testes e resultado

Antes da implementação, as quatro verificações HTTP falharam porque as rotas ainda retornavam 404. Depois da implementação, Maven clean verify passou com 98 testes e zero violações de Checkstyle. Cinco dos testes usaram HTTP, PostgreSQL local 17.12 e um gateway simulado para verificar catálogo, validação, consulta protegida, repetição, concorrência, timeout e aprovação imediata.

O JAR aplicou a migração V3 sobre um banco que já tinha V1 e V2. A consulta HTTP retornou os três produtos existentes.

## Limitação conhecida

Se o processo parar depois de reservar o pedido e antes de registrar a resposta, a reserva permanece em processamento. A mesma chave retorna 409 e impede uma segunda chamada automática. A confirmação ou recuperação desse caso depende de uma política futura de reconciliação.

## Próxima tarefa

T07, catálogo e formulário de checkout no Angular.

## Uso de IA

Codex escreveu e executou os testes, implementou os endpoints e a persistência, e atualizou a documentação. Revisão do candidato pendente.
