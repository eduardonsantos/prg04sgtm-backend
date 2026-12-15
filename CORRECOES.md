# Correções aplicadas no SGTM Backend

Referência: `RELATORIO_AUDITORIA.md`. Trabalho realizado por etapas no módulo Maven `prg04sgtm-backend/`.

## Etapa 1 — Dinheiro e cálculo

- Migração de `Double`/`double` para `BigDecimal` em entidades, DTOs e services de valores monetários, áreas e alíquotas (`Imovel`, `ImpostoIPTU`, `LancamentoImposto`, `BoletosPrefeitura`, `Pagamento` e seus DTOs).
- Colunas com `precision`/`scale` (dinheiro 2 casas, alíquotas 4, áreas 2) e arredondamento `RoundingMode.HALF_EVEN`.
- Parcelamento: divisão truncada em 2 casas e resíduo de centavos somado à primeira parcela; a soma das parcelas é sempre igual ao total.
- Valor venal: usa `Imovel.valorVenal` quando maior que zero; caso contrário calcula por área com `iptu.valor-m2-terreno` e `iptu.valor-m2-construcao` (removidos os valores fixos 500/800).
- Testes unitários: `ImpostoIPTUTest` (valor venal do imóvel, fallback por área, terreno/edificado, HALF_EVEN) e `LancamentoImpostoParcelasTest` (1, 3, 6 e 12 parcelas, soma exata).

## Etapa 2 — Segurança

- Adicionado Spring Security stateless com JWT (`jjwt`), segredo e expiração de 8h em properties.
- Senhas com BCrypt; o login devolve `{token, nome, nivelAcesso}` e nenhum DTO expõe senha.
- `ProgramInitializer` garante o administrador no perfil `prod` (cria se não existir, redefine a senha só com `ADMIN_FORCAR_SENHA=true` e desativa contas legadas que ainda usem a senha padrão vazada). Nos demais perfis cria apenas quando não há nenhum usuário. `ADMIN_LOGIN`/`ADMIN_SENHA` são obrigatórios, sem valores padrão. Senhas antigas em texto plano são migradas para BCrypt na subida.
- `@PreAuthorize` por perfil: ADMIN (tudo, incluindo usuários), FISCAL (impostos/lançamentos, estorno, leitura), ATENDENTE (contribuintes/imóveis, pagamento, leitura).
- Operador do pagamento obtido do token; `usuarioId` removido dos DTOs de pagamento.
- CORS configurável (`http://localhost:3000` e `http://localhost:5173` por padrão) com header `Authorization`.
- 401 e 403 retornam o mesmo JSON padronizado dos demais erros.

## Etapa 3 — Boleto e pagamento

- Status `PAGO` bloqueado em `PATCH /{id}/status`, em `PUT /update` e na criação; boleto pago não pode ser editado nem inativado.
- Código de barras determinístico de 44 dígitos (ids, ano, parcela, sequência e DV módulo 11) com retry em colisão; removido `Math.random()`.
- Multa única e juros pro rata dia parametrizáveis; novo `GET /boletos/{id}/valor-atualizado` com valor original, multa, juros, total e dias de atraso.
- Pagamento valida boleto ativo, lançamento ativo, operador ativo, status `PENDENTE`/`VENCIDO` e valor pago igual ao total atualizado; grava o valor real pago.
- Estorno só de pagamento ativo e uma única vez; boleto reabre como `PENDENTE` ou `VENCIDO` conforme a data.
- Job diário (`@Scheduled` + `@EnableScheduling`) marca boletos pendentes vencidos; a mesma regra roda na hora do pagamento.
- `@Version` em `BoletosPrefeitura` e `Pagamento`, lock pessimista na baixa/estorno e tratamento de conflito com 409.
- Unicidade de lançamento por imóvel+imposto+ano apenas entre ativos, com lock pessimista no imóvel.
- Inativação de lançamento com boleto pago bloqueada; inativação de imóvel com lançamento ativo e de contribuinte com imóvel ativo também bloqueadas.

