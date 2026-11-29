# T11 — Segurança

Data da tarefa — 29/11/2026

## Controles implementados

- A API envia Content-Security-Policy, Referrer-Policy e Permissions-Policy, além das proteções de enquadramento e de tipo de conteúdo do Spring Security. HSTS é enviado em conexões HTTPS.
- O CORS aceita uma origem HTTP(S) exata, configurada por `CORS_ALLOWED_ORIGIN`. Por padrão, o Angular e a API trabalham na mesma origem.
- Cadastro e login compartilham a cota padrão de 10 requisições por minuto. Criação e simulação de pedidos compartilham a cota padrão de 30. Cada cota é por endereço de conexão e por instância. O limite usa janela fixa de um minuto e responde com HTTP 429, `Retry-After`, ProblemDetail e identificador de requisição. O Angular orienta a aguardar e preserva a chave de idempotência ao repetir o checkout.
- O limitador mantém no máximo 4.096 endereços por grupo em memória. A API ignora cabeçalhos de encaminhamento. Atrás de um proxy, o limite interno é compartilhado por seus clientes até que a borda aplique uma política própria. O limite de saída para o gateway permanece separado.
- O perfil Maven `security-audit` roda OWASP Dependency-Check 13.0.0 nas dependências da aplicação, gera relatórios HTML e JSON e falha a partir de CVSS 7. A opção `-Dsecurity.audit.skip-test-scope=false` estende a mesma regra às dependências de teste. A inspeção de assemblies .NET fica desabilitada nesse perfil Java.

## Checklist OWASP

| Controle | Evidência ou pendência |
|---|---|
| Acesso e exposição de dados (A01, API1, API3, API5) | Os testes da T10 exercitam isolamento do histórico, autenticação, consulta e simulação entre contas. As respostas usam DTOs e o histórico omite segredos do checkout. |
| Autenticação e proteção de sessão (A04, A07, API2) | BCrypt, cookie HttpOnly, renovação da sessão e CSRF, com limite adicional para login e cadastro. TLS público, cookie Secure e HSTS na borda serão verificados no ambiente de implantação. |
| Configuração e inventário (A02, API8, API9) | Origem CORS exata, cabeçalhos na API e Actuator restrito ao health. Cabeçalhos do serviço estático do Angular e proxy ficam para a T12. |
| Consumo e fluxos sensíveis (A06, API4, API6) | Cotas limitadas por endereço e memória. O checkout também usa idempotência, preço do catálogo e limites do gateway. A proteção distribuída depende da topologia da implantação. |
| Injeção e integração (A05, API7, API10) | DTOs validados, consultas parametrizadas e URL do gateway definida no servidor. O adaptador aplica timeouts e valida respostas. |
| Cadeia de suprimentos e integridade (A03, A08) | Gitleaks, npm audit e perfil Maven documentados. A execução contínua no CI entra na T12. |
| Logs e tratamento de falhas (A09, A10) | Requisições têm identificador de correlação. Testes verificam erros do gateway, respostas genéricas e status 429. A aplicação ainda depende de monitoramento externo para alertas. |

Referências — [OWASP Top 10:2025](https://top10.owasp.org/) e [OWASP API Security Top 10:2023](https://api-security.owasp.org/editions/2023/en/0x11-t10/).

## Verificações

Os novos testes HTTP falharam inicialmente no cabeçalho CSP, no preflight autorizado e no bloqueio por cota. Com a implementação, os testes cobrem CORS permitido e negado, cabeçalhos em HTTP, a cota compartilhada de conta e o bloqueio de checkout mesmo quando a requisição envia um endereço encaminhado diferente. Os testes unitários cobrem expiração da janela e limite de endereços em memória.

O Maven `verify` passou com 112 testes, incluindo PostgreSQL 17.12 local, e zero violações de Checkstyle. Os nove testes Angular, o lint, a formatação, a checagem de tipos e o build de produção passaram. No Edge, o cadastro, o login, a consulta de histórico e o logout funcionaram pelo proxy Angular sem configurar uma origem CORS separada. O teste verificou o CSP na resposta da API.

O Gitleaks 8.30.1 verificou o histórico Git e as alterações preparadas sem encontrar segredos. O `npm audit` não reportou vulnerabilidades. Uma consulta complementar ao OSV não encontrou avisos nas 149 versões declaradas na árvore Maven. A inspeção de arquivos do Dependency-Check detectou componentes embutidos que não constam como nós nessa árvore.

### Dependências Java

O perfil padrão terminou com sucesso usando os arquivos oficiais da NVD e não reportou vulnerabilidades nas dependências da aplicação. A inspeção do JAR confirmou que WireMock, Docker Java e Testcontainers ficam fora do artefato entregue. A ferramenta `spring-boot-jarmode-tools`, adicionada pelo empacotamento, também passou por uma verificação complementar sem avisos. A verificação da API NVD sem chave falhou neste ambiente. O analisador Sonatype OSS Index ficou desabilitado por falta de credenciais. [Fontes do Dependency-Check](https://dependency-check.github.io/DependencyCheck/data/index.html)

A auditoria ampliada encontrou CVSS igual ou superior a 7 em componentes de ferramentas com escopo de teste. O cliente Docker traz Apache HttpClient 5.5.1 (CVE-2026-71290) e HttpCore 5.3.6 (CVE-2026-54399 e CVE-2026-54428) dentro do JAR. O WireMock inclui DOMPurify 3.2.6 no Swagger UI de administração (CVE-2026-116803). Os relatórios gerados também listam avisos abaixo do limiar. O modo ampliado mantém o bloqueio e os achados ficam em aberto para atualização das ferramentas de teste. [Docker Java](https://github.com/docker-java/docker-java/releases) · [WireMock](https://github.com/wiremock/wiremock/releases)

## Próxima tarefa

T12, Docker Compose e CI. A entrega de webhooks segue condicionada à confirmação do provedor.

## Uso de IA

O Codex escreveu os testes, implementou as proteções, executou as auditorias e documentou o resultado. Revisão do candidato pendente.
