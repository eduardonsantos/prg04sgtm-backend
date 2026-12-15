# Checklist de deploy — SGTM Backend

Roteiro de teste funcional no ambiente **publicado** (produção), do login ao mapa cadastral.
Cada passo traz o **resultado esperado** e o **`curl` equivalente** usando `$API_URL` e `$TOKEN`.

> O backend não tem endpoint de mapa: ele expõe `latitude`/`longitude` em `/imoveis` e a tela de
> mapa cadastral do front consome esses dados. Por isso o passo 9 valida tanto a tela quanto a API.

---

## 0. Preparação

```bash
export API_URL="https://sua-api.onrender.com"          # sem barra no final
export FRONTEND_URL="https://meu-app.vercel.app"       # origem liberada em CORS_ALLOWED_ORIGINS
export ADMIN_LOGIN="admin"
export ADMIN_SENHA="a-senha-definida-em-ADMIN_SENHA"
export ADMIN_FORCAR_SENHA="false"   # true apenas quando quiser reaplicar a senha

# atalhos usados no roteiro
alias j='jq -r'
```

Ferramentas: `curl` e, opcionalmente, `jq` (para extrair `id`/`token` dos JSONs).

### 0.1 Sanidade

```bash
curl -s -w '\nHTTP %{http_code}\n' "$API_URL/actuator/health"
```

**Esperado:** HTTP `200` e `{"status":"UP"}`. Se vier `DOWN`, o banco (`DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`) não está acessível.

### 0.2 Confirmar que o perfil `prod` está ativo (Swagger desligado)

```bash
curl -s -o /dev/null -w 'HTTP %{http_code}\n' "$API_URL/v3/api-docs"
```

**Esperado:** HTTP `404`. Se retornar `200`, a aplicação subiu **sem** `SPRING_PROFILES_ACTIVE=prod`.

---

## 1. Login com admin

```bash
curl -s -X POST "$API_URL/usuarios/login" \
  -H 'Content-Type: application/json' \
  -d "{\"login\":\"$ADMIN_LOGIN\",\"senha\":\"$ADMIN_SENHA\"}"
```

**Esperado:** HTTP `200` com

```json
{ "token": "eyJhbGciOiJIUzI1NiJ9...", "nome": "Administrador", "nivelAcesso": "ADMIN" }
```

A senha nunca volta na resposta. Guarde o token para os próximos passos:

```bash
export TOKEN=$(curl -s -X POST "$API_URL/usuarios/login" \
  -H 'Content-Type: application/json' \
  -d "{\"login\":\"$ADMIN_LOGIN\",\"senha\":\"$ADMIN_SENHA\"}" | jq -r '.token')

test -n "$TOKEN" && echo "token ok"
```

> Token válido por 8 horas (`app.jwt.expiration-hours`). `401` = login/senha errados (confira
> `ADMIN_LOGIN`/`ADMIN_SENHA`; no perfil `prod` o admin é garantido a cada subida, e a senha só é
> redefinida com `ADMIN_FORCAR_SENHA=true`).

---

## 2. Listar contribuintes

```bash
curl -s "$API_URL/contribuintes/findall?page=0&size=10" \
  -H "Authorization: Bearer $TOKEN"
```

**Esperado:** HTTP `200` com um objeto de página contendo `content[]` (lista vazia `[]` em banco
novo) e metadados como `page.totalElements`. Cada item traz `id`, `nome`, `cpfCnpj`, `telefone`,
`email`, `ativo` e `endereco`.

Guarde o `id` de um contribuinte existente:

```bash
export CONTRIBUINTE_ID=$(curl -s "$API_URL/contribuintes/findall?page=0&size=1" \
  -H "Authorization: Bearer $TOKEN" | jq -r '.content[0].id')

echo "CONTRIBUINTE_ID=$CONTRIBUINTE_ID"
```

### 2.1 (Só se a lista estiver vazia) Criar contribuinte de teste

