# Relatório de Auditoria Técnica e de Regras de Negócio — SGTM Backend

Escopo auditado (somente leitura): módulos `imovel`, `imposto`, `lancamento`, `boleto`, `pagamento`, `usuario`, `infrastructure` (e `contribuinte` exclusivamente nos pontos de integridade de CPF/CNPJ, endereço e exposição de dados que impactam os módulos citados).

---

## Achados por Severidade

### CRÍTICO

1. **Ausência total de autenticação e autorização nos endpoints (Spring Security ausente)**
   - **Onde está:** `prg04sgtm-backend/pom.xml:32-74`; todos os controllers (`UsuarioController.java:32-131`, `ContribuinteController.java:32-120`, `ImovelController.java:32-120`, `ImpostoController.java:32-120`, `LancamentoImpostoController.java:32-120`, `BoletosPrefeituraController.java:34-138`, `PagamentoController.java:32-120`); `UsuarioController.java:128-131`.
   - **Impacto:** Toda a API é pública. `POST /usuarios/login` apenas valida credenciais e devolve `UsuarioGetResponseDto` sem emitir JWT ou sessão. Qualquer cliente anônimo pode criar usuário `ADMIN`, alterar alíquotas de IPTU, emitir/alterar boletos, baixar ou estornar pagamentos e consultar dados pessoais de todos os contribuintes (IDOR irrestrito).
   - **Correção sugerida:** Adicionar `spring-boot-starter-security` com autenticação stateless (JWT) ou sessão gerenciada, exigir autenticação por padrão (`anyRequest().authenticated()`), liberando apenas `POST /usuarios/login` (e eventual healthcheck).

2. **Senhas armazenadas e comparadas em texto plano + credenciais padrão conhecidas**
   - **Onde está:** `ProgramInitializer.java:30-36` (login/senha padrão de demonstração); `UsuarioService.java:34-45`, `81-83`, `145` (`usuario.getSenha().equals(senha)`).
   - **Impacto:** Vazamento do banco ou logs expõe todas as senhas em claro; comparação direta por `equals` favorece ataques de temporização; qualquer instância inicializada subia com credenciais padrão ativas e sem troca obrigatória de senha.
   - **Correção sugerida:** Criptografar senhas com `PasswordEncoder` (`BCryptPasswordEncoder` ou `Argon2PasswordEncoder`) no cadastro, atualização e autenticação; parametrizar a senha inicial via variável de ambiente e exigir troca no primeiro login.

3. **Ausência de RBAC, segregação de funções e spoofing de operador no pagamento**
   - **Onde está:** `UsuarioService.java:201-207` (valida `ADMIN|FISCAL|ATENDENTE` apenas como texto); `PagamentoPostRequestDto.java:21-23`; `PagamentoPutRequestDto.java:25-27`; `PagamentoService.java:52,69-73`.
   - **Impacto:** O perfil `nivelAcesso` não restringe nenhuma operação. Além disso, `POST /pagamentos/save` e `PUT /pagamentos/update` aceitam `usuarioId` no corpo da requisição, permitindo que qualquer pessoa registre ou altere baixas financeiras em nome de outro servidor (quebra de responsabilização e auditoria).
   - **Correção sugerida:** Aplicar `@PreAuthorize` nos controllers separando funções (ex.: quem lança/configura imposto não pode isentar/cancelar ou baixar pagamento sozinho) e obter o `Usuario` operador exclusivamente do `SecurityContextHolder` (usuário autenticado), removendo `usuarioId` dos DTOs de pagamento.

4. **Race condition permite pagamento duplicado e lançamento duplicado**
   - **Onde está:** `PagamentoService.java:55-80`; `Pagamento.java:45-47`; `LancamentoImpostoService.java:58-72`; `LancamentoImpostoRepository.java:36`.
   - **Impacto:** Não há lock pessimista, `@Version` (lock otimista), chave de idempotência nem constraint única parcial no banco. Sob o isolamento padrão `READ COMMITTED` do PostgreSQL, duas requisições simultâneas para o mesmo `boletoId` passam por `existsByBoletoPrefeituraIdAndAtivoTrue` e `"PAGO".equals(boleto.getStatus())` antes do commit e gravam dois pagamentos ativos para o mesmo boleto. O mesmo ocorre em lançamentos concorrentes no mesmo exercício.
   - **Correção sugerida:** Usar `@Lock(LockModeType.PESSIMISTIC_WRITE)` ao carregar o boleto na baixa/estorno, adicionar `@Version` nas entidades financeiras e criar índices únicos parciais no PostgreSQL (ex.: `CREATE UNIQUE INDEX uk_pagamento_boleto_ativo ON tb_pagamento (boleto_id) WHERE ativo = true` e equivalente em `tb_lancamento_imposto (imovel_id, imposto_id, ano) WHERE ativo = true`).