## Etapa 4 — Integridade de dados e API pronta para o front

- CPF/CNPJ validados por dígitos verificadores (módulo 11), normalizados para somente números e verificados quanto a duplicidade entre contribuintes ativos.
- `id` incluído em todos os `*GetResponseDto`.
- Novo `ResourceNotFoundException` mapeado para 404; buscas por id inexistente/inativo deixaram de retornar 400.
- Corpo de erro padronizado: `timestamp`, `status`, `message`, `camposInvalidos` (quando houver) e `stacktrace` opcional.
- Endpoints que faltavam: `GET /imoveis/contribuinte/{id}`, `GET /lancamentos/imovel/{id}`, `GET /boletos/pendentes`, `GET /boletos/lancamento/{id}` e `GET /pagamentos/usuario/{id}`.
- `GET /dashboard/resumo` (ADMIN/FISCAL) com total lançado, arrecadado, em aberto, vencido e boletos por status.
- springdoc-openapi 3.2.1 (compatível com Spring Boot 4) com Swagger UI e esquema Bearer.
- Perfil `dev` com 2 contribuintes, 2 imóveis, 1 IPTU, 2 lançamentos e boletos (um vencido).

## Etapa 5 — Auditoria e testes

- JPA Auditing em `PersistenceEntity`: `criadoEm`, `atualizadoEm`, `criadoPor`, `atualizadoPor` (auditor vindo do SecurityContext, com fallback `sistema`).
- Testes de integração (`ApiIntegrationTest`): login e ausência de senha na resposta, 401 sem token, 403 por perfil, pagamento de boleto vencido com juros/multa, pagamento duplicado bloqueado, estorno único e bloqueio de `PAGO` via PATCH/PUT.
- Suíte final: 23 testes, todos passando.

## Etapa 6 — Blindagem de runtime

- `BoletosPrefeitura` e `Pagamento`: `version` inicia em `0L`, `ativo` em `true` e `@PrePersist` normaliza valores legados nulos.
- `BoletosPrefeitura.verificarVencimento()` retorna `false` quando `dataVencimento` é nulo.
- Todos os `buscarPorId` só retornam registros com `Boolean.TRUE.equals(ativo)` (nulo ou `false` viram 404); checagens como `!imovel.getAtivo()` foram trocadas por `Boolean.TRUE.equals(...)`.
- `JwtAuthenticationFilter` normaliza `nivelAcesso` com `trim().toUpperCase()` e não autentica perfil nulo/em branco.
- Testes de regressão em `RuntimeGuardsTest`; suíte final: 28 testes, todos passando.

## Etapa 7 — Regras temporais e ordem de parcelas

- `DiaUtilService`/`DiaUtil`: vencimentos prorrogados para o próximo dia útil (sábado, domingo e feriados), aplicados na geração das parcelas, no cálculo de atraso, em `verificarVencimento()` e no job de vencimento. Feriados nacionais fixos, o estadual da Bahia (02/07) e os móveis (Carnaval, Sexta-feira Santa e Corpus Christi) são calculados por ano a partir da Páscoa (Meeus/Jones/Butcher); feriados municipais vêm de `IPTU_FERIADOS_MUNICIPAIS` (`MM-dd`, todos os anos) e datas avulsas de `IPTU_FERIADOS` (`yyyy-MM-dd`).
- `BoletoValorService.calcular(boleto, dataReferencia)`: multa/juros calculados na data de referência; a baixa exige `dataPagamento` igual a hoje (fuso `America/Bahia`) e a consulta usa hoje, devolvendo o status efetivo `VENCIDO` mesmo antes do job rodar.
- `numeroParcela` em `BoletosPrefeitura` e no `BoletosPrefeituraGetResponseDto` (1..N na geração; registros legados inferidos por vencimento e id).
- Pagamento bloqueado se houver parcela anterior em aberto; estorno bloqueado se houver parcela posterior paga (ordem inversa).
- `PATCH /boletos/{id}/status` não reabre como `PENDENTE` boleto com vencimento útil ultrapassado; inativação de lançamento usa lock pessimista nas parcelas.
- Job de vencimento atualiza entidades via `save`, preservando auditing (`atualizadoEm`/`atualizadoPor`) e `@Version`.
- Testes: prorrogação em sábado/domingo/feriado, baixa com data de hoje, bloqueio de pagamento fora de ordem e de estorno fora da ordem inversa. Suíte final: 38 testes.

