package br.com.ifba.web;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.boleto.service.BoletoValorService;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.contribuinte.service.ContribuinteIService;
import br.com.ifba.endereco.entity.Endereco;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.imovel.service.ImovelIService;
import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import br.com.ifba.imposto.repository.ImpostoRepository;
import br.com.ifba.imposto.service.ImpostoIService;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.lancamento.service.LancamentoImpostoIService;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.pagamento.repository.PagamentoRepository;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import br.com.ifba.usuario.service.UsuarioIService;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Testes de integração da camada web (segurança, pagamento, estorno e status).
 * A transação é revertida ao final de cada teste.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class ApiIntegrationTest {

    private static final String CPF_VALIDO = gerarCpfValido();

    private static final String CPF_VALIDO_2 = gerarCpfValidoDiferenteDe(CPF_VALIDO);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioIService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ContribuinteIService contribuinteService;

    @Autowired
    private ImovelIService imovelService;

    @Autowired
    private ImpostoIService impostoService;

    @Autowired
    private ImpostoRepository impostoRepository;

    @Autowired
    private LancamentoImpostoIService lancamentoService;

    @Autowired
    private BoletosPrefeituraRepository boletoRepository;

    @Autowired
    private PagamentoRepository pagamentoRepository;

    @Autowired
    private BoletoValorService boletoValorService;

    private String loginAtendente;

    private String loginFiscal;

    private String loginAdmin;

    private String loginGerente;

    private Long idAdmin;

    private String tokenAtendente;

    private String tokenFiscal;

    private String tokenAdmin;

    private String tokenGerente;

    @BeforeEach
    void setUp() throws Exception {
        inativarIptusExistentes();
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        loginAtendente = "it_atend_" + sufixo;
        loginFiscal = "it_fiscal_" + sufixo;
        loginAdmin = "it_admin_" + sufixo;
        loginGerente = "it_ger_" + sufixo;

        usuarioService.salvar(criarUsuario("Atendente Teste", loginAtendente,
                "senha123", "ATENDENTE"));
        usuarioService.salvar(criarUsuario("Fiscal Teste", loginFiscal,
                "senha123", "FISCAL"));
        usuarioService.salvar(criarUsuario("Gerente Teste", loginGerente,
                "senha123", "GERENTE"));
        idAdmin = usuarioService.salvar(criarUsuario("Admin Teste", loginAdmin,
                "senha123", "ADMIN")).getId();

        tokenAtendente = login(loginAtendente, "senha123");
        tokenFiscal = login(loginFiscal, "senha123");
        tokenAdmin = login(loginAdmin, "senha123");
        tokenGerente = login(loginGerente, "senha123");
    }

    @Test
    void endpointsExigemTokenEUsamJsonPadronizado() throws Exception {
        mockMvc.perform(get("/imoveis/findall"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void loginDevolveTokenSemExporSenhaEBloqueiaPerfilSemPermissao() throws Exception {
        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"senha123"}
                                """.formatted(loginAtendente)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.nome").value("Atendente Teste"))
                .andExpect(jsonPath("$.nivelAcesso").value("ATENDENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"errada123"}
                                """.formatted(loginAtendente)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // ATENDENTE não administra usuários.
        mockMvc.perform(get("/usuarios/findall")
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void fiscalAlteraPropriaSenhaComSucesso() throws Exception {
        mockMvc.perform(patch("/usuarios/minha-senha")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual":"senha123","novaSenha":"novaSenha456"}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"novaSenha456"}
                                """.formatted(loginFiscal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // A senha antiga deixa de autenticar.
        mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"senha123"}
                                """.formatted(loginFiscal)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejeitaAlteracaoDeSenhaComSenhaAtualIncorretaOuRepetida() throws Exception {
        mockMvc.perform(patch("/usuarios/minha-senha")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual":"senhaErrada1","novaSenha":"novaSenha456"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Senha atual incorreta."));

        mockMvc.perform(patch("/usuarios/minha-senha")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual":"senha123","novaSenha":"senha123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "A nova senha deve ser diferente da senha atual."));

        mockMvc.perform(patch("/usuarios/minha-senha")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual":"senha123","novaSenha":"semNumero"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "A senha deve conter pelo menos uma letra e um número."));

        // Nada foi alterado: o login continua com a senha original.
        assertNotNull(login(loginAtendente, "senha123"));
    }

    @Test
    void adminRedefineSenhaDeOutroUsuarioEPreservaQuandoNaoEnviada() throws Exception {
        Usuario atendente = usuarioRepository.findByLogin(loginAtendente).orElseThrow();

        mockMvc.perform(put("/usuarios/update")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": %d, "nome": "Atendente Teste", "login": "%s",
                                 "nivelAcesso": "ATENDENTE", "senha": "redefinida456"}
                                """.formatted(atendente.getId(), loginAtendente)))
                .andExpect(status().isNoContent());

        assertNotNull(login(loginAtendente, "redefinida456"));

        // Sem o campo senha, a edição preserva a senha atual.
        mockMvc.perform(put("/usuarios/update")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoUsuario(atendente.getId(), loginAtendente, "ATENDENTE")))
                .andExpect(status().isNoContent());

        assertNotNull(login(loginAtendente, "redefinida456"));
    }

    @Test
    void fiscalSoConsultaImpostoEnquantoGerenteAdministra() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        int ano = LocalDate.now().getYear();
        String corpo = """
                {"descricao": "IPTU RBAC %s", "anoExercicio": %d,
                 "aliquotaTerreno": 1.0, "aliquotaConstrucao": 1.0}
                """.formatted(sufixo, ano);

        mockMvc.perform(post("/impostos/save")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isForbidden());

        String resposta = mockMvc.perform(post("/impostos/save")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long impostoId = ((Number) JsonPath.read(resposta, "$.id")).longValue();

        mockMvc.perform(get("/impostos/findall")
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isOk());

        String corpoEdicao = """
                {"id": %d, "descricao": "IPTU RBAC %s editado", "anoExercicio": %d,
                 "aliquotaTerreno": 2.0, "aliquotaConstrucao": 1.0}
                """.formatted(impostoId, sufixo, ano);

        mockMvc.perform(put("/impostos/update")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoEdicao))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/impostos/update")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoEdicao))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/impostos/delete/{id}", impostoId)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/impostos/delete/{id}", impostoId)
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isNoContent());
    }

    @Test
    void bloqueiaAutoRebaixamentoDePerfil() throws Exception {
        criarAdminExtra();

        mockMvc.perform(put("/usuarios/update")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoUsuario(idAdmin, loginAdmin, "FISCAL")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Você não pode alterar o próprio perfil nem desativar a própria conta."));

        assertEquals("ADMIN", usuarioRepository.findById(idAdmin).orElseThrow().getNivelAcesso());
    }

    @Test
    void bloqueiaAutodesativacao() throws Exception {
        criarAdminExtra();

        mockMvc.perform(delete("/usuarios/delete/{id}", idAdmin)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Você não pode alterar o próprio perfil nem desativar a própria conta."));

        assertTrue(usuarioRepository.findById(idAdmin).orElseThrow().getAtivo());
    }

    @Test
    void bloqueiaRebaixamentoDoUltimoAdminAtivo() throws Exception {
        inativarOutrosAdminsAtivos(idAdmin);

        mockMvc.perform(put("/usuarios/update")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoUsuario(idAdmin, loginAdmin, "ATENDENTE")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Não é possível remover o último administrador ativo."));

        assertEquals("ADMIN", usuarioRepository.findById(idAdmin).orElseThrow().getNivelAcesso());
    }

    @Test
    void permiteAdminRebaixarOutroAdminQuandoHaDoisAtivos() throws Exception {
        Usuario outroAdmin = criarAdminExtra();

        mockMvc.perform(put("/usuarios/update")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoUsuario(outroAdmin.getId(),
                                outroAdmin.getLogin(), "FISCAL")))
                .andExpect(status().isNoContent());

        assertEquals("FISCAL",
                usuarioRepository.findById(outroAdmin.getId()).orElseThrow().getNivelAcesso());
    }

    @Test
    void pagaBoletoVencidoComJurosEMultaBloqueiaDuplicadoEEstorna() throws Exception {
        BoletosPrefeitura boleto = criarBoletoVencido();
        ValorAtualizadoBoletoDto esperado = boletoValorService.calcular(boleto);

        assertTrue(esperado.getDiasAtraso() > 0);
        assertEquals(0, new BigDecimal("100.00").compareTo(esperado.getValorOriginal()));
        assertEquals(0, new BigDecimal("2.00").compareTo(esperado.getMulta()));
        assertTrue(esperado.getJuros().signum() > 0);

        String respostaValor = mockMvc.perform(
                        get("/boletos/{id}/valor-atualizado", boleto.getId())
                                .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasAtraso").value(esperado.getDiasAtraso()))
                .andReturn().getResponse().getContentAsString();
        BigDecimal totalRetornado = new BigDecimal(
                JsonPath.read(respostaValor, "$.valorTotal").toString());
        assertEquals(0, esperado.getValorTotal().compareTo(totalRetornado));

        String corpoPagamento = """
                {"boletoId": %d, "valorPago": %s}
                """.formatted(boleto.getId(), esperado.getValorTotal().toPlainString());

        String respostaPagamento = mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPagamento))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long pagamentoId = ((Number) JsonPath.read(respostaPagamento, "$.id")).longValue();

        assertEquals("PAGO",
                boletoRepository.findById(boleto.getId()).orElseThrow().getStatus());
        Pagamento pagamento = pagamentoRepository.findById(pagamentoId).orElseThrow();
        assertEquals(0, esperado.getValorTotal().compareTo(pagamento.getValorPago()));

        // Pagamento duplicado é bloqueado.
        mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPagamento))
                .andExpect(status().isBadRequest());

        // Quem registra pagamento não pode estornar.
        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isForbidden());

        // FISCAL pode estornar uma única vez.
        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isNoContent());

        assertNotEquals("PAGO",
                boletoRepository.findById(boleto.getId()).orElseThrow().getStatus());

        Pagamento estornado = pagamentoRepository.findById(pagamentoId).orElseThrow();
        assertEquals("Estorno administrativo", estornado.getMotivoEstorno());
        assertEquals(loginFiscal, estornado.getEstornadoPor());
        assertNotNull(estornado.getEstornadoEm());

        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Pagamento já estornado"));
    }

    @Test
    void registraMeioPagamentoERastreiaEstorno() throws Exception {
        BoletosPrefeitura boleto = criarBoletoVencido();
        ValorAtualizadoBoletoDto esperado = boletoValorService.calcular(boleto);

        String resposta = mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"boletoId": %d, "valorPago": %s,
                                 "meioPagamento": "pix", "codigoAutenticacao": "AUTH-123"}
                                """.formatted(boleto.getId(),
                                esperado.getValorTotal().toPlainString())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meioPagamento").value("PIX"))
                .andExpect(jsonPath("$.codigoAutenticacao").value("AUTH-123"))
                .andExpect(jsonPath("$.numeroParcela").value(1))
                .andExpect(jsonPath("$.totalParcelas").value(1))
                .andExpect(jsonPath("$.dataVencimento").value(boleto.getDataVencimento().toString()))
                .andExpect(jsonPath("$.contribuinteNome").value("Contribuinte Teste"))
                .andReturn().getResponse().getContentAsString();
        Long pagamentoId = ((Number) JsonPath.read(resposta, "$.id")).longValue();

        // Motivo informado com menos de 5 caracteres é rejeitado.
        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .param("motivo", "abc")
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .param("motivo", "Pagamento duplicado")
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isNoContent());

        Pagamento estornado = pagamentoRepository.findById(pagamentoId).orElseThrow();
        assertEquals("Pagamento duplicado", estornado.getMotivoEstorno());
        assertEquals(loginFiscal, estornado.getEstornadoPor());
        assertNotNull(estornado.getEstornadoEm());
    }

    @Test
    void listaEstornosApenasComIncluirEstornados() throws Exception {
        BoletosPrefeitura boleto = parcelasOrdenadas(criarLancamento(1)).get(0);
        Long pagamentoId = registrarPagamento(boleto);

        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoId)
                        .param("motivo", "Estorno para histórico")
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isNoContent());

        String semEstornados = mockMvc.perform(get("/pagamentos/findall")
                        .param("size", "1000")
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> ativos = JsonPath.read(semEstornados, "$.content");
        assertTrue(ativos.stream().noneMatch(item -> pagamentoId.equals(idDe(item))),
                "findall sem parâmetro não deve retornar o pagamento estornado");

        String comEstornados = mockMvc.perform(get("/pagamentos/findall")
                        .param("incluirEstornados", "true")
                        .param("size", "1000")
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> historico = JsonPath.read(comEstornados, "$.content");
        Map<String, Object> estornado = historico.stream()
                .filter(item -> pagamentoId.equals(idDe(item)))
                .findFirst()
                .orElseThrow();

        assertEquals("ESTORNADO", estornado.get("status"));
        assertEquals(Boolean.FALSE, estornado.get("ativo"));
        assertEquals("Estorno para histórico", estornado.get("motivoEstorno"));
        assertEquals(loginFiscal, estornado.get("estornadoPor"));
        assertNotNull(estornado.get("estornadoEm"));

        // O histórico continua legível por ATENDENTE e FISCAL (e ADMIN).
        mockMvc.perform(get("/pagamentos/{id}", pagamentoId)
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ESTORNADO"))
                .andExpect(jsonPath("$.motivoEstorno").value("Estorno para histórico"))
                .andExpect(jsonPath("$.estornadoPor").value(loginFiscal))
                .andExpect(jsonPath("$.estornadoEm").isNotEmpty());

        mockMvc.perform(get("/pagamentos/{id}", pagamentoId)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ESTORNADO"));
    }

    @Test
    void bloqueiaStatusPagoViaPatchEEdicaoDeBoletoPago() throws Exception {
        BoletosPrefeitura boleto = criarBoletoVencido();

        mockMvc.perform(patch("/boletos/{id}/status", boleto.getId())
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAGO\"}"))
                .andExpect(status().isBadRequest());

        // Reabrir como PENDENTE também é bloqueado após a data limite útil.
        mockMvc.perform(patch("/boletos/{id}/status", boleto.getId())
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDENTE\"}"))
                .andExpect(status().isBadRequest());

        assertEquals("VENCIDO",
                boletoRepository.findById(boleto.getId()).orElseThrow().getStatus());

        BoletosPrefeitura pago = boletoRepository.findById(boleto.getId()).orElseThrow();
        pago.setStatus("PAGO");
        boletoRepository.save(pago);

        mockMvc.perform(put("/boletos/update")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":%d,"valorBoleto":50.00,"dataVencimento":"2030-01-10"}
                                """.formatted(boleto.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaDataPagamentoRetroativa() throws Exception {
        BoletosPrefeitura boleto = parcelasOrdenadas(criarLancamento(1)).get(0);
        LocalDate ontem = LocalDate.now(ZoneId.of("America/Bahia")).minusDays(1);

        mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"boletoId": %d, "valorPago": %s, "dataPagamento": "%s"}
                                """.formatted(boleto.getId(),
                                boleto.getValorBoleto().toPlainString(), ontem)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A data do pagamento deve ser a data de hoje"));
    }

    @Test
    void rejeitaDataPagamentoFutura() throws Exception {
        BoletosPrefeitura boleto = parcelasOrdenadas(criarLancamento(1)).get(0);
        LocalDate amanha = LocalDate.now(ZoneId.of("America/Bahia")).plusDays(1);

        mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"boletoId": %d, "valorPago": %s, "dataPagamento": "%s"}
                                """.formatted(boleto.getId(),
                                boleto.getValorBoleto().toPlainString(), amanha)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("A data do pagamento deve ser a data de hoje"));
    }

    @Test
    void bloqueiaPagamentoForaDaOrdemDasParcelas() throws Exception {
        List<BoletosPrefeitura> parcelas = parcelasOrdenadas(criarLancamento(3));

        mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPagamento(parcelas.get(1))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPagamento(parcelas.get(0))))
                .andExpect(status().isCreated());
    }

    @Test
    void bloqueiaEstornoForaDaOrdemInversa() throws Exception {
        List<BoletosPrefeitura> parcelas = parcelasOrdenadas(criarLancamento(2));

        Long pagamentoPrimeira = registrarPagamento(parcelas.get(0));
        Long pagamentoSegunda = registrarPagamento(parcelas.get(1));

        // Primeira parcela não pode ser estornada enquanto a segunda estiver paga.
        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoPrimeira)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoSegunda)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/pagamentos/delete/{id}", pagamentoPrimeira)
                        .header("Authorization", "Bearer " + tokenFiscal))
                .andExpect(status().isNoContent());
    }

    @Test
    void bloqueiaParcelamentoAbaixoDoPisoMinimo() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);

        // Valor total 100,00: 12 parcelas de 8,33 ficam abaixo do piso de 30,00.
        BusinessException erro = assertThrows(BusinessException.class,
                () -> salvarLancamento(novoLancamento(imovel, imposto), 12));
        assertTrue(erro.getMessage().contains("mínimo"));
    }

    @Test
    void aplicaDescontoDeCotaUnica() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);

        LancamentoImposto lancamento = lancamentoService.salvar(
                novoLancamento(imovel, imposto), 1, true);

        // 10% sobre 100,00 => 90,00, refletido no boleto único.
        assertEquals(0, new BigDecimal("90.00")
                .compareTo(lancamento.getValorTotalCalculado()));
        assertEquals(1, lancamento.getBoletos().size());
        assertEquals(0, new BigDecimal("90.00")
                .compareTo(lancamento.getBoletos().get(0).getValorBoleto()));
    }

    @Test
    void bloqueiaTrocaDeProprietarioComDebitoEmAberto() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);
        salvarLancamento(novoLancamento(imovel, imposto), 1);

        Contribuinte novoProprietario = criarContribuinte(CPF_VALIDO_2);

        // ATENDENTE não pode trocar o proprietário.
        mockMvc.perform(put("/imoveis/update")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoImovel(imovel, novoProprietario.getId(), false)))
                .andExpect(status().isForbidden());

        // FISCAL pode, mas não com débito em aberto sem autorização explícita.
        mockMvc.perform(put("/imoveis/update")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoImovel(imovel, novoProprietario.getId(), false)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/imoveis/update")
                        .header("Authorization", "Bearer " + tokenFiscal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoAtualizacaoImovel(imovel, novoProprietario.getId(), true)))
                .andExpect(status().isNoContent());
    }

    @Test
    void bloqueiaEdicaoEInativacaoDeImpostoComLancamentoAtivo() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);
        salvarLancamento(novoLancamento(imovel, imposto), 1);

        mockMvc.perform(put("/impostos/update")
                        .header("Authorization", "Bearer " + tokenGerente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":%d,"descricao":"%s","anoExercicio":%d,
                                 "aliquotaTerreno":2.0000,"aliquotaConstrucao":2.0000}
                                """.formatted(imposto.getId(), imposto.getDescricao(),
                                imposto.getAnoExercicio())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/impostos/delete/{id}", imposto.getId())
                        .header("Authorization", "Bearer " + tokenGerente))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bloqueiaLancamentoRepetidoDoMesmoImpostoNoMesmoImovel() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);
        salvarLancamento(novoLancamento(imovel, imposto), 1);

        BusinessException erro = assertThrows(BusinessException.class,
                () -> salvarLancamento(novoLancamento(imovel, imposto), 1));

        assertEquals("Já existe um lançamento ativo do imposto '"
                + imposto.getDescricao() + "' para este imóvel.", erro.getMessage());
    }

    @Test
    void permiteLancarImpostosDistintosNoMesmoImovel() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Imovel imovel = criarImovel(criarContribuinte(CPF_VALIDO), sufixo);
        ImpostoIPTU primeiro = criarImposto(sufixo + "A");
        ImpostoIPTU segundo = criarImposto(sufixo + "B");

        LancamentoImposto lancamentoPrimeiro = salvarLancamento(
                novoLancamento(imovel, primeiro), 1);
        LancamentoImposto lancamentoSegundo = salvarLancamento(
                novoLancamento(imovel, segundo), 1);

        assertNotNull(lancamentoPrimeiro.getId());
        assertNotNull(lancamentoSegundo.getId());
        assertNotEquals(lancamentoPrimeiro.getImposto().getId(),
                lancamentoSegundo.getImposto().getId());
    }

    @Test
    void bloqueiaImpostoComMesmaDescricaoNoMesmoExercicio() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        ImpostoIPTU primeiro = criarImposto(sufixo);

        BusinessException erro = assertThrows(BusinessException.class,
                () -> criarImposto(sufixo));

        assertEquals("Já existe um imposto ativo com a descrição '"
                + primeiro.getDescricao() + "' para o exercício "
                + primeiro.getAnoExercicio() + ".", erro.getMessage());

        // A comparação ignora maiúsculas/minúsculas e espaços nas extremidades.
        ImpostoIPTU comEspacos = novoIptu(sufixo, primeiro.getAnoExercicio());
        comEspacos.setDescricao("  " + primeiro.getDescricao().toUpperCase() + "  ");
        BusinessException erroCaixa = assertThrows(BusinessException.class,
                () -> impostoService.salvar(comEspacos));

        assertEquals("Já existe um imposto ativo com a descrição '"
                + comEspacos.getDescricao() + "' para o exercício "
                + primeiro.getAnoExercicio() + ".", erroCaixa.getMessage());
    }

    @Test
    void permiteCadastrarImpostosDistintosNoMesmoExercicio() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        ImpostoIPTU primeiro = criarImposto(sufixo + "A");
        ImpostoIPTU segundo = criarImposto(sufixo + "B");

        assertEquals(primeiro.getAnoExercicio(), segundo.getAnoExercicio());
        assertNotEquals(primeiro.getId(), segundo.getId());
        assertNotEquals(primeiro.getDescricao(), segundo.getDescricao());
    }

    @Test
    void permiteEditarOProprioIptuNoMesmoExercicio() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        ImpostoIPTU imposto = criarImposto(sufixo);

        ImpostoIPTU dadosNovos = novoIptu(sufixo + "-edit", imposto.getAnoExercicio());
        dadosNovos.setAliquotaTerreno(new BigDecimal("2.0000"));

        Imposto atualizado = impostoService.atualizar(imposto.getId(), dadosNovos);

        assertEquals(new BigDecimal("2.0000"),
                ((ImpostoIPTU) atualizado).getAliquotaTerreno());
        assertEquals(imposto.getAnoExercicio(), atualizado.getAnoExercicio());
    }

    @Test
    void bloqueiaEditarImpostoParaDescricaoDeOutroAtivoNoMesmoExercicio() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        ImpostoIPTU primeiro = criarImposto(sufixo);
        ImpostoIPTU segundo = (ImpostoIPTU) impostoService.salvar(
                novoIptu(sufixo + "B", primeiro.getAnoExercicio() - 1));

        ImpostoIPTU dadosNovos = novoIptu(sufixo, primeiro.getAnoExercicio());

        BusinessException erro = assertThrows(BusinessException.class,
                () -> impostoService.atualizar(segundo.getId(), dadosNovos));

        assertEquals("Já existe um imposto ativo com a descrição '"
                + primeiro.getDescricao() + "' para o exercício "
                + primeiro.getAnoExercicio() + ".", erro.getMessage());
    }

    @Test
    void salvaEAtualizaImovelComGeorreferenciamentoEOpcionalidade() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Contribuinte contribuinte = criarContribuinte(CPF_VALIDO);

        String respostaComCoordenadas = mockMvc.perform(post("/imoveis/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inscricaoImobiliaria": "GEO-%s",
                                  "areaTerreno": 150.00,
                                  "areaConstruida": 90.00,
                                  "valorVenal": 200000.00,
                                  "contribuinteId": %d,
                                  "latitude": -11.1325,
                                  "longitude": -42.1135,
                                  "endereco": {
                                    "logradouro": "Praça da Matriz",
                                    "numero": "10",
                                    "bairro": "Centro",
                                    "cidade": "Central",
                                    "estado": "BA",
                                    "cep": "44940000"
                                  }
                                }
                                """.formatted(sufixo, contribuinte.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.latitude").value(-11.1325))
                .andExpect(jsonPath("$.longitude").value(-42.1135))
                .andReturn().getResponse().getContentAsString();

        Long imovelId = ((Number) JsonPath.read(respostaComCoordenadas, "$.id")).longValue();

        mockMvc.perform(put("/imoveis/update")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": %d,
                                  "inscricaoImobiliaria": "GEO-%s",
                                  "areaTerreno": 150.00,
                                  "areaConstruida": 90.00,
                                  "valorVenal": 200000.00,
                                  "contribuinteId": %d,
                                  "latitude": -11.1340,
                                  "longitude": -42.1150,
                                  "endereco": {
                                    "logradouro": "Praça da Matriz",
                                    "numero": "10",
                                    "bairro": "Centro",
                                    "cidade": "Central",
                                    "estado": "BA",
                                    "cep": "44940000"
                                  }
                                }
                                """.formatted(imovelId, sufixo, contribuinte.getId())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/imoveis/{id}", imovelId)
                        .header("Authorization", "Bearer " + tokenAtendente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitude").value(-11.134))
                .andExpect(jsonPath("$.longitude").value(-42.115));

        // Retrocompatibilidade: cadastro sem latitude e longitude continua válido.
        mockMvc.perform(post("/imoveis/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inscricaoImobiliaria": "LEG-%s",
                                  "areaTerreno": 120.00,
                                  "areaConstruida": 60.00,
                                  "valorVenal": 150000.00,
                                  "contribuinteId": %d,
                                  "endereco": {
                                    "logradouro": "Rua Antiga",
                                    "numero": "20",
                                    "bairro": "Centro",
                                    "cidade": "Salvador",
                                    "estado": "BA",
                                    "cep": "40000000"
                                  }
                                }
                                """.formatted(sufixo, contribuinte.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.latitude").value(nullValue()))
                .andExpect(jsonPath("$.longitude").value(nullValue()));
    }

    @Test
    void rejeitaCoordenadasForaDoIntervaloPermitido() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Contribuinte contribuinte = criarContribuinte(CPF_VALIDO);
        Imovel existente = criarImovel(contribuinte, sufixo);

        mockMvc.perform(post("/imoveis/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inscricaoImobiliaria": "INV-LAT-%s",
                                  "areaTerreno": 100.00,
                                  "areaConstruida": 50.00,
                                  "valorVenal": 100000.00,
                                  "contribuinteId": %d,
                                  "latitude": -90.5,
                                  "longitude": -42.1135,
                                  "endereco": {
                                    "logradouro": "Rua Teste",
                                    "numero": "1",
                                    "bairro": "Centro",
                                    "cidade": "Central",
                                    "estado": "BA",
                                    "cep": "44940000"
                                  }
                                }
                                """.formatted(sufixo, contribuinte.getId())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/imoveis/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inscricaoImobiliaria": "INV-LON-%s",
                                  "areaTerreno": 100.00,
                                  "areaConstruida": 50.00,
                                  "valorVenal": 100000.00,
                                  "contribuinteId": %d,
                                  "latitude": -11.1325,
                                  "longitude": 180.5,
                                  "endereco": {
                                    "logradouro": "Rua Teste",
                                    "numero": "1",
                                    "bairro": "Centro",
                                    "cidade": "Central",
                                    "estado": "BA",
                                    "cep": "44940000"
                                  }
                                }
                                """.formatted(sufixo, contribuinte.getId())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/imoveis/update")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": %d,
                                  "inscricaoImobiliaria": "%s",
                                  "areaTerreno": 100.00,
                                  "areaConstruida": 50.00,
                                  "valorVenal": 10000.00,
                                  "contribuinteId": %d,
                                  "latitude": 91.0,
                                  "longitude": -181.0,
                                  "endereco": {
                                    "logradouro": "Rua Teste",
                                    "numero": "1",
                                    "bairro": "Centro",
                                    "cidade": "Central",
                                    "estado": "BA",
                                    "cep": "44940000"
                                  }
                                }
                                """.formatted(existente.getId(), existente.getInscricaoImobiliaria(),
                                contribuinte.getId())))
                .andExpect(status().isBadRequest());
    }

    private String login(String login, String senha) throws Exception {
        String resposta = mockMvc.perform(post("/usuarios/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"%s"}
                                """.formatted(login, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    private Usuario criarUsuario(String nome, String login, String senha, String nivel) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setLogin(login);
        usuario.setSenha(senha);
        usuario.setNivelAcesso(nivel);
        usuario.setAtivo(true);
        return usuario;
    }

    private Usuario criarAdminExtra() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        return usuarioService.salvar(criarUsuario(
                "Admin Extra", "it_admx_" + sufixo, "senha123", "ADMIN"));
    }

    private String corpoAtualizacaoUsuario(Long id, String login, String nivel) {
        return """
                {"id": %d, "nome": "Admin Teste", "login": "%s", "nivelAcesso": "%s"}
                """.formatted(id, login, nivel);
    }

    /** Deixa apenas o admin informado ativo, para exercitar a regra do último ADMIN. */
    private void inativarOutrosAdminsAtivos(Long idMantido) {
        usuarioRepository.findByAtivoTrue().stream()
                .filter(usuario -> "ADMIN".equalsIgnoreCase(usuario.getNivelAcesso()))
                .filter(usuario -> !usuario.getId().equals(idMantido))
                .forEach(usuario -> {
                    usuario.inativar();
                    usuarioRepository.save(usuario);
                });
    }

    /**
     * Gera um CPF válido aleatório. O banco de desenvolvimento pode conter os
     * dados de demonstração, então CPFs fixos colidiriam entre execuções.
     */
    private static String gerarCpfValido() {
        Random random = new Random();
        int[] digitos = new int[11];
        for (int i = 0; i < 9; i++) {
            digitos[i] = random.nextInt(10);
        }
        for (int posicao = 9; posicao < 11; posicao++) {
            int soma = 0;
            for (int i = 0; i < posicao; i++) {
                soma += digitos[i] * (posicao + 1 - i);
            }
            int resto = (soma * 10) % 11;
            digitos[posicao] = resto == 10 ? 0 : resto;
        }
        StringBuilder cpf = new StringBuilder();
        for (int digito : digitos) {
            cpf.append(digito);
        }
        return cpf.toString();
    }

    private static String gerarCpfValidoDiferenteDe(String outro) {
        String cpf;
        do {
            cpf = gerarCpfValido();
        } while (cpf.equals(outro));
        return cpf;
    }

    private BoletosPrefeitura criarBoletoVencido() {
        LancamentoImposto lancamento = criarLancamento(1);
        BoletosPrefeitura boleto = boletoRepository
                .findByLancamentoImpostoIdAndAtivoTrue(lancamento.getId()).get(0);
        boleto.setDataVencimento(LocalDate.now().minusDays(10));
        boleto.setStatus("VENCIDO");
        return boletoRepository.save(boleto);
    }

    private LancamentoImposto criarLancamento(int quantidadeParcelas) {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Contribuinte contribuinte = criarContribuinte(CPF_VALIDO);
        Imovel imovel = criarImovel(contribuinte, sufixo);
        ImpostoIPTU imposto = criarImposto(sufixo);
        return salvarLancamento(novoLancamento(imovel, imposto), quantidadeParcelas);
    }

    private Contribuinte criarContribuinte(String cpf) {
        Contribuinte contribuinte = new Contribuinte();
        contribuinte.setNome("Contribuinte Teste");
        contribuinte.setCpfCnpj(cpf);
        contribuinte.setTelefone("71999990000");
        contribuinte.setEmail("teste@example.com");
        contribuinte.setAtivo(true);
        contribuinte.setEndereco(criarEndereco());
        return contribuinteService.salvar(contribuinte);
    }

    private Imovel criarImovel(Contribuinte contribuinte, String sufixo) {
        Imovel imovel = new Imovel();
        imovel.setInscricaoImobiliaria("IT-" + sufixo);
        imovel.setAreaTerreno(new BigDecimal("100.00"));
        imovel.setAreaConstruida(new BigDecimal("50.00"));
        imovel.setValorVenal(new BigDecimal("10000.00"));
        imovel.setAtivo(true);
        imovel.setContribuinte(contribuinte);
        imovel.setEndereco(criarEndereco());
        return imovelService.salvar(imovel);
    }

    private ImpostoIPTU criarImposto(String sufixo) {
        return (ImpostoIPTU) impostoService.salvar(
                novoIptu(sufixo, LocalDate.now().getYear()));
    }

    private ImpostoIPTU novoIptu(String sufixo, int ano) {
        ImpostoIPTU imposto = new ImpostoIPTU();
        imposto.setDescricao("IPTU Teste " + sufixo);
        imposto.setAnoExercicio(ano);
        imposto.setAliquotaTerreno(new BigDecimal("1.0000"));
        imposto.setAliquotaConstrucao(new BigDecimal("1.0000"));
        imposto.setAtivo(true);
        return imposto;
    }

    /**
     * Isola o teste dos IPTUs já persistidos no banco de desenvolvimento
     * (a transação do teste é revertida ao final).
     */
    private void inativarIptusExistentes() {
        impostoRepository.findByAtivoTrue().stream()
                .filter(ImpostoIPTU.class::isInstance)
                .forEach(imposto -> {
                    imposto.inativar();
                    impostoRepository.save(imposto);
                });
    }

    private LancamentoImposto novoLancamento(Imovel imovel, ImpostoIPTU imposto) {
        LancamentoImposto lancamento = new LancamentoImposto();
        lancamento.setImovel(imovel);
        lancamento.setImposto(imposto);
        lancamento.setAtivo(true);
        return lancamento;
    }

    private LancamentoImposto salvarLancamento(LancamentoImposto lancamento,
            int quantidadeParcelas) {
        return lancamentoService.salvar(lancamento, quantidadeParcelas);
    }

    private String corpoAtualizacaoImovel(Imovel imovel, Long contribuinteId,
            boolean transferirComDebitos) {
        return """
                {
                  "id": %d,
                  "inscricaoImobiliaria": "%s",
                  "areaTerreno": %s,
                  "areaConstruida": %s,
                  "valorVenal": %s,
                  "contribuinteId": %d,
                  "transferirComDebitos": %s,
                  "endereco": {
                    "logradouro": "Rua de Teste",
                    "numero": "1",
                    "bairro": "Centro",
                    "cidade": "Salvador",
                    "estado": "BA",
                    "cep": "40000000"
                  }
                }
                """.formatted(imovel.getId(), imovel.getInscricaoImobiliaria(),
                imovel.getAreaTerreno().toPlainString(),
                imovel.getAreaConstruida().toPlainString(),
                imovel.getValorVenal().toPlainString(),
                contribuinteId, transferirComDebitos);
    }

    private List<BoletosPrefeitura> parcelasOrdenadas(LancamentoImposto lancamento) {
        return boletoRepository.findByLancamentoImpostoIdAndAtivoTrue(lancamento.getId())
                .stream()
                .sorted(Comparator.comparing(BoletosPrefeitura::getNumeroParcela))
                .toList();
    }

    private String corpoPagamento(BoletosPrefeitura boleto) {
        return """
                {"boletoId": %d, "valorPago": %s}
                """.formatted(boleto.getId(), boleto.getValorBoleto().toPlainString());
    }

    private Long registrarPagamento(BoletosPrefeitura boleto) throws Exception {
        String resposta = mockMvc.perform(post("/pagamentos/save")
                        .header("Authorization", "Bearer " + tokenAtendente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoPagamento(boleto)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private Long idDe(final Map<String, Object> pagamento) {
        return ((Number) pagamento.get("id")).longValue();
    }

    private Endereco criarEndereco() {
        Endereco endereco = new Endereco();
        endereco.setLogradouro("Rua de Teste");
        endereco.setNumero("1");
        endereco.setBairro("Centro");
        endereco.setCidade("Salvador");
        endereco.setEstado("BA");
        endereco.setCep("40000000");
        return endereco;
    }
}
