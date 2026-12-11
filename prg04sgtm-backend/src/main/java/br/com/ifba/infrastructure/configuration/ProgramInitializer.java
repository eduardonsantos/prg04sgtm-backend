package br.com.ifba.infrastructure.configuration;

import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import br.com.ifba.usuario.service.UsuarioIService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria o usuário administrador inicial quando ainda não existe nenhum usuário.
 * Também migra senhas antigas em texto plano para BCrypt.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class ProgramInitializer implements CommandLineRunner {

    private final UsuarioIService usuarioService;

    private final UsuarioRepository usuarioRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.login:admin}")
    private String adminLogin;

    @Value("${app.admin.senha:admin123}")
    private String adminSenha;

    @Override
    public void run(String... args) {
        log.info("Iniciando verificação do sistema...");

        if (usuarioRepository.count() > 0) {
            migrarSenhasLegadas();
            log.info("O banco de dados já possui usuários. Nenhuma ação necessária.");
            return;
        }

        log.info("Banco vazio detectado. Criando administrador...");
        Usuario administrador = new Usuario();
        administrador.setNome("Administrador");
        administrador.setLogin(adminLogin);
        administrador.setSenha(adminSenha);
        administrador.setNivelAcesso("ADMIN");

        usuarioService.salvar(administrador);
        log.info("Administrador criado com sucesso!");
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
