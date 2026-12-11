# SGTM Backend

API REST do **Sistema de Gerenciamento de Tributos Municipais** (IPTU), em **Java 21** com **Spring Boot 4.0.6**, **PostgreSQL**, **Spring Security + JWT** e **Swagger UI**.

O projeto Maven está no subdiretório `prg04sgtm-backend/` deste repositório.

---

## Requisitos

- Java 21
- PostgreSQL (ou uma URL JDBC compatível)
- Maven Wrapper (`mvnw`) já incluído no projeto

## Como rodar

```bash
# a partir da raiz do repositório
cd prg04sgtm-backend

# configure a conexão em .env (já suportado) ou variáveis de ambiente
# DB_URL=jdbc:postgresql://host:5432/banco
# DB_USERNAME=usuario
# DB_PASSWORD=senha

# sobe a API
./mvnw spring-boot:run
# se o mvnw não estiver com permissão de execução: bash mvnw spring-boot:run

# sobe com os dados de demonstração
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# roda os testes
./mvnw test
```

A API sobe por padrão em `http://localhost:8080`.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Variáveis de configuração

### Ambiente / infraestrutura

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `DB_URL` | — | URL JDBC do PostgreSQL |
| `DB_USERNAME` | — | Usuário do banco |
| `DB_PASSWORD` | — | Senha do banco |
| `JWT_SECRET` | segredo de demo | Chave HMAC do JWT (use uma chave longa em produção) |
| `ADMIN_LOGIN` | `admin` | Login do administrador inicial |
| `ADMIN_SENHA` | `admin123` | Senha do administrador inicial |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` | Origens do front separadas por vírgula |

### Regras de negócio (`application.properties`)

| Propriedade | Padrão | Descrição |
| --- | --- | --- |
| `iptu.valor-m2-terreno` | `500.00` | Valor do m² do terreno quando o imóvel não tem valor venal |
| `iptu.valor-m2-construcao` | `800.00` | Valor do m² da construção quando o imóvel não tem valor venal |
| `boleto.multa-percentual` | `2.00` | Multa única sobre boleto vencido (%) |
| `boleto.juros-mensal-percentual` | `1.00` | Juros mensais pro rata dia (%) |
| `app.jwt.expiration-hours` | `8` | Validade do token em horas |
| `boleto.vencimento.cron` | `0 5 0 * * *` | Cron do job diário de vencimento |

O arquivo `.env` é lido automaticamente quando presente na raiz do módulo (ou no diretório pai).

## Usuário de demonstração

| Login | Senha | Perfil |
| --- | --- | --- |
| `admin` | `admin123` | ADMIN |

O administrador inicial só é criado se **não existir nenhum usuário** no banco. Senhas antigas em texto plano são migradas para BCrypt na inicialização. Os valores podem ser trocados por `ADMIN_LOGIN` / `ADMIN_SENHA`.

## Autenticação

1. `POST /usuarios/login` com `{"login":"admin","senha":"admin123"}`.
2. Resposta: `{ "token": "...", "nome": "...", "nivelAcesso": "ADMIN" }`.
3. Envie o token nas demais chamadas: `Authorization: Bearer <token>`.

Tokens são stateless, assinados com HMAC e válidos por 8 horas (configurável).

### Perfis e permissões

| Perfil | Permissões |
| --- | --- |
| `ADMIN` | Tudo, inclusive gestão de usuários |
| `FISCAL` | Criar/editar impostos e lançamentos, estornar pagamentos, ler tudo |
| `ATENDENTE` | Cadastrar contribuintes e imóveis, registrar pagamentos, ler tudo |

Quem registra pagamento (`ATENDENTE`) **não** pode estornar. O operador do pagamento vem do token, nunca do payload.

## Endpoints

Todas as rotas exigem autenticação, exceto `POST /usuarios/login` e as rotas do Swagger.

### Usuários (`/usuarios`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/login` | público |
| POST | `/save` | ADMIN |
| GET | `/findall` | ADMIN |
| GET | `/{id}` | ADMIN |
| PUT | `/update` | ADMIN |
| DELETE | `/delete/{id}` | ADMIN |

