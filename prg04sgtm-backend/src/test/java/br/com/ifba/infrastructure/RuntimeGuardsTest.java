package br.com.ifba.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.infrastructure.security.JwtAuthenticationFilter;
import br.com.ifba.infrastructure.security.JwtService;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Blindagem de runtime: defaults de entidades, vencimento nulo e normalização do JWT.
 */
class RuntimeGuardsTest {

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void novasEntidadesIniciamComVersionZeroEAtivo() {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        assertEquals(0L, boleto.getVersion());
        assertTrue(boleto.getAtivo());

        Pagamento pagamento = new Pagamento();
        assertEquals(0L, pagamento.getVersion());
        assertTrue(pagamento.getAtivo());
    }

    @Test
    void prePersistNormalizaCamposLegadosNulos() {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        boleto.setAtivo(null);
        boleto.setVersion(null);
        ReflectionTestUtils.invokeMethod(boleto, "aplicarDefaults");
        assertTrue(boleto.getAtivo());
        assertEquals(0L, boleto.getVersion());

        Pagamento pagamento = new Pagamento();
        pagamento.setAtivo(null);
        pagamento.setVersion(null);
        ReflectionTestUtils.invokeMethod(pagamento, "aplicarDefaults");
        assertTrue(pagamento.getAtivo());
        assertEquals(0L, pagamento.getVersion());
    }

    @Test
    void verificarVencimentoRetornaFalseQuandoDataNula() {
        BoletosPrefeitura boleto = new BoletosPrefeitura();
        assertFalse(boleto.verificarVencimento());

        boleto.setDataVencimento(LocalDate.now().minusWeeks(1));
        assertTrue(boleto.verificarVencimento());

        boleto.setDataVencimento(LocalDate.now().plusDays(1));
        assertFalse(boleto.verificarVencimento());
    }

    @Test
    void jwtNormalizaNivelAcessoComTrimEMaiusculas() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setLogin("usuario");
        usuario.setAtivo(true);
        usuario.setNivelAcesso("  admin ");

        JwtService jwtService = mock(JwtService.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        when(jwtService.extrairLogin("token")).thenReturn("usuario");
        when(usuarioRepository.findByLogin("usuario")).thenReturn(Optional.of(usuario));

        new JwtAuthenticationFilter(jwtService, usuarioRepository)
                .doFilter(requisicaoComToken(), new MockHttpServletResponse(), new MockFilterChain());

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals("ROLE_ADMIN",
                authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void jwtNaoAutenticaNivelAcessoNuloOuEmBranco() throws Exception {
        Usuario usuario = new Usuario();
        usuario.setLogin("usuario");
        usuario.setAtivo(true);
        usuario.setNivelAcesso("   ");

        JwtService jwtService = mock(JwtService.class);
        UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
        when(jwtService.extrairLogin("token")).thenReturn("usuario");
        when(usuarioRepository.findByLogin("usuario")).thenReturn(Optional.of(usuario));

        new JwtAuthenticationFilter(jwtService, usuarioRepository)
                .doFilter(requisicaoComToken(), new MockHttpServletResponse(), new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest requisicaoComToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        return request;
    }
}