5. **Uso de `Double`/`double` para valores monetários e perda/excesso de centavos no parcelamento**
   - **Onde está:** `Imovel.java:44,59-63`; `ImpostoIPTU.java:29,32,38-56`; `LancamentoImposto.java:42,74-75`; `BoletosPrefeitura.java:37`; `Pagamento.java:37`.
   - **Impacto:** Ponto flutuante binário (`Double`) acumula erros de representação em cálculos tributários. Além disso, `LancamentoImposto.gerarBoletosPrefeitura` (`LancamentoImposto.java:74-75`) arredonda `valorTotalCalculado / quantidadeParcelas` e replica o mesmo valor para todas as parcelas sem ajustar o resíduo de centavos (ex.: R$ 100,00 em 3x gera 3 boletos de R$ 33,33 = R$ 99,99; em 6x gera 6 × R$ 16,67 = R$ 100,02), gerando divergência contábil entre lançamento e boletos.
   - **Correção sugerida:** Migrar todos os campos monetários, áreas e alíquotas para `BigDecimal` com `@Column(precision = ..., scale = ...)` e `RoundingMode.HALF_UP`; calcular `valorBase = total.divide(n, 2, RoundingMode.DOWN)` (ou `HALF_UP`) e somar o resto (`total.subtract(valorBase.multiply(n))`) na 1ª ou última parcela para que a soma dos boletos seja exatamente igual a `valorTotalCalculado`.

6. **Transições de status de boleto permitem quitação sem pagamento e alteração de boleto pago**
   - **Onde está:** `BoletosPrefeituraService.java:52-69,109-123,149-156`; `BoletosPrefeituraController.java:100-107,134-138`.
   - **Impacto:** `PATCH /boletos/{id}/status` permite mudar `PENDENTE`/`VENCIDO` diretamente para `PAGO` sem criar registro em `tb_pagamento`, além de permitir `PAGO -> VENCIDO`. Já `PUT /boletos/update` (`BoletosPrefeituraService.java:64-67`) e `POST /boletos/save` (`BoletosPrefeituraService.java:41-44`) nem sequer bloqueiam `PAGO -> PENDENTE` e permitem editar `valorBoleto` e `dataVencimento` de um boleto já `PAGO`.
   - **Correção sugerida:** Proibir transição para `PAGO` fora de `PagamentoService`; bloquear `PUT /boletos/update` e qualquer mudança manual de status quando `status == "PAGO"`; restringir alterações manuais de `PENDENTE` ↔ `VENCIDO` (idealmente automatizar vencimento via job/consulta).

---

### ALTO

7. **Valor venal fixo no código e desconexão com `Imovel.valorVenal`**
   - **Onde está:** `Imovel.java:43-44,59-63`; `ImovelService.java:183-185`; `ImpostoIPTU.java:38`.
   - **Impacto:** `Imovel.calcularValorVenal()` fixa no código `500.0` (terreno) e `800.0` (construção) por m². Embora `Imovel.valorVenal` seja campo obrigatório validado no cadastro, `ImpostoIPTU.calcularImposto()` ignora `imovel.getValorVenal()` e usa os valores hardcoded. Qualquer atualização de valor venal no cadastro do imóvel não tem efeito no IPTU lançado, e mudanças na Planta Genérica de Valores exigem recompilação e deploy.
   - **Correção sugerida:** Parametrizar valores de m² / fatores por zona e vigência em tabela no banco (ou usar `Imovel.valorVenal` com cálculo auditável e versionado por exercício) e eliminar constantes monetárias fixas do código.

8. **Alíquotas sem controle de vigência/histórico e cálculo sem consistência de exercício**
   - **Onde está:** `Imposto.java:36-37`; `ImpostoIPTU.java:28-33`; `ImpostoService.java:44-65`; `LancamentoImposto.java:63-69`; `LancamentoImpostoService.java:50-69,79-97`.
   - **Impacto:**
     - `LancamentoImpostoService.salvar` não valida se `imposto.getAtivo()` é `true` nem se `imposto.getAnoExercicio()` coincide com o ano do lançamento (que é forçado para `LocalDate.now().getYear()` em `LancamentoImposto.java:68`).
     - `PUT /impostos/update` altera alíquotas in-place sem vigência/versionamento, destruindo o parâmetro histórico usado em lançamentos passados.
     - `LancamentoImpostoService.atualizar` recalcula `valorTotalCalculado` ao trocar `impostoId`, mas **não atualiza nem invalida os `BoletosPrefeitura` já gerados**, deixando boletos emitidos com valor antigo.
   - **Correção sugerida:** Exigir `imposto.ativo == true` e `imposto.anoExercicio == anoLancamento`; tornar alíquotas imutáveis após uso em lançamento (criar nova vigência/versão); bloquear alteração direta de lançamento com boletos pagos ou implementar fluxo explícito de retificação/cancelamento com reemissão de boletos.

