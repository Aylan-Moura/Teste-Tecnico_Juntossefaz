# Achados do gateway (preencher na T01)

Gateway: Juntos Se Faz (staging). Docs: https://www.juntosefaz.com.br/gateway/docs
Cadastro e token: https://www.juntosefaz.com.br/gateway/conta?tab=cadastro (o token vem de “Minha conta”).

## Roteiro de cURL
```bash
export GW=https://www.juntosefaz.com.br/gateway/api/v1
export TOKEN=cole_o_token_aqui   # NUNCA commitar

# 1. Criar pagamento Pix
curl -i -X POST "$GW/payments" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"amount":39.9,"currency":"BRL","reference":"teste-1","method":"pix"}'

# 2. Repetir o mesmo POST e comparar os IDs (idempotência do gateway?)

# 3. Forçar desfecho na criação
curl -i -X POST "$GW/payments" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"amount":39.9,"currency":"BRL","reference":"teste-2","method":"pix","status":"approved"}'

# 4. amount inválido (esperado 422 invalid_amount)
curl -i -X POST "$GW/payments" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"amount":0}'

# 5. amount ausente ou com nome errado (esperado: cria mesmo assim)
curl -i -X POST "$GW/payments" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{"ammount":39.9}'

# 6. Token inválido (esperado 401 invalid_token)
curl -i -X POST "$GW/payments" -H "Authorization: Bearer errado" -H "Content-Type: application/json" -d '{"amount":1}'

# 7. GET de ID inexistente (esperado: devolve o ID, status pending)
curl -i "$GW/payments/payments_qualquercoisa" -H "Authorization: Bearer $TOKEN"

# 8. Ações (sem checar estado anterior)
for a in approve decline cancel expire refund retry confirm capture; do
  curl -s -X POST "$GW/payments/payments_demo/$a" -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" -d '{}'; echo
done

# 9. Outro method (ex.: boleto, card): muda algo?
# 10. Limite: ~130 requisições em 1 minuto; observar o 429 e cabeçalhos (Retry-After?)
```

## Checklist (marque e anote o resultado real)
- [ ] ID muda a cada chamada? Formato real do ID e de created_at (UTC?)
- [ ] Valor decimal: 39.9 vs 39.90 na resposta
- [ ] Outros valores de method
- [ ] Webhooks: existe entrega real? (ler a seção do recurso `webhooks`)
- [ ] Cabeçalhos do 429
- [ ] Expiração do Pix (a doc não informa; expires_at será nosso)
- [ ] Mapeamento final de status (captured e confirmed = PAID?)

## Fixtures gravadas
(salvar respostas reais em src/test/resources/gateway/ e listar aqui)
