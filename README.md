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

# crie o .env local (ignorado pelo git) a partir do modelo
cp .env.example .env

# edite o .env e preencha DB_URL/DB_USERNAME/DB_PASSWORD,
# ADMIN_LOGIN, ADMIN_SENHA e um JWT_SECRET real, por exemplo:
#   openssl rand -base64 48

# sobe a API
./mvnw spring-boot:run
# se o mvnw não estiver com permissão de execução: bash mvnw spring-boot:run

# sobe com os dados de demonstração
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# roda os testes (usa o perfil test, com valores fictícios)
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
| `JWT_SECRET` | — (obrigatória) | Chave HMAC do JWT (mínimo prático de 32 bytes) |
| `ADMIN_LOGIN` | — (obrigatória) | Login do administrador (`^[a-z0-9._-]{4,30}$`) |
| `ADMIN_SENHA` | — (obrigatória) | Senha do administrador (6+ caracteres, com letra e número) |
| `ADMIN_FORCAR_SENHA` | `false` | Redefine a senha do admin a cada subida quando `true` |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000,http://localhost:5173` (perfil `local`) | Origens do front separadas por vírgula |
| `IPTU_FERIADOS` | vazio | Feriados avulsos (`yyyy-MM-dd`, separados por vírgula) para prorrogação de vencimento |
| `IPTU_FERIADOS_MUNICIPAIS` | `05-06,08-12` | Feriados municipais recorrentes (`MM-dd`, separados por vírgula), aplicados a todos os anos; padrão Central-BA |
| `TZ` | `America/Bahia` (imagem Docker) | Fuso horário da JVM/container |

### Regras de negócio (`application.properties`)

| Propriedade | Padrão | Descrição |
| --- | --- | --- |
| `iptu.valor-m2-terreno` | `500.00` | Valor do m² do terreno quando o imóvel não tem valor venal |
| `iptu.valor-m2-construcao` | `800.00` | Valor do m² da construção quando o imóvel não tem valor venal |
| `boleto.multa-percentual` | `2.00` | Multa única sobre boleto vencido (%) |
| `boleto.juros-mensal-percentual` | `1.00` | Juros mensais pro rata dia (%) |
| `app.jwt.expiration-hours` | `8` | Validade do token em horas |
| `boleto.vencimento.cron` | `0 5 0 * * *` | Cron do job diário de vencimento |

O arquivo `.env` é lido automaticamente quando presente na raiz do módulo (ou no diretório pai). Há um modelo sem valores reais em `.env.example`.

## Deploy

Em produção use o perfil `prod` (`SPRING_PROFILES_ACTIVE=prod`). Nesse perfil:

- `JWT_SECRET`, `ADMIN_LOGIN` e `ADMIN_SENHA` **não têm valor padrão** — se faltarem, a aplicação falha ao subir (não existe mais credencial conhecida no código).
- A cada inicialização, `ProgramInitializer` garante o administrador definido por `ADMIN_LOGIN`/`ADMIN_SENHA`: cria se não existir e só redefine a senha com `ADMIN_FORCAR_SENHA=true` (sem a flag, alterações feitas pela tela são preservadas).
- Contas antigas com login `admin` que ainda usem a senha padrão vazada são **desativadas automaticamente** (a senha não é registrada em log).
- Swagger/OpenAPI ficam desativados (`springdoc.api-docs.enabled=false`, `springdoc.swagger-ui.enabled=false`).
- `CORS_ALLOWED_ORIGINS` vazio significa nenhuma origem cross-origin liberada.

O perfil `local` é o `spring.profiles.default`, mas também não traz credenciais: ele lê `JWT_SECRET`, `ADMIN_LOGIN` e `ADMIN_SENHA` do ambiente ou do `.env` local. O perfil `dev` (dados de demonstração) inclui o `local` automaticamente.

### Variáveis obrigatórias

