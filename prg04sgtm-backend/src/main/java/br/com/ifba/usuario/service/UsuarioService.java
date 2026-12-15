/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package br.com.ifba.usuario.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;

import br.com.ifba.infrastructure.util.StringUtil;
import br.com.ifba.usuario.dto.AlterarSenhaRequestDto;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.repository.UsuarioRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author eduardo
 */
@Service
@RequiredArgsConstructor
@Transactional
public class UsuarioService implements UsuarioIService {

    private final UsuarioRepository usuarioRepository;

    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    private final PasswordEncoder passwordEncoder;

    private static final String MENSAGEM_AUTOALTERACAO =
            "Você não pode alterar o próprio perfil nem desativar a própria conta.";

    private static final String MENSAGEM_ULTIMO_ADMIN =
            "Não é possível remover o último administrador ativo.";

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);
    @Override
    public Usuario salvar(Usuario usuario) {
        log.info("Iniciando o processo de salvar ");
        if (usuario == null || usuario.getId() != null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        validarUsuario(usuario);
        Optional<Usuario> usuarioComMesmoLogin = usuarioRepository.findByLogin(usuario.getLogin());
        if (usuarioComMesmoLogin.isPresent()) {
            throw new BusinessException("Este login já existe no sistema.");
        }
        usuario.setSenha(passwordEncoder.encode(usuario.getSenha()));
        return usuarioRepository.save(usuario);
    }

    @Override
    public Usuario atualizar(Long id, Usuario dadosNovos) {
        log.info("Iniciando processo de atualização de cadastro para o ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Usuario usuarioExistente = buscarPorId(id);
        // Usuário logado vem do JWT (SecurityContext), nunca do payload.
        Usuario usuarioLogado = usuarioAutenticadoProvider.get();

        //para proteger o ADMIN
        if (usuarioExistente.getLogin().equalsIgnoreCase("admin")) {
            // Impede a alteração do login "admin"
            if (!dadosNovos.getLogin().equalsIgnoreCase("admin")) {
                throw new BusinessException("Operação negada: O login do Administrador padrão não pode ser alterado.");
            }
            // Impede o rebaixamento de cargo
            if (!dadosNovos.getNivelAcesso().equalsIgnoreCase("ADMIN")) {
                throw new BusinessException("Operação negada: O Administrador padrão não pode ser rebaixado de cargo.");
            }
        }

        // O último ADMIN ativo não pode ser rebaixado. Verificado antes da regra de
        // autoalteração para priorizar a mensagem sobre a disponibilidade do sistema.
        if (ehAdmin(usuarioExistente) && !ehAdmin(dadosNovos)) {
            garantirNaoEhUltimoAdministradorAtivo();
        }

        // Ninguém altera o próprio perfil.
        if (usuarioLogado.getId().equals(usuarioExistente.getId())
                && !mesmoNivel(usuarioExistente.getNivelAcesso(), dadosNovos.getNivelAcesso())) {
            throw new BusinessException(MENSAGEM_AUTOALTERACAO);
        }

        Optional<Usuario> usuarioComMesmoLogin = usuarioRepository.findByLogin(dadosNovos.getLogin());
        if (usuarioComMesmoLogin.isPresent()) {
            boolean loginPertenceAOutroUsuario = !usuarioComMesmoLogin.get().getId().equals(id);
            if (loginPertenceAOutroUsuario) {
                throw new BusinessException("Este login já está sendo utilizado por outro usuário.");
            }
        }

        // 3. Transfere os dados da tela para a entidade gerenciada
        usuarioExistente.setNome(dadosNovos.getNome());
        usuarioExistente.setLogin(dadosNovos.getLogin());
        usuarioExistente.setNivelAcesso(dadosNovos.getNivelAcesso());

        // Atualiza a senha apenas se foi digitada uma nova
        if (dadosNovos.getSenha() != null && !dadosNovos.getSenha().trim().isEmpty()) {
            validarSenha(dadosNovos.getSenha());
            usuarioExistente.setSenha(passwordEncoder.encode(dadosNovos.getSenha()));
        }

        // 4. Valida a entidade já mesclada antes de salvar
        validarUsuario(usuarioExistente);

        return usuarioRepository.save(usuarioExistente);
    }

    @Override
    public Usuario buscarPorId(Long id) {
        log.info("Buscando usuário de ID: {}.", id);

        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return usuario;
    }

    @Override
    public void inativar(Long id) {
        log.info("Iniciando a INATIVAÇÃO do usuário ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de deletar com ID nulo ou inválido.");
            throw new BusinessException("O ID do usuário é inválido.");
        }

        Usuario usuario = buscarPorId(id);
        Usuario usuarioLogado = usuarioAutenticadoProvider.get();

        // Bloqueia apenas a conta raiz 'admin', permitindo que administradores excluam outros ADMINs
        if (usuario.getLogin().equalsIgnoreCase("admin")) {
            throw new BusinessException("Operação negada: Não é permitido inativar a conta do Administrador principal (admin).");
        }

        // O último ADMIN ativo não pode ser desativado.
        if (ehAdmin(usuario)) {
            garantirNaoEhUltimoAdministradorAtivo();
        }

        // Ninguém desativa a própria conta.
        if (usuarioLogado.getId().equals(usuario.getId())) {
            throw new BusinessException(MENSAGEM_AUTOALTERACAO);
        }

        usuario.inativar();
        usuarioRepository.save(usuario);

        log.info("Usuário ID {} inativado com sucesso.", id);
    }

    @Override
    public Page<Usuario> findAll(Pageable pageable) {
        log.info("Listando todos os usuários ativos.");

        return usuarioRepository.findByAtivoTrue(pageable);
    }

    @Override
    public void alterarMinhaSenha(AlterarSenhaRequestDto dto) {
        log.info("Iniciando alteração de senha do usuário autenticado.");
        if (dto == null) {
            throw new BusinessException("Os dados da senha não foram preenchidos.");
        }

        // O usuário vem do JWT (SecurityContext), nunca do payload.
        Usuario usuarioAutenticado = usuarioAutenticadoProvider.get();

        if (StringUtil.isNullOrEmpty(dto.getSenhaAtual())
                || !passwordEncoder.matches(dto.getSenhaAtual(), usuarioAutenticado.getSenha())) {
            log.warn("Tentativa de alteração de senha com senha atual incorreta para o usuário ID: {}.",
                    usuarioAutenticado.getId());
            throw new BusinessException("Senha atual incorreta.");
        }

        if (dto.getNovaSenha() != null && dto.getNovaSenha().equals(dto.getSenhaAtual())) {
            throw new BusinessException("A nova senha deve ser diferente da senha atual.");
        }

        validarSenha(dto.getNovaSenha());

        usuarioAutenticado.setSenha(passwordEncoder.encode(dto.getNovaSenha()));
        usuarioRepository.save(usuarioAutenticado);

        log.info("Senha do usuário ID {} alterada com sucesso.", usuarioAutenticado.getId());
    }

    private boolean ehAdmin(final Usuario usuario) {
        return usuario != null
                && usuario.getNivelAcesso() != null
                && "ADMIN".equalsIgnoreCase(usuario.getNivelAcesso().trim());
    }

    private boolean mesmoNivel(final String atual, final String novo) {
        return atual != null && novo != null && atual.trim().equalsIgnoreCase(novo.trim());
    }

    /**
     * Conta os ADMIN ativos no banco antes de aceitar um rebaixamento ou
     * desativação, impedindo que o sistema fique sem administrador.
     */
    private void garantirNaoEhUltimoAdministradorAtivo() {
        long adminsAtivos = usuarioRepository.countByNivelAcessoIgnoreCaseAndAtivoTrue("ADMIN");
        if (adminsAtivos <= 1) {
            throw new BusinessException(MENSAGEM_ULTIMO_ADMIN);
        }
    }

    // Método para ser usado pela tela de login
    @Override
    public Usuario autenticar(String login, String senha) {
        Usuario usuario = usuarioRepository.findByLogin(login)
                .orElseThrow(() -> new BadCredentialsException("Credenciais inválidas."));

        if (!Boolean.TRUE.equals(usuario.getAtivo())
                || senha == null
                || !passwordEncoder.matches(senha, usuario.getSenha())) {
            throw new BadCredentialsException("Credenciais inválidas.");
        }

        return usuario;
    }

    public void validarUsuario(Usuario usuario) {

        log.info("Executando a validação de segurança para usuário");

        if (usuario == null) {//se usuario nulo
            log.error("Falha: Tentativa de validar um objeto Usuário nulo.");
            throw new BusinessException("Os dados do usuário não foram preenchidos.");
        }

        //  Validação do nome

        if (StringUtil.isNullOrEmpty(usuario.getNome())) {//se o nome for null ou estiver vazio
            log.warn("Falha: Nome do funcionário está em branco.");
            throw new BusinessException("O nome do funcionário é obrigatório e não pode estar vazio.");
        }
        usuario.setNome(usuario.getNome().trim());

        if (usuario.getNome().length() < 3 || usuario.getNome().length() > 100) {//se o nome tiver mais de 100 caracteres ou for menor que 3
            log.warn("Falha: Tamanho do nome inválido");
            throw new BusinessException("O nome deve ter entre 3 e 100 caracteres.");
        }

        if (!usuario.getNome().matches("^[\\p{L} '-]+$")) {//Aceita letras (acentuadas também) e determinados caracteres especiais
            log.warn("Falha: Nome contém caracteres inválidos.");
            throw new BusinessException("O nome deve conter apenas letras e os seguintes caracteres: .'-]");
        }

        // Validação do login
        if (StringUtil.isNullOrEmpty(usuario.getLogin())) {
            log.warn("Falha: Login de acesso está em branco");
            throw new BusinessException("O login de acesso é obrigatório.");
        }
        usuario.setLogin(usuario.getLogin().trim().toLowerCase());

        if (!usuario.getLogin().matches("^[a-z0-9._-]{4,30}$")) {
            log.warn("Validação falhou: Login com formato inválido");
            throw new BusinessException(
                "O login deve ter entre 4 e 30 caracteres e conter apenas letras minúsculas, números, e as seguintes pontuações . - _"
            );
        }


        // Validação do nível de acesso

        if (StringUtil.isNullOrEmpty(usuario.getNivelAcesso())) {
            log.warn("Validação falhou: Nível de acesso não definido.");
            throw new BusinessException("O nível de acesso (cargo/perfil) é obrigatório.");
        }

        String nivel = usuario.getNivelAcesso().trim().toUpperCase();
        usuario.setNivelAcesso(nivel);

        if (!nivel.equals("ADMIN") && !nivel.equals("GERENTE")
                && !nivel.equals("FISCAL") && !nivel.equals("ATENDENTE")) {
            log.error("Alerta de Segurança: Tentativa de injetar perfil inválido: '{}'.", nivel);
            throw new BusinessException(
                    "Nível de acesso inválido! Escolha entre: ADMIN, GERENTE, FISCAL ou ATENDENTE.");
        }


        // Validação de senha

        if (StringUtil.isNullOrEmpty(usuario.getSenha())) {
            log.warn("Validação falhou: Senha ausente.");
            throw new BusinessException("A senha de acesso é obrigatória.");
        }

        validarSenha(usuario.getSenha());

        log.info("Validação concluída.");
    }

    private void validarSenha(String senha) {
        if (StringUtil.isNullOrEmpty(senha)) {
            throw new BusinessException("A senha de acesso é obrigatória.");
        }
        if (senha.length() < 6) {
            throw new BusinessException("A senha deve ter no mínimo 6 caracteres.");
        }
        if (!senha.matches("^(?=.*[A-Za-z])(?=.*\\d).{6,}$")) {
            throw new BusinessException("A senha deve conter pelo menos uma letra e um número.");
        }
    }
}