9. **Baixa de pagamento ignora vencimento, valor pago real, boleto inativo e usuário inativo**
   - **Onde está:** `PagamentoService.java:55-75`; `Pagamento.java:54-64`; `PagamentoPostRequestDto.java:15-24`; `BoletosPrefeitura.java:53-55`.
   - **Impacto:**
     - `PagamentoService.salvar` não verifica `boleto.getAtivo()` (baixa boleto excluído), `lancamentoImposto.getAtivo()`, nem `usuario.getAtivo()`.
     - Não verifica `dataVencimento` nem `status == "VENCIDO"` (o método `BoletosPrefeitura.verificarVencimento()` nunca é chamado no sistema), permitindo quitar boleto vencido pelo valor original sem juros, multa ou correção.
     - Não recebe `valorPago` nem `dataPagamento` no DTO, assumindo sempre quitação integral na data atual, o que impede conciliação com valor efetivamente arrecadado (pagamento a maior/menor).
   - **Correção sugerida:** Validar `ativo == true` em boleto, lançamento e operador; impedir baixa simples de boleto vencido sem rotina de atualização de encargos (juros/multa/correção parametrizados); registrar `valorPago` e `dataPagamento` informados/conciliados validando divergências.

10. **Código de barras aleatório fora do padrão bancário e sem checagem de colisão**
    - **Onde está:** `LancamentoImposto.java:80-85`; `BoletosPrefeituraService.java:34-40`; `BoletosPrefeituraPostRequestDto.java:19-21`; `BoletosPrefeituraRepository.java:39`.
    - **Impacto:** O código de barras é gerado com 44 dígitos aleatórios via `Math.random()`, sem padrão FEBRABAN (dígito verificador, código do órgão, valor, vencimento) e sem consultar `findByNumeroCodigoBarras` antes de salvar. Em caso de colisão ou código manual repetido, o `save` falha com `DataIntegrityViolationException` (HTTP 409). Em `POST /boletos/save`, códigos manuais também não têm validação de formato numérico nem tamanho mínimo de 44 dígitos (`@Size(max = 44)`).
    - **Correção sugerida:** Implementar gerador de código de barras/linha digitável segundo layout oficial FEBRABAN (Segmento Prefeituras) com dígito verificador e sequência única (`Sequence` no banco), evitando aleatoriedade e colisão.

11. **`ddl-auto=update` sem ferramenta de migrations (Flyway/Liquibase)**
    - **Onde está:** `application.properties:16`; `pom.xml:32-74`.
    - **Impacto:** Alterações automáticas pelo Hibernate em produção podem causar incompatibilidades silenciosas, não removem colunas/constraints antigas e impedem a criação de índices únicos parciais, constraints de verificação (`CHECK`) e scripts versionados de evolução de dados.
    - **Correção sugerida:** Trocar para `spring.jpa.hibernate.ddl-auto=validate` e adotar Flyway ou Liquibase para versionar todo o DDL e constraints.

12. **Soft delete inconsistente: inativação deixa filhos órfãos/inconsistentes e bloqueia novos lançamentos**
    - **Onde está:** `LancamentoImpostoRepository.java:36`; `LancamentoImpostoService.java:59-64`; `LancamentoImposto.java:99-104`; `ImovelService.java:143-156,198-202`; `ContribuinteService.java:120-133`; `BoletosPrefeituraRepository.java:27`.
    - **Impacto:**
      - `existsByImovelIdAndImpostoIdAndAno` não filtra `ativo = true`: após inativar um lançamento no ano, não é possível lançar novamente o mesmo imposto para o imóvel naquele ano.
      - `LancamentoImposto.inativar()` seta `ativo = false` nos boletos filhos **mesmo que já existam boletos `PAGO` ou pagamentos ativos vinculados**, corrompendo a integridade financeira.
      - `ImovelService.salvar` aceita vincular imóvel a contribuinte inativo (`contribuinteRepository.findById` sem checar `ativo`).
      - Nenhuma entidade usa `@SQLRestriction("ativo = true")`, tornando qualquer relacionamento `@ManyToOne` ou query derivada sem `AndAtivoTrue` (ex.: `BoletosPrefeituraRepository.findByLancamentoImpostoId`) propensa a carregar registros inativos.
    - **Correção sugerida:** Bloquear inativação de `LancamentoImposto`, `Imovel` ou `Contribuinte` quando houver boletos pagos/pagamentos ativos ou débitos em aberto; filtrar `AndAtivoTrue` em todas as verificações de existência/relacionamento; exigir `ativo = true` em associações.