| Variável | Obrigatória em `prod` | Exemplo |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | sim | `prod` |
| `DB_URL` | sim | `jdbc:postgresql://host:5432/banco?sslmode=require` |
| `DB_USERNAME` | sim | `app_user` |
| `DB_PASSWORD` | sim | `senha-forte` |
| `JWT_SECRET` | **sim** | `openssl rand -base64 48` |
| `ADMIN_LOGIN` | **sim** | `admin` |
| `ADMIN_SENHA` | **sim** | `senha-forte-do-admin` |
| `ADMIN_FORCAR_SENHA` | não (padrão `false`) | `true` apenas ao trocar a senha |
| `CORS_ALLOWED_ORIGINS` | sim (senão nenhuma origem é aceita) | `https://meu-app.vercel.app` |
| `IPTU_FERIADOS` | não | `2026-02-16,2026-02-17` (datas avulsas) |
| `IPTU_FERIADOS_MUNICIPAIS` | não | `05-06,08-12` (feriados municipais de Central-BA) |
| `TZ` | não (padrão `America/Bahia`) | `America/Bahia` |

Exemplo de CORS liberando o front na Vercel:

```properties
CORS_ALLOWED_ORIGINS=https://meu-app.vercel.app
```

Para liberar mais de uma origem, separe por vírgula (sem barra no final):

```properties
CORS_ALLOWED_ORIGINS=https://meu-app.vercel.app,https://admin.meu-app.com
```

### Docker

O `Dockerfile` na raiz do módulo faz build multi-stage (Maven + JRE 21 Alpine) e roda como usuário não-root:

```bash
cd prg04sgtm-backend
docker build -t sgtm-backend .
docker run --rm -p 8080:8080 --env-file .env -e SPRING_PROFILES_ACTIVE=prod sgtm-backend
```

Healthcheck: `GET /actuator/health` (não exige autenticação).

Depois do deploy, siga o [`DEPLOY_CHECKLIST.md`](prg04sgtm-backend/DEPLOY_CHECKLIST.md) (login, contribuintes, imóvel com coordenadas, lançamento, pagamento, estorno e mapa).

## Administrador inicial

| Login | Senha | Perfil |
| --- | --- | --- |
| definido em `ADMIN_LOGIN` | definida em `ADMIN_SENHA` | ADMIN |

No perfil `prod`, o administrador é garantido a cada subida (criado se não existir; senha só é redefinida com `ADMIN_FORCAR_SENHA=true`). Nos demais perfis ele só é criado quando o banco está vazio. Senhas antigas em texto plano são migradas para BCrypt na inicialização.

## Autenticação

1. `POST /usuarios/login` com `{"login":"$ADMIN_LOGIN","senha":"$ADMIN_SENHA"}`.
2. Resposta: `{ "token": "...", "nome": "...", "nivelAcesso": "ADMIN" }`.
3. Envie o token nas demais chamadas: `Authorization: Bearer <token>`.

Tokens são stateless, assinados com HMAC e válidos por 8 horas (configurável).

### Perfis e permissões

| Perfil | Permissões |
| --- | --- |
| `ADMIN` | Tudo, inclusive gestão de usuários |
| `GERENTE` | Mesmas operações do `FISCAL` + criar/editar/inativar impostos |
| `FISCAL` | Consultar impostos; criar/editar lançamentos, estornar pagamentos, ler tudo |
| `ATENDENTE` | Cadastrar contribuintes e imóveis, registrar pagamentos, ler tudo |

Quem registra pagamento (`ATENDENTE`) **não** pode estornar. O operador do pagamento vem do token, nunca do payload. Apenas `ADMIN` e `GERENTE` criam, editam ou inativam impostos; `FISCAL` e `ATENDENTE` apenas consultam.

Na gestão de usuários, ninguém altera o próprio perfil nem desativa a própria conta, e o último `ADMIN` ativo não pode ser rebaixado ou desativado. A conta raiz `admin` continua protegida contra renomeação, rebaixamento e inativação. O `ADMIN` pode redefinir a senha de outro usuário em `PUT /usuarios/update` enviando o campo opcional `senha`; se ele for omitido ou vier vazio, a senha atual é preservada. Qualquer perfil autenticado pode trocar a própria senha em `PATCH /usuarios/minha-senha`, informando `senhaAtual` e `novaSenha`.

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
| PATCH | `/minha-senha` | autenticado |
| DELETE | `/delete/{id}` | ADMIN |

