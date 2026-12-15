package br.com.ifba.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.ifba.infrastructure.configuration.ProgramInitializer;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import br.com.ifba.usuario.service.UsuarioIService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Regras do seed/garantia do administrador e da neutralização do admin legado.
 */
class ProgramInitializerTest {

    private static final String LOGIN_NOVO = "gestor";

    private static final String SENHA_NOVA = "SenhaForte1";

    private UsuarioRepository usuarioRepository;

    private UsuarioIService usuarioService;

    private PasswordEncoder passwordEncoder;

    private Environment environment;

    private ProgramInitializer initializer;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        usuarioService = mock(UsuarioIService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        environment = mock(Environment.class);

        initializer = new ProgramInitializer(
                usuarioService, usuarioRepository, passwordEncoder, environment);

        ReflectionTestUtils.setField(initializer, "adminLogin", LOGIN_NOVO);
        ReflectionTestUtils.setField(initializer, "adminSenha", SENHA_NOVA);
        ReflectionTestUtils.setField(initializer, "forcarSenha", false);

        when(environment.matchesProfiles("prod")).thenReturn(true);
        when(usuarioRepository.findAll()).thenReturn(List.of());
    }

    @Test
    void prodCriaAdministradorQuandoLoginNaoExiste() {
        when(usuarioRepository.findByLogin(LOGIN_NOVO)).thenReturn(Optional.empty());
        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.empty());

        initializer.run();

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioService).salvar(captor.capture());
        Usuario criado = captor.getValue();
        assertEquals(LOGIN_NOVO, criado.getLogin());
        assertEquals(SENHA_NOVA, criado.getSenha());
        assertEquals("ADMIN", criado.getNivelAcesso());
        assertTrue(criado.getAtivo());
    }

    @Test
    void prodNaoRedefineSenhaSemFlag() {
        Usuario existente = usuarioComSenha(LOGIN_NOVO, "$2a$10$hashAtual", true);
        when(usuarioRepository.findByLogin(LOGIN_NOVO)).thenReturn(Optional.of(existente));
        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.empty());

        initializer.run();

        verify(passwordEncoder, never()).encode(anyString());
        verify(usuarioRepository, never()).save(any());
        assertEquals("$2a$10$hashAtual", existente.getSenha());
    }

    @Test
    void prodRedefineSenhaComFlag() {
        Usuario existente = usuarioComSenha(LOGIN_NOVO, "$2a$10$hashAtual", true);
        when(usuarioRepository.findByLogin(LOGIN_NOVO)).thenReturn(Optional.of(existente));
        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(SENHA_NOVA)).thenReturn("$2a$10$hashNovo");
        ReflectionTestUtils.setField(initializer, "forcarSenha", true);

        initializer.run();

        verify(usuarioRepository).save(existente);
        assertEquals("$2a$10$hashNovo", existente.getSenha());
    }

    @Test
    void prodDesativaAdminLegadoComSenhaPadrao() {
        Usuario existente = usuarioComSenha(LOGIN_NOVO, "$2a$10$hashAtual", true);
        Usuario legado = usuarioComSenha("admin", "$2a$10$hashLegado", true);
        when(usuarioRepository.findByLogin(LOGIN_NOVO)).thenReturn(Optional.of(existente));
        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.of(legado));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        initializer.run();

        assertFalse(legado.getAtivo());
        verify(usuarioRepository).save(legado);
    }

    @Test
    void prodMantemAdminLegadoComSenhaDiferente() {
        Usuario existente = usuarioComSenha(LOGIN_NOVO, "$2a$10$hashAtual", true);
        Usuario legado = usuarioComSenha("admin", "$2a$10$hashLegado", true);
        when(usuarioRepository.findByLogin(LOGIN_NOVO)).thenReturn(Optional.of(existente));
        when(usuarioRepository.findByLogin("admin")).thenReturn(Optional.of(legado));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        initializer.run();

        assertTrue(legado.getAtivo());
        verify(usuarioRepository, never()).save(legado);
    }

    @Test
    void prodFalhaComLoginInvalido() {
        ReflectionTestUtils.setField(initializer, "adminLogin", "Admin!");

        IllegalStateException erro = assertThrows(IllegalStateException.class, initializer::run);

        assertTrue(erro.getMessage().contains("ADMIN_LOGIN inválida"));
        verify(usuarioRepository, never()).findByLogin(anyString());
    }

    @Test
    void prodFalhaComSenhaSemNumero() {
        ReflectionTestUtils.setField(initializer, "adminSenha", "apenasLetras");

        IllegalStateException erro = assertThrows(IllegalStateException.class, initializer::run);

        assertTrue(erro.getMessage().contains("ADMIN_SENHA inválida"));
        verify(usuarioRepository, never()).findByLogin(anyString());
    }

    @Test
    void foraDeProdMantemSeedApenasComBancoVazio() {
        when(environment.matchesProfiles("prod")).thenReturn(false);
        when(usuarioRepository.count()).thenReturn(3L);

        initializer.run();

        verify(usuarioService, never()).salvar(any());
    }

    private Usuario usuarioComSenha(String login, String senha, boolean ativo) {
        Usuario usuario = new Usuario();
        usuario.setId(1L);
        usuario.setNome("Administrador");
        usuario.setLogin(login);
        usuario.setSenha(senha);
        usuario.setNivelAcesso("ADMIN");
        usuario.setAtivo(ativo);
        return usuario;
    }
}