```bash
curl -s -X POST "$API_URL/contribuintes/save" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "nome": "Contribuinte Deploy",
    "cpfCnpj": "52998224725",
    "telefone": "71999990000",
    "email": "deploy@example.com",
    "endereco": {
      "logradouro": "Rua Chile",
      "numero": "100",
      "bairro": "Centro",
      "cidade": "Salvador",
      "estado": "BA",
      "cep": "40015000"
    }
  }'
```

**Esperado:** HTTP `201` com `id`, `ativo: true` e o endereço ecoado. CPF/CNPJ é validado
(dígitos verificadores) e não pode repetir um contribuinte ativo.

---

## 3. Criar imóvel com latitude e longitude

Use uma inscrição única por execução (evita o erro de duplicidade em reexecuções):

```bash
export SUFIXO=$(date +%s)
export IMOVEL_ID=$(curl -s -X POST "$API_URL/imoveis/save" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{
    \"inscricaoImobiliaria\": \"DEPLOY-$SUFIXO\",
    \"areaTerreno\": 300.00,
    \"areaConstruida\": 120.00,
    \"contribuinteId\": $CONTRIBUINTE_ID,
    \"latitude\": -12.9777,
    \"longitude\": -38.5016,
    \"endereco\": {
      \"logradouro\": \"Rua Chile\",
      \"numero\": \"100\",
      \"bairro\": \"Centro\",
      \"cidade\": \"Salvador\",
      \"estado\": \"BA\",
      \"cep\": \"40015000\"
    }
  }" | jq -r '.id')

echo "IMOVEL_ID=$IMOVEL_ID"
```

**Esperado:** HTTP `201` com `id`, `inscricaoImobiliaria: "DEPLOY-<TIMESTAMP>"`,
**`latitude: -12.9777`**, **`longitude: -38.5016`**, `ativo: true`, `contribuinteId` preenchido e
`valorVenal: 246000.00` (calculado, já que o campo foi omitido).

- `valorVenal` é opcional: omitido, o sistema calcula
  `300 × R$ 500/m² + 120 × R$ 800/m² = R$ 246.000,00` no lançamento.
- Latitude fora de `[-90, 90]` ou longitude fora de `[-180, 180]` → `400`.
- Coordenadas são opcionais (imóveis antigos continuam válidos), mas **sem elas não há ponto no mapa**.

---

## 4. Criar o imposto IPTU do exercício (se ainda não existir)

```bash
export IMPOSTO_ID=$(curl -s -X POST "$API_URL/impostos/save" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{
    "descricao": "IPTU Deploy 2026",
    "anoExercicio": 2026,
    "aliquotaTerreno": 0.5000,
    "aliquotaConstrucao": 1.5000
  }' | jq -r '.id')

echo "IMPOSTO_ID=$IMPOSTO_ID"
```

**Esperado:** HTTP `201` com `id`, `anoExercicio: 2026`, `ativo: true`.

> Se já houver um imposto do ano, reutilize-o: `GET /impostos/findall` e filtre por `anoExercicio`.
> Alíquotas são percentuais (ex.: `1.5000` = 1,5%). O ano do lançamento deve ser igual ao
> `anoExercicio` do imposto e estar entre o ano atual −5 e +1.

---

## 5. Lançar o IPTU

```bash
export LANCAMENTO_ID=$(curl -s -X POST "$API_URL/lancamentos/save" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{
    \"imovelId\": $IMOVEL_ID,
    \"impostoId\": $IMPOSTO_ID,
    \"quantidadeParcelas\": 10,
    \"ano\": 2026,
    \"cotaUnica\": false
  }" | jq -r '.id')

echo "LANCAMENTO_ID=$LANCAMENTO_ID"
```

**Esperado:** HTTP `201` com

- `valorVenalCalculado: 246000.00`
- `aliquotaAplicada: 1.5000` (imóvel tem construção → alíquota da construção)
- `valorTotalCalculado: 3690.00` (`246000 × 1,5%`)
- `quantidadeBoletos: 10`
- `ano: 2026`, `ativo: true`, `imovelId` e `impostoId` corretos

Erros comuns: `400` se já existir lançamento ativo de IPTU para o imóvel no ano, se o imposto
estiver inativo ou se a parcela ficar abaixo do piso de `R$ 30,00`.