### Contribuintes (`/contribuintes`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE, FISCAL, ATENDENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| PUT | `/update` | ADMIN, GERENTE, FISCAL, ATENDENTE |
| DELETE | `/delete/{id}` | ADMIN, GERENTE, FISCAL |

### Imóveis (`/imoveis`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE, FISCAL, ATENDENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/contribuinte/{id}` | autenticado |
| PUT | `/update` | ADMIN, GERENTE, FISCAL, ATENDENTE |
| DELETE | `/delete/{id}` | ADMIN, GERENTE, FISCAL |

### Impostos (`/impostos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| PUT | `/update` | ADMIN, GERENTE |
| DELETE | `/delete/{id}` | ADMIN, GERENTE |

### Lançamentos (`/lancamentos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE, FISCAL |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/imovel/{id}` | autenticado |
| PUT | `/update` | ADMIN, GERENTE, FISCAL |
| DELETE | `/delete/{id}` | ADMIN, GERENTE, FISCAL |

### Boletos (`/boletos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE, FISCAL |
| GET | `/findall` | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/{id}/valor-atualizado` | autenticado |
| GET | `/pendentes` | autenticado |
| GET | `/lancamento/{id}` | autenticado |
| PUT | `/update` | ADMIN, GERENTE, FISCAL |
| PATCH | `/{id}/status` | ADMIN, GERENTE, FISCAL |
| DELETE | `/delete/{id}` | ADMIN, GERENTE, FISCAL |

### Pagamentos (`/pagamentos`)

| Método | Rota | Perfil |
| --- | --- | --- |
| POST | `/save` | ADMIN, GERENTE, FISCAL, ATENDENTE |
| GET | `/findall` (`?incluirEstornados=true` inclui estornos) | autenticado |
| GET | `/{id}` | autenticado |
| GET | `/usuario/{id}` | autenticado |
| PUT | `/update` | ADMIN |
| DELETE | `/delete/{id}` (estorno) | ADMIN, GERENTE, FISCAL |

### Dashboard (`/dashboard`)

| Método | Rota | Perfil |
| --- | --- | --- |
| GET | `/resumo` | ADMIN, GERENTE, FISCAL |

Retorna total lançado, total arrecadado, total em aberto, total vencido e quantidade de boletos por status.

## Regras principais

- Valores monetários, áreas e alíquotas usam `BigDecimal` (dinheiro com 2 casas, `HALF_EVEN`).
- Não pode haver dois impostos ativos com a mesma descrição no mesmo exercício (comparação sem diferenciar maiúsculas/minúsculas e com `trim`); cadastro ou edição em conflito retorna 400 (o próprio registro é ignorado na edição). Impostos distintos podem coexistir no mesmo exercício.
- Lançamento duplicado é barrado por imóvel + imposto (ativo). Impostos distintos podem ser lançados no mesmo imóvel; o mesmo imposto não pode ser lançado duas vezes no mesmo imóvel.
- A soma das parcelas é exatamente igual ao total do lançamento; o resto dos centavos vai para a primeira parcela.
- O valor venal do imóvel é usado quando maior que zero; caso contrário, é calculado pela metragem com os valores de m² configurados.
- Boleto vencido recebe multa única + juros simples pro rata dia.
- O pagamento exige boleto ativo, `PENDENTE`/`VENCIDO`, valor igual ao total atualizado e `dataPagamento` igual a hoje (fuso `America/Bahia`); omitir a data usa hoje.
- O status `PAGO` só é definido pelo fluxo de pagamento; PATCH/PUT não podem defini-lo.
- A baixa e o estorno usam lock pessimista e `@Version` para evitar pagamento duplicado.
- A resposta de pagamento traz, além dos dados do pagamento e da trilha de estorno, `numeroParcela`, `totalParcelas`, `dataVencimento` e `contribuinteNome` do boleto. `GET /pagamentos/findall?incluirEstornados=true` retorna os estornados com `motivoEstorno`, `estornadoPor` e `estornadoEm`.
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