## Etapa 8 — Integridade tributária e propriedade

- `LancamentoImposto` guarda o snapshot do sujeito passivo (`contribuinte_id`), do `valorVenalCalculado` e da `aliquotaAplicada`; o `LancamentoImpostoGetResponseDto` expõe os novos campos ao final, sem remover os existentes.
- `ImovelService.atualizar`: troca de proprietário exige ADMIN/FISCAL (`AccessDeniedException` para ATENDENTE) e é bloqueada com boletos em aberto, salvo `transferirComDebitos=true`; área e valor venal de imóvel com lançamento ativo no exercício atual também exigem ADMIN/FISCAL.
- `valorVenal` tornou-se opcional nos DTOs de imóvel: quando ausente/zero, é calculado pela metragem (PGV) com as propriedades `iptu.valor-m2-*`.
- `ImpostoService`: inativação e alteração de ano/alíquotas bloqueadas com lançamentos ativos; janela de exercício validada em `[anoAtual - 5, anoAtual + 1]` (CTN Art. 173).
- `LancamentoImpostoService`: aceita `ano` opcional (default atual), valida a janela, exige igualdade com o exercício do imposto e bloqueia IPTU duplicado por imóvel/ano independentemente do imposto; atualização de imposto valida o ano do lançamento e recalcula os snapshots.
- Parcelamento: rejeita total `<= 0` e parcela base abaixo de `iptu.parcela-minima`; `cotaUnica=true` com 1 parcela aplica `iptu.cota-unica.desconto-percentual`.
- `BoletosPrefeituraService`: criação, edição de valor e inativação bloqueadas quando rompem a soma dos boletos ativos em relação ao total do lançamento.
- Testes: piso mínimo de parcela, cota única, troca de proprietário com débito, edição/inativação de imposto em uso e unicidade de IPTU por imóvel/ano. Suíte final: 43 testes.

## Etapa 9 — Rastreabilidade de pagamento e estorno

- `Pagamento` e `PagamentoPostRequestDto` receberam `meioPagamento` (PIX, BOLETO, DINHEIRO, CARTAO, TRANSFERENCIA ou BALCAO; default `BALCAO`) e `codigoAutenticacao` (opcional, até 100 caracteres), expostos no `PagamentoGetResponseDto` sem remover campos existentes.
- Estorno com rastreabilidade formal: `motivoEstorno`, `estornadoPor` (login do usuário autenticado) e `estornadoEm`; `DELETE /pagamentos/delete/{id}` aceita `?motivo=`, usa `"Estorno administrativo"` como default e rejeita motivos informados com menos de 5 caracteres.
- Teste de integração valida a gravação do meio de pagamento e a persistência da trilha de estorno; suíte final: 44 testes.

## Etapa 10 — Histórico de estornos na API

- `GET /pagamentos/findall?incluirEstornados=true` retorna também os pagamentos inativos com status `ESTORNADO` e os campos `motivoEstorno`, `estornadoPor` e `estornadoEm`; sem o parâmetro (padrão `false`) a listagem continua apenas com ativos.
- `GET /pagamentos/{id}` passa a retornar pagamentos estornados para ADMIN, FISCAL e ATENDENTE.
- Duplo estorno retorna 400 com a mensagem `"Pagamento já estornado"`. O bloco inalcançável de verificação foi removido e a regra passou para a busca usada pelas operações de escrita.
- Testes de integração cobrem a listagem sem e com `incluirEstornados` e o duplo estorno; suíte final: 64 testes.