---

## 6. Localizar a primeira parcela (boleto)

```bash
curl -s "$API_URL/boletos/lancamento/$LANCAMENTO_ID" \
  -H "Authorization: Bearer $TOKEN" | jq '.[] | {id, numeroParcela, valorBoleto, dataVencimento, status}'

export BOLETO_ID=$(curl -s "$API_URL/boletos/lancamento/$LANCAMENTO_ID" \
  -H "Authorization: Bearer $TOKEN" | jq -r '.[] | select(.numeroParcela == 1) | .id')

echo "BOLETO_ID=$BOLETO_ID"
```

**Esperado:** HTTP `200` com **10 boletos**, todos `status: "PENDENTE"`, `numeroParcela` de 1 a 10.
Parcela 1 com `valorBoleto: 369.00` (resíduo de centavos, se houver, vai para a primeira parcela) e
`dataVencimento` cerca de 1 mês à frente, ajustada para dia útil.

> O pagamento só é aceito na ordem das parcelas: comece sempre pela 1.

---

## 7. Pagar a primeira parcela

Primeiro consulte o valor atualizado (multa/juros se já vencida) — o valor pago precisa ser
**exatamente** esse:

```bash
curl -s "$API_URL/boletos/$BOLETO_ID/valor-atualizado" \
  -H "Authorization: Bearer $TOKEN"

export VALOR=$(curl -s "$API_URL/boletos/$BOLETO_ID/valor-atualizado" \
  -H "Authorization: Bearer $TOKEN" | jq -r '.valorTotal')

export PAGAMENTO_ID=$(curl -s -X POST "$API_URL/pagamentos/save" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{
    \"boletoId\": $BOLETO_ID,
    \"valorPago\": $VALOR,
    \"meioPagamento\": \"PIX\",
    \"codigoAutenticacao\": \"DEPLOY-$(date +%s)\"
  }" | jq -r '.id')

echo "VALOR=$VALOR PAGAMENTO_ID=$PAGAMENTO_ID"
```

**Esperado:**

- `valor-atualizado`: `valorTotal: 369.00` (boleto em dia; `diasAtraso: 0`)
- `POST /pagamentos/save`: HTTP `201` com `id`, `status: "APROVADO"`, `ativo: true`,
  `valorPago` igual ao total, `meioPagamento: "PIX"`, `usuarioNome` do admin logado
- Boleto passa a `PAGO`:

```bash
curl -s "$API_URL/boletos/$BOLETO_ID" -H "Authorization: Bearer $TOKEN" | jq '{id, status}'
# {"id": <BOLETO_ID>, "status": "PAGO"}
```

O operador vem do token (nunca do corpo). `dataPagamento` omitida = hoje. `400` com
"Valor pago divergente" indica que o `valorPago` não é o total do endpoint acima.

---

## 8. Estornar o pagamento

```bash
curl -s -o /dev/null -w 'HTTP %{http_code}\n' -X DELETE \
  "$API_URL/pagamentos/delete/$PAGAMENTO_ID?motivo=Teste%20pos-deploy" \
  -H "Authorization: Bearer $TOKEN"
```

**Esperado:** HTTP `204` sem corpo. Depois:

```bash
# boleto reaberto
curl -s "$API_URL/boletos/$BOLETO_ID" -H "Authorization: Bearer $TOKEN" | jq '{id, status}'
# {"id": <BOLETO_ID>, "status": "PENDENTE"}   (ou "VENCIDO" se a data já passou)

# pagamento não é mais consultável (inativação lógica)
curl -s -o /dev/null -w 'HTTP %{http_code}\n' "$API_URL/pagamentos/$PAGAMENTO_ID" \
  -H "Authorization: Bearer $TOKEN"
# HTTP 404
```

- `motivo` é opcional (padrão `"Estorno administrativo"`), mas se informado precisa ter ≥ 5
  caracteres, senão `400`.
- Só `ADMIN`/`FISCAL` podem estornar (`ATENDENTE` recebe `403`).
- Estornos seguem a ordem inversa dos pagamentos: com 2 parcelas pagas, estorne a 2 antes da 1.
- Estornar de novo o mesmo pagamento → `404`.

