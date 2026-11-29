# T10 — Autenticação e histórico

Data da tarefa — 29/11/2026

## Implementação

- O Spring Security mantém a sessão em um cookie HttpOnly com SameSite=Lax. O login renova a identificação da sessão e o token CSRF. O logout invalida a sessão. O back-end guarda apenas o hash BCrypt da senha e normaliza o e-mail para o cadastro e o login.
- A migração V4 cria a tabela de contas e adiciona a referência opcional do dono em pedidos. O servidor associa novos pedidos à conta da sessão. Pedidos anteriores e compras como visitante mantêm o acesso pela chave original do checkout.
- O histórico retorna até 20 pedidos por página e inclui produto, valor em centavos, data e status. A consulta, a repetição da criação e a simulação verificam a conta antes de retornar ou alterar um pedido que tenha dono. A simulação continua exigindo a chave original.
- A seção Minha conta permite cadastrar, entrar, sair e consultar o histórico. Se a sessão expirar durante a criação de um pedido de conta, a API pede que a pessoa entre novamente.

## Verificações

O teste de integração começou com HTTP 405 na consulta de histórico, antes de a rota existir. O teste Angular começou com erro de compilação pela ausência do componente de conta.

O Maven `verify` passou com 106 testes e zero violações de Checkstyle, usando PostgreSQL 17.12 local. O teste HTTP cobre CSRF, cadastro duplicado, login inválido, acesso de outra conta, logout, histórico e checkout com sessão expirada. Os nove testes Angular, a checagem de tipos, o ESLint, o Prettier e o build de produção passaram.

No Edge, em larguras de 360 e 1440 pixels, o fluxo real entre Angular, Spring e PostgreSQL confirmou cadastro, login, criação e aprovação de Pix, histórico, restauração da sessão após recarregar a página e logout. O teste usou o gateway fake.

## Próxima tarefa

T11, revisão de segurança. A integração de webhooks continua condicionada à confirmação do provedor.

## Uso de IA

O Codex escreveu e executou os testes, implementou a autenticação e o histórico, verificou o fluxo no Edge e atualizou a documentação. Revisão do candidato pendente.
