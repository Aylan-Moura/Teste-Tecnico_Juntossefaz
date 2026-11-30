# T15 — Revisão final da entrega

## Critérios do desafio

| Critério | Peso | Evidência conferida |
| --- | --- | --- |
| Funcionalidade | 25% | Catálogo, criação e consulta do Pix, idempotência, atualização de status e quatro desfechos simulados. Testes de integração também cobrem o histórico e a autorização por conta. |
| Integração com o gateway | 25% | A T01 registrou criação e aprovação no staging da Juntos Se Faz. A T05 cobriu o contrato, os erros e o timeout com WireMock. |
| Organização e qualidade | 20% | Angular e API Spring Boot em diretórios separados, migrações Flyway, adaptador do gateway e fluxo reproduzível com Docker Compose. A execução candidata passou nos três jobs do CI. |
| Segurança e validação | 10% | Validação no servidor, preço do catálogo, autorização de pedidos, cookies de sessão com proteção CSRF, limite de requisições e Gitleaks no CI. O arquivo `.env` está no ignore e o exemplo deixa as credenciais em branco. |
| Experiência do usuário | 10% | Catálogo responsivo, formulário com validação, feedback de carregamento e erros, status anunciado na interface. A T08 registrou a verificação no Edge em 360 e 1440 pixels com gateway fake. |
| Documentação | 10% | README com execução, configuração, integração e uso de IA. Swagger UI e contrato OpenAPI verificados pelo Nginx no CI. |

[Enunciado do desafio](https://github.com/juntosefaz/Testevagajunior) · [Achados do sandbox](../gateway-findings.md) · [CI do README de entrega](https://github.com/Aylan-Moura/Teste-Tecnico_Juntossefaz/actions/runs/46307236036)

## Escopo da verificação

A revisão conferiu a execução do CI da versão candidata, as suítes existentes e as evidências registradas nas tarefas anteriores. A verificação ao vivo de criação e aprovação ocorreu na T01. O CI atual cobre a aplicação com respostas controladas do gateway.

## Pendências de entrega

- A publicação pública é um diferencial opcional. O repositório não registra uma implantação e o ambiente desta revisão não disponibiliza uma credencial de staging para publicar a aplicação.
- A T09 mantém o webhook condicionado à confirmação do contrato de entrega e assinatura pelo gateway.
- O candidato ainda precisa registrar a própria revisão do código e do fluxo antes de declarar essa etapa cumprida. [Registro de uso de IA](../ai-usage.md)

## Uso de IA

O Codex comparou a versão candidata com os critérios do desafio e registrou as evidências e pendências.
