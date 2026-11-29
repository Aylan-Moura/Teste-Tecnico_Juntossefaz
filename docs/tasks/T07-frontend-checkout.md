# T07 — Catálogo e checkout no Angular

Data da tarefa — 29/11/2026

## Objetivo

Entregar uma interface responsiva para escolher um produto do catálogo e criar um pedido Pix com dados fictícios.

## Implementação

- Angular 22 com formulário reativo para nome e e-mail. O catálogo tem estados de carregamento, erro com opção de tentar novamente e lista vazia.
- O navegador mostra o preço do catálogo em reais. O POST envia o produto escolhido, os dados validados do pagador e o método Pix. O back-end calcula o valor do pedido.
- A tela bloqueia novos envios durante a requisição, usa uma chave UUID v4 por conjunto de dados e reaproveita a chave nas repetições enquanto a página está aberta.
- A confirmação mostra o identificador do pedido e o código Pix de teste. O servidor de desenvolvimento encaminha os caminhos `/api` para o back-end na porta 8080.

## Verificações

Os testes foram escritos sobre o projeto inicial e falharam porque o formulário e o fluxo de checkout ainda não existiam. Com a implementação, os cinco testes passaram. Eles cobrem catálogo, recuperação de falha, validação, criação, bloqueio de envio simultâneo e reutilização da chave.

O build de produção, o ESLint, o Prettier e a verificação de tipos passaram. O fluxo de seleção, envio, confirmação e retorno ao catálogo foi exercitado no Edge em 360 e 1440 pixels, pelo proxy local e com uma API simulada.

## Próxima tarefa

T08, tela de status com polling e painel de simulação.

## Uso de IA

O Codex escreveu os testes, implementou as telas e verificou o checkout. Revisão do candidato pendente.