### Contribuintes (`/contribuintes`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL, ATENDENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| PUT | `/update` | ADMIN, FISCAL, ATENDENTE |
| DELETE | `/delete/{id}` | ADMIN, FISCAL |

### Imóveis (`/imoveis`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL, ATENDENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/contribuinte/{id}` | autenticado |
| PUT | `/update` | ADMIN, FISCAL, ATENDENTE |
| DELETE | `/delete/{id}` | ADMIN, FISCAL |

### Impostos (`/impostos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| PUT | `/update` | ADMIN, FISCAL |
| DELETE | `/delete/{id}` | ADMIN, FISCAL |

### Lançamentos (`/lancamentos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/imovel/{id}` | autenticado |
| PUT | `/update` | ADMIN, FISCAL |
| DELETE | `/delete/{id}` | ADMIN, FISCAL |

### Boletos (`/boletos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/{id}/valor-atualizado` | autenticado |
| GET | `/pendentes` | autenticado |
| GET | `/lancamento/{id}` | autenticado |
| PUT | `/update` | ADMIN, FISCAL |
| PATCH | `/{id}/status` | ADMIN, FISCAL |
| DELETE | `/delete/{id}` | ADMIN, FISCAL |

### Pagamentos (`/pagamentos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, FISCAL, ATENDENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/usuario/{id}` | autenticado |
| PUT | `/update` | ADMIN |
| DELETE | `/delete/{id}` (estorno) | ADMIN, FISCAL |

### Dashboard (`/dashboard`)

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/resumo` | ADMIN, FISCAL |

Retorna total lançado, total arrecadado, total em aberto, total vencido e quantidade de boletos por status.

## Regras principais

- Valores monetários, áreas e alíquotas usam `BigDecimal` (dinheiro com 2 casas, `HALF_EVEN`).
- A soma das parcelas é exatamente igual ao total do lançamento; o resto dos centavos vai para a primeira parcela.
- O valor venal do imóvel é usado quando maior que zero; caso contrário, é calculado pela metragem com os valores de m² configurados.
- Boleto vencido recebe multa única + juros simples pro rata dia.
- O pagamento exige boleto ativo, `PENDENTE`/`VENCIDO` e valor igual ao total atualizado.
- O status `PAGO` só é definido pelo fluxo de pagamento; PATCH/PUT não podem defini-lo.
- A baixa e o estorno usam lock pessimista e `@Version` para evitar pagamento duplicado.
- Lançamento com boleto pago não pode ser inativado.
- CPF/CNPJ são validados pelos dígitos verificadores e únicos entre contribuintes ativos.

## Código de barras (simulado)

O código de barras tem **44 dígitos numéricos** e é gerado de forma determinística a partir de ids, ano, parcela, sequência e dígito verificador módulo 11, com retry em caso de colisão.

> **Atenção:** o layout é **simulado** e **não segue o padrão FEBRABAN**. Não deve ser usado para pagamento real.

## Dados de demonstração (perfil `dev`)

Com `-Dspring-boot.run.profiles=dev`, a aplicação cria (se ainda não existirem):

- 2 contribuintes com CPF válido
- 2 imóveis
- 1 imposto IPTU do exercício atual
- 2 lançamentos com boletos, sendo um boleto vencido para demonstrar juros/multa

## Testes

```bash
./mvnw test
```

A suíte cobre cálculo de IPTU, parcelamento (1 a 12 parcelas), validação de CPF/CNPJ, multa/juros, e testes de integração de login, 401 sem token, 403 por perfil, pagamento de boleto vencido, pagamento duplicado, estorno e bloqueio de status `PAGO`.

Os testes de integração usam o banco configurado no `.env` e revertem a transação ao final.