13. **Validação e unicidade frágeis de CPF/CNPJ**
    - **Onde está:** `ContribuinteService.java:42-45,64-67,195-205`; `Contribuinte.java:39-40`.
    - **Impacto:** `validarCpfCnpj` verifica apenas se há 11 ou 14 dígitos, sem calcular dígitos verificadores nem rejeitar sequências repetidas (`00000000000`). Além disso, `Contribuinte.cpfCnpj` não tem `unique = true` no banco; duas requisições simultâneas podem cadastrar o mesmo CPF/CNPJ.
    - **Correção sugerida:** Validar dígitos verificadores de CPF e CNPJ (ex.: algoritmo módulo 11 ou `@CPF`/`@CNPJ` via Hibernate Validator customizado) e adicionar constraint única no banco (preferencialmente índice único parcial para `ativo = true` se permitir recadastro após inativação).

---

### MÉDIO

14. **Todos os `*GetResponseDto` omitem o `id` da entidade e expõem dados sem mascaramento**
    - **Onde está:** `UsuarioGetResponseDto.java:15-39`; `ContribuinteGetResponseDto.java:16-48`; `ImovelGetResponseDto.java:16-58`; `ImpostoGetResponseDto.java:16-50`; `LancamentoImpostoGetResponseDto.java:16-70`; `BoletosPrefeituraGetResponseDto.java:16-51`; `PagamentoGetResponseDto.java:16-58`.
    - **Impacto:** Nenhum DTO de resposta retorna o `id` do recurso criado/listado, inviabilizando o uso pelo front-end para chamar `GET /{id}`, `PUT /update` ou `DELETE /delete/{id}` (quebrando inclusive o fluxo de `testes-api.http:410,417`). Em paralelo, `ContribuinteGetResponseDto` retorna `cpfCnpj`, `email` e `telefone` sem mascaramento para qualquer perfil/chamada.
    - **Correção sugerida:** Incluir `id` nos DTOs de resposta e aplicar mascaramento/visibilidade condicional de dados pessoais conforme o perfil autorizado.

15. **Recursos inexistentes ou inativos retornam HTTP `400 Bad Request` em vez de `404 Not Found`**
    - **Onde está:** `ApiExceptionHandler.java:32-43`; todos os `*Service.buscarPorId` (ex.: `UsuarioService.java:99-102`, `BoletosPrefeituraService.java:78-82`); Javadocs dos controllers (ex.: `BoletosPrefeituraController.java:78`) e `testes-api.http:282-370`.
    - **Impacto:** Embora os controllers documentem e os testes manuais esperem `404 Not Found`, todo `"Recurso não encontrado."` lança `BusinessException`, que está mapeada fixamente para `400 Bad Request`, confundindo erros de validação com ausência de registro.
    - **Correção sugerida:** Criar `ResourceNotFoundException` mapeada para `404 Not Found` no `ApiExceptionHandler` e utilizá-la nas buscas por ID.

16. **Inconsistências entre DTOs e Services em operações `PUT` e validações**
    - **Onde está:** `LancamentoImpostoPutRequestDto.java:23-35` vs `LancamentoImpostoService.java:79-97`; `BoletosPrefeituraPutRequestDto.java:39-40` vs `BoletosPrefeituraService.java:52-69`; `UsuarioPutRequestDto.java:32-36` vs `UsuarioService.java:80-83`; `PagamentoService.java:84-132`; `ContribuinteService.java:75-93`; `ImovelService.java:92-108,222-224`.
    - **Impacto:**
      - `PUT /lancamentos/update` exige `imovelId` e `quantidadeParcelas` no DTO, mas o service os ignora.
      - `PUT /boletos/update` aceita `lancamentoId` no DTO, mas o service o ignora.
      - `PUT /usuarios/update` obriga senha no DTO, contradizendo a regra opcional do service.
      - `PUT /pagamentos/update` permite trocar o `boletoId` de um pagamento existente estornando o anterior silenciosamente (sem trilha de estorno), e acessa `getBoletoPrefeitura().getId()` sem checagem de nulo no service.
      - `ContribuinteService.atualizar` e `ImovelService.atualizar` mesclam `endereco` antes de validar e sem checar `enderecoNovo == null`; `ImovelService.validarEndereco` não valida tamanho `2` da UF como `ContribuinteService.validarEndereco`.
    - **Correção sugerida:** Alinhar contratos DTO ↔ Service, validar antes de mutar estado gerenciado, unificar validação de `Endereco` em um componente compartilhado e proibir troca de boleto via `PUT /pagamentos/update` (usar estorno + novo pagamento).

