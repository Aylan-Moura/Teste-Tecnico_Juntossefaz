# T01 — Validar a integração com o sandbox

Data: 29/11/2026

## Objetivo

Verificar o contrato mínimo de criação e aprovação de Pix antes de implementar o adaptador.

## Resultado

- Criação autenticada com dados fictícios: HTTP 201, pending, código Pix simulado e valor 39.9 BRL.
- Aprovação autenticada pelo identificador retornado: HTTP 200, approved, mesmo ID.
- Fixtures JSON validadas para status, ID, ambiente, valor e código Pix.
- A execução usou PowerShell. Os campos registrados nas fixtures foram selecionados das respostas observadas.

## Pendências

Entrega de webhooks e demais desfechos sem confirmação ao vivo. As pendências de preparação da T00 seguem abertas. A próxima etapa de implementação é a T02, após regularizar a T00.

## Uso de IA

Codex consultou a documentação oficial, executou os dois testes no sandbox e registrou os resultados. A validação automatizada conferiu os campos das fixtures. Revisão do candidato pendente.
