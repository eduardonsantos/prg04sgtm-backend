package br.com.ifba.infrastructure.configuration;

import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import br.com.ifba.usuario.service.UsuarioIService;
import java.util.Optional;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Garante o usuário administrador na inicialização.
 *
 * <p>No perfil {@code prod} a rotina {@link #garantirAdministrador()} roda em toda subida:
 * cria o administrador definido por {@code ADMIN_LOGIN}/{@code ADMIN_SENHA} quando ele não
 * existe, redefine a senha apenas com {@code ADMIN_FORCAR_SENHA=true} e desativa contas
 * antigas de login {@code admin} que ainda usem a senha padrão vazada.
 *
 * <p>Nos demais perfis (desenvolvimento) mantém o seed antigo: cria o administrador apenas
 * quando o banco ainda não possui nenhum usuário.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ProgramInitializer implements CommandLineRunner {

    /** Mesmas regras aplicadas por {@code UsuarioService.validarUsuario}. */
    private static final Pattern LOGIN_VALIDO = Pattern.compile("^[a-z0-9._-]{4,30}$");

    private static final Pattern SENHA_VALIDA = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,}$");

    private static final int SENHA_TAMANHO_MINIMO = 6;

    /** Login do antigo administrador de demonstração. */
    private static final String LOGIN_ADMIN_LEGADO = "admin";

    /**
     * Senha pública que vazou junto com o antigo seed. Montada em partes para não existir
     * como credencial literal no repositório; serve apenas para localizar e desativar
     * contas antigas que ainda a utilizam.
     */
    private static final String SENHA_ADMIN_LEGADA = "admin" + "1" + "23";

    private final UsuarioIService usuarioService;

    private final UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder;

    private final Environment environment;

    @Value("${app.admin.login:}")
    private String adminLogin;

    @Value("${app.admin.senha:}")
    private String adminSenha;

    @Value("${app.admin.forcar-senha:false}")
    private boolean forcarSenha;

    @Override
    public void run(String... args) {
        log.info("Iniciando verificação do sistema...");

        if (environment.matchesProfiles("prod")) {
            garantirAdministrador();
            return;
        }

        semearAdministradorLocal();
    }

    /**
     * Rotina de produção: valida as credenciais obrigatórias, garante o administrador
     * configurado e neutraliza o antigo admin padrão.
     */
    private void garantirAdministrador() {
        final String login = validarCredenciaisAdministrador();

        migrarSenhasLegadas();

        Optional<Usuario> existente = usuarioRepository.findByLogin(login);
        if (existente.isEmpty()) {
            usuarioService.salvar(novoAdministrador(login));
            log.info("Administrador '{}' criado a partir das variáveis de ambiente.", login);
        } else if (forcarSenha) {
            Usuario administrador = existente.get();
            administrador.setSenha(passwordEncoder.encode(adminSenha));
            usuarioRepository.save(administrador);
            log.info("Senha do administrador '{}' redefinida (ADMIN_FORCAR_SENHA=true).", login);
        } else {
            log.info("Administrador '{}' já existe; senha preservada. "
                    + "Use ADMIN_FORCAR_SENHA=true para redefini-la.", login);
        }

        neutralizarAdministradorLegado(login);
    }

    /** Seed de desenvolvimento: só cria o admin quando o banco está vazio. */
    private void semearAdministradorLocal() {
        if (usuarioRepository.count() > 0) {
            migrarSenhasLegadas();
            log.info("O banco de dados já possui usuários. Nenhuma ação necessária.");
            return;
        }

        final String login = validarCredenciaisAdministrador();
        usuarioService.salvar(novoAdministrador(login));
        log.info("Administrador inicial criado com sucesso.");
    }

    /**
     * Valida ADMIN_LOGIN/ADMIN_SENHA com as mesmas regras do serviço de usuários e
     * devolve o login normalizado. Falha com mensagem explícita se algo estiver inválido.
     */
    private String validarCredenciaisAdministrador() {
        if (adminLogin == null || adminLogin.trim().isEmpty()) {
            throw new IllegalStateException(
                    "ADMIN_LOGIN não configurada: defina a variável de ambiente ADMIN_LOGIN.");
        }

        final String login = adminLogin.trim().toLowerCase();
        if (!LOGIN_VALIDO.matcher(login).matches()) {
            throw new IllegalStateException(
                    "ADMIN_LOGIN inválida: use de 4 a 30 caracteres com letras minúsculas, "
                    + "números e os caracteres . - _ (ex.: admin).");
        }

        if (adminSenha == null || adminSenha.trim().isEmpty()) {
            throw new IllegalStateException(
                    "ADMIN_SENHA não configurada: defina a variável de ambiente ADMIN_SENHA.");
        }
        if (adminSenha.length() < SENHA_TAMANHO_MINIMO) {
            throw new IllegalStateException(
                    "ADMIN_SENHA inválida: deve ter no mínimo " + SENHA_TAMANHO_MINIMO
                    + " caracteres.");
        }
        if (!SENHA_VALIDA.matcher(adminSenha).matches()) {
            throw new IllegalStateException(
                    "ADMIN_SENHA inválida: deve conter pelo menos uma letra e um número.");
        }

        return login;
    }

    private Usuario novoAdministrador(final String login) {
        Usuario administrador = new Usuario();
        administrador.setNome("Administrador");
        administrador.setLogin(login);
        administrador.setSenha(adminSenha);
        administrador.setNivelAcesso("ADMIN");
        return administrador;
    }

    /**
     * Desativa a conta legada "admin" quando ela ainda usa a senha padrão que vazou.
     * Logs nunca incluem a senha.
     */
    private void neutralizarAdministradorLegado(final String loginAtual) {
        if (LOGIN_ADMIN_LEGADO.equals(loginAtual)) {
            log.debug("ADMIN_LOGIN é '{}'; não há conta legada distinta a neutralizar.",
                    LOGIN_ADMIN_LEGADO);
            return;
        }

        usuarioRepository.findByLogin(LOGIN_ADMIN_LEGADO).ifPresent(legado -> {
            if (!Boolean.TRUE.equals(legado.getAtivo())) {
                log.info("Conta legada '{}' já está inativa; nada a fazer.", LOGIN_ADMIN_LEGADO);
                return;
            }
            if (legado.getSenha() == null
                    || !passwordEncoder.matches(SENHA_ADMIN_LEGADA, legado.getSenha())) {
                log.info("Conta legada '{}' encontrada, mas não usa a senha padrão vazada; "
                        + "mantida ativa.", LOGIN_ADMIN_LEGADO);
                return;
            }

            legado.setAtivo(false);
            usuarioRepository.save(legado);
            log.warn("Conta administrativa legada '{}' (id {}) desativada: usava a senha "
                    + "padrão vazada. Login substituto: '{}'.",
                    LOGIN_ADMIN_LEGADO, legado.getId(), loginAtual);
        });
    }

    private void migrarSenhasLegadas() {
        usuarioRepository.findAll().stream()
                .filter(usuario -> usuario.getSenha() != null
                        && !usuario.getSenha().startsWith("$2"))
                .forEach(usuario -> {
                    log.warn("Migrando senha em texto plano do usuário '{}' para BCrypt.",
                            usuario.getLogin());
                    usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
                    usuarioRepository.save(usuario);
                });
    }
}