17. **Enumeração de logins na autenticação e ausência de auditoria/histórico imutável**
    - **Onde está:** `UsuarioService.java:137-150`; todas as entidades (ausência de campos/tabelas de auditoria); `BoletosPrefeitura.java:83-93` (`System.out.printf`); `application.properties:15` (`spring.jpa.show-sql=true`); `ApiExceptionHandler.java:125-137`.
    - **Impacto:**
      - `autenticar` retorna mensagens distintas para login inexistente, conta inativa e senha errada, permitindo enumeração de usuários.
      - Não há registro imutável de quem alterou alíquotas, valores venais, status de boletos ou estornou pagamentos (apenas `usuario_id` em `tb_pagamento`, passível de sobrescrita via `PUT /pagamentos/update`).
      - `show-sql=true` e `System.out.printf` poluem stdout sem controle de nível de log; `handleExceptionInternal` devolve `exception.getMessage()` ao cliente.
    - **Correção sugerida:** Unificar mensagem de erro de login (`"Credenciais inválidas."`), implementar auditoria de eventos críticos (ex.: Hibernate Envers ou tabela de log append-only com ator, timestamp, antes/depois), desativar `show-sql` em produção e sanitizar mensagens de erro 5xx.

---

### BAIXO

18. **Bugs pontuais em regras auxiliares e inicialização**
    - **Onde está:** `ProgramInitializer.java:24` (`findAll(Pageable.ofSize(1)).isEmpty()`); `LancamentoImposto.java:73,88` (`this.boletos.clear()` e `LocalDate.now().plusMonths(i)`); `Imposto.java:25` (`@Inheritance(JOINED)` com `ImpostoPostRequestDto.java:39` acoplado a `ImpostoIPTU`); `BoletosPrefeituraService.java:29-49` (não valida se `lancamentoImposto` existe/está ativo).
    - **Impacto:** Se o usuário `admin` for inativado diretamente no banco, o `ProgramInitializer` tentará recriar login `"admin"` duplicado na próxima subida. `BoletosPrefeituraService.salvar` pode falhar com erro de FK (HTTP 409) se `lancamentoId` não existir.
    - **Correção sugerida:** No `ProgramInitializer`, verificar existência via `usuarioRepository.count() == 0`; validar existência/status ativo de `LancamentoImposto` em `BoletosPrefeituraService.salvar`.

19. **Cobertura de testes automatizados praticamente inexistente**
    - **Onde está:** `src/test/java/br/com/ifba/ApplicationTests.java:1-13`; `src/test/java/br/com/ifba/DtoEntityMappingTest.java:1-94`.
    - **Impacto:** Existem apenas 1 teste de contexto (`contextLoads`, dependente de PostgreSQL local via `.env` [INFERÊNCIA]) e 2 testes de mapeamento DTO-entidade. Nenhuma regra tributária, financeira, de concorrência ou endpoint HTTP é testada automaticamente.
    - **Correção sugerida — O que testar primeiro (ordem de prioridade):**
      1. **Cálculo e parcelamento de IPTU (`ImpostoIPTU`, `LancamentoImposto`):** terreno vs edificado, precisão decimal (`BigDecimal`), arredondamento e soma exata das parcelas (`1` a `12`).
      2. **Pagamento, estorno e concorrência (`PagamentoService`, `BoletosPrefeituraService`):** bloqueio de pagamento duplicado inclusive em chamadas paralelas, rejeição de boleto vencido/inativo/pago, bloqueio de transições inválidas de status e reabertura correta no estorno.
      3. **Integridade e soft delete (`LancamentoImpostoService`, `ImovelService`, `ContribuinteService`):** impedimento de inativar lançamento com boleto pago, recriação após inativação no mesmo ano, validação de dígitos verificadores de CPF/CNPJ.
      4. **Segurança e camada web (`MockMvc` / Testcontainers):** login com hash, bloqueio `401`/`403` por perfil, retorno `404` para inexistentes/inativos e ausência de exposição indevida de dados.