## Etapa 11 — Data de pagamento somente hoje

- `POST /pagamentos/save` rejeita `dataPagamento` diferente da data atual no fuso `America/Bahia` com 400 e a mensagem `"A data do pagamento deve ser a data de hoje"`; quando o campo é omitido, a data usada é a de hoje nesse mesmo fuso.
- A validação `@PastOrPresent` foi removida do DTO para que datas passadas e futuras retornem a mesma mensagem de negócio.
- Testes de integração cobrem data retroativa e data futura; suíte final: 65 testes.

## Etapa 12 — Proteção de administradores e autoalteração

- `UsuarioService` identifica o usuário logado pelo `SecurityContext` (JWT) e bloqueia alteração do próprio `nivelAcesso` e autodesativação com 400: `"Você não pode alterar o próprio perfil nem desativar a própria conta."`.
- O último `ADMIN` ativo não pode ser rebaixado nem desativado: a contagem de ADMIN ativos é feita no banco antes da mudança, retornando 400 com `"Não é possível remover o último administrador ativo."`.
- A proteção existente da conta raiz `admin` foi mantida.
- Testes de integração cobrem auto-rebaixamento, autodesativação, rebaixamento do último ADMIN e o caso permitido (ADMIN rebaixa outro ADMIN com dois ativos).
- Os CPFs fixos dos testes passaram a ser gerados aleatoriamente (válidos), pois os dados de demonstração no banco de desenvolvimento usavam os mesmos valores.

## Etapa 13 — IPTU único por exercício e detalhes do pagamento

- `ImpostoService`: cadastro e edição de IPTU ativo com exercício já ocupado por outro IPTU ativo retornam 400 com `"Já existe um IPTU ativo para o exercício XXXX."`; na edição o próprio registro é ignorado.
- `LancamentoImpostoService`: duplicidade validada por imóvel + exercício + tipo de imposto (IPTU), inclusive na troca de imposto de um lançamento existente (consulta que ignora o próprio lançamento).
- `PagamentoGetResponseDto`: expõe `numeroParcela`, `totalParcelas`, `dataVencimento` e `contribuinteNome` do boleto.
- Confirmado por teste que `GET /pagamentos/findall?incluirEstornados=true` retorna `motivoEstorno`, `estornadoPor` e `estornadoEm`.
- Testes de integração cobrem IPTU duplicado no cadastro, edição do próprio IPTU, edição para exercício ocupado e duplicidade de lançamento por tipo. Suíte final: 72 testes.

> Regra substituída na Etapa 16: a unicidade passou a ser por descrição + exercício + ativo, permitindo impostos distintos no mesmo exercício e no mesmo imóvel.

## Etapa 14 — Perfil GERENTE, RBAC de impostos e feriados de Central-BA

- Perfil `GERENTE` adicionado aos níveis aceitos (o projeto representa o perfil como `String`, sem enum): DTOs de usuário e validação central do `UsuarioService`.
- `ImpostoController`: criação, edição e inativação restritas a `ADMIN` e `GERENTE`; `FISCAL` passa a ter apenas consulta, como `ATENDENTE`. O `ImpostoService` reforça a mesma regra para chamadas autenticadas.
- `GERENTE` recebeu as mesmas permissões operacionais do `FISCAL` nos controllers de imóveis, lançamentos, pagamentos e contribuintes (também boletos e dashboard), incluindo a edição de dados fiscais do imóvel no `ImovelService`.
- Gestão de usuários permanece exclusiva do `ADMIN`.
- `IPTU_FERIADOS_MUNICIPAIS` passa a ter fallback `05-06,08-12` (Central-BA) em `application.properties` e `application-prod.properties`, mantendo a variável de ambiente como sobrescrita; teste cobre 2027-05-06 e 2027-08-12.
- Testes de integração: `FISCAL` recebe 403 ao criar/editar/inativar imposto e `GERENTE` executa as três ações. Suíte final: 74 testes.

## Etapa 15 — Alteração da própria senha e redefinição pelo ADMIN

- `PATCH /usuarios/minha-senha` liberado para qualquer perfil autenticado (`ADMIN`, `GERENTE`, `FISCAL`, `ATENDENTE`), com `senhaAtual` e `novaSenha` obrigatórias.
- `UsuarioService.alterarMinhaSenha`: usuário obtido do `SecurityContext` (nunca do payload), conferência da senha atual com `PasswordEncoder.matches`, bloqueio de nova senha igual à atual, validação da regra de força (mínimo 6 caracteres, letra e número) e gravação do novo hash BCrypt. Erros de negócio retornam 400.
- `PUT /usuarios/update`: campo `senha` opcional. Quando preenchido, a força é validada e o hash BCrypt é atualizado; quando nulo ou vazio, a senha atual é preservada, mantendo as travas da conta `admin` e do último `ADMIN`.
- Testes de integração cobrem alteração pelo `FISCAL` (204 e login com a nova senha), `senhaAtual` incorreta (400), nova senha igual à atual (400), senha fraca (400) e redefinição pelo `ADMIN` via `PUT`, incluindo preservação da senha quando o campo não é enviado. Suíte final: 77 testes.

## Etapa 16 — Múltiplos tributos distintos por exercício e por imóvel

- `ImpostoRepository`: consultas de duplicidade por descrição (ignorando caixa) + exercício + ativo, com variante `IdNot` para a edição.
- `ImpostoService`: substituída a regra de "um IPTU ativo por exercício" pela unicidade de descrição normalizada (`trim`) + exercício + ativo. A mensagem passa a ser `"Já existe um imposto ativo com a descrição '<descrição>' para o exercício <ano>."`. Impostos distintos (ex.: IPTU e ITBI do mesmo ano) podem coexistir.
- `LancamentoImpostoRepository`/`LancamentoImpostoService`: a duplicidade passou a ser por imóvel + imposto (lançamentos ativos), não mais por imóvel + exercício + tipo IPTU. Dois impostos distintos podem ser lançados no mesmo imóvel; repetir o mesmo imposto retorna `"Já existe um lançamento ativo do imposto '<descrição>' para este imóvel."`. A mesma regra vale ao trocar o imposto de um lançamento existente.
- `Imposto` não possuía restrição de unicidade isolada em `anoExercicio`; nada foi removido na entidade.
- Testes: bloqueio de descrição repetida (inclusive com caixa/espaços diferentes), permissão de impostos distintos no mesmo exercício, permissão de lançamentos de impostos distintos no mesmo imóvel e bloqueio do lançamento repetido. Suíte final: 79 testes.

## O que ficou de fora (e por quê)

- **Flyway/Liquibase e índices únicos parciais** (achado 11 e parte de 4/12/13): o projeto continua com `ddl-auto=update` sobre um banco já existente. Adotar migrations exigiria baseline do esquema atual e tratamento dos dados legados. A unicidade entre registros ativos foi garantida na camada de serviço com verificações e locks pessimistas.
- **Vigência/histórico de alíquotas** (achado 8): não foi criada tabela de versões de alíquota. Foram implementadas as proteções imediatas: imposto ativo, ano de exercício igual ao lançamento e bloqueio de alteração de lançamento que já tenha boletos.
- **Mascaramento de dados pessoais por perfil** (achado 14): todos os perfis autenticados ainda veem os dados completos de contribuintes.
- **`@SQLRestriction("ativo = true")` global** (achado 12): as consultas usadas foram ajustadas explicitamente para `AndAtivoTrue`, mas relacionamentos carregados por id ainda podem enxergar registros inativos.
- **Código de barras FEBRABAN real** (achado 10): conforme o escopo, o código é simulado, com 44 dígitos e DV próprio, sem validade bancária.
- **Frontend**: o repositório `prg04projetoweb` não foi alterado; o trabalho foi feito apenas no backend.