---

## 9. Abrir o mapa cadastral

**Na interface:** acesse `$FRONTEND_URL` → tela **Mapa cadastral** (rota do front, normalmente
`/mapa`).

**Esperado:**

- O mapa abre centralizado na cidade dos imóveis e mostra **um marcador** em
  `-12.9777, -38.5016` (Rua Chile, 100).
- O popup/detalhe do marcador exibe a inscrição `DEPLOY-<timestamp>` e o contribuinte.
- Imóveis sem coordenadas não aparecem (esperado).
- Nenhum erro de CORS no console do navegador.

**Equivalente na API** — a tela lê `/imoveis/findall`; confira que o imóvel voltou com coordenadas:

```bash
curl -s "$API_URL/imoveis/findall?page=0&size=50" \
  -H "Authorization: Bearer $TOKEN" \
  | jq --argjson id "$IMOVEL_ID" '.content[] | select(.id == $id)
      | {id, inscricaoImobiliaria, latitude, longitude}'
```

**Esperado:**

```json
{ "id": 1, "inscricaoImobiliaria": "DEPLOY-1730000000", "latitude": -12.9777, "longitude": -38.5016 }
```

**Se o mapa abrir vazio mas a API retornar coordenadas**, o problema é CORS ou a URL da API no
front. Teste o preflight com a origem publicada:

```bash
curl -s -i -X OPTIONS "$API_URL/imoveis/findall" \
  -H "Origin: $FRONTEND_URL" \
  -H 'Access-Control-Request-Method: GET' | grep -i '^access-control'
```

**Esperado:** `access-control-allow-origin: https://meu-app.vercel.app`. Se não aparecer, ajuste
`CORS_ALLOWED_ORIGINS` (origens separadas por vírgula, **sem barra no final**) e redeploy.

---

## Resumo

| # | Passo | Método / rota | Sucesso |
| --- | --- | --- | --- |
| 0 | Health | `GET /actuator/health` | `200 {"status":"UP"}` |
| 0 | Swagger off (prod) | `GET /v3/api-docs` | `404` |
| 1 | Login admin | `POST /usuarios/login` | `200` + `token` |
| 2 | Listar contribuintes | `GET /contribuintes/findall` | `200` + `content[]` |
| 3 | Criar imóvel com lat/long | `POST /imoveis/save` | `201` + coordenadas |
| 4 | Criar imposto do ano | `POST /impostos/save` | `201` |
| 5 | Lançar IPTU | `POST /lancamentos/save` | `201` + 10 boletos |
| 6 | Primeira parcela | `GET /boletos/lancamento/{id}` | `200` + parcela 1 `PENDENTE` |
| 7 | Pagar parcela 1 | `POST /pagamentos/save` | `201` + boleto `PAGO` |
| 8 | Estornar | `DELETE /pagamentos/delete/{id}` | `204` + boleto reaberto |
| 9 | Mapa cadastral | front + `GET /imoveis/findall` | marcador nas coordenadas |

### Problemas comuns

| Sintoma | Causa provável | Ação |
| --- | --- | --- |
| `401` no login | `ADMIN_SENHA`/`ADMIN_LOGIN` divergentes | conferir variáveis e redeploy |
| `401` nos demais passos | token expirado (8 h) | refazer o passo 1 |
| `403` | perfil sem permissão | usar o admin nos passos 5, 7 e 8 |
| `400` "Valor pago divergente" | `valorPago` ≠ total atualizado | usar `valorTotal` do passo 7 |
| `400` "Existe parcela anterior em aberto" | pagamento fora de ordem | pagar da parcela 1 em diante |
| `400` "inscrição imobiliária já está cadastrada" | reexecução do passo 3 | usar novo `$SUFIXO` |
| `400` CPF/CNPJ | dígito verificador inválido | usar CPF válido ou contribuinte existente |
| Mapa vazio | imóvel sem coordenadas ou CORS | conferir passo 9 |
| `500` / health `DOWN` | banco inacessível | conferir `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |
