package br.com.ifba.usuario.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.infrastructure.security.JwtService;
import br.com.ifba.usuario.dto.AlterarSenhaRequestDto;
import br.com.ifba.usuario.dto.LoginRequestDto;
import br.com.ifba.usuario.dto.LoginResponseDto;
import br.com.ifba.usuario.dto.UsuarioPostRequestDto;
import br.com.ifba.usuario.dto.UsuarioPutRequestDto;
import br.com.ifba.usuario.dto.UsuarioGetResponseDto;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.service.UsuarioIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Controller REST para o gerenciamento de Usuários.
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de usuários e autenticação.
 */
@RestController
@RequestMapping(path = "/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioIService usuarioService;

    private final ObjectMapperUtil objectMapperUtil;

    private final JwtService jwtService;

    /**
     * Responsabilidade: Cadastrar um novo usuário com nível de acesso (ADMIN, GERENTE, FISCAL ou ATENDENTE).
     *
     * @author eduardo
     * @apiNote Cadastra um novo usuário no sistema.
     * @param dto dados do usuário a ser cadastrado
     * @return ResponseEntity com status 201 Created e o DTO do usuário criado
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioGetResponseDto> save(@Valid @RequestBody UsuarioPostRequestDto dto) {
        Usuario entity = objectMapperUtil.map(dto, Usuario.class);
        Usuario salvo = usuarioService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, UsuarioGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os usuários cadastrados no sistema de forma paginada.
     *
     * @author eduardo
     * @apiNote Lista todos os usuários cadastrados no sistema com paginação.
     * @param pageable parâmetros de paginação e ordenação
     * @return ResponseEntity com status 200 OK e a página de DTOs dos usuários
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<UsuarioGetResponseDto>> findAll(Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.usuarioService.findAll(pageable).map(entity -> objectMapperUtil.map(entity, UsuarioGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um usuário específico por ID.
     *
     * @author eduardo
     * @apiNote Busca um usuário pelo seu identificador único (ID).
     * @param id identificador do usuário
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioGetResponseDto> findById(@PathVariable("id") Long id) {
        Usuario entity = usuarioService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, UsuarioGetResponseDto.class));
    }

    /**
     * Responsabilidade: Atualizar os dados cadastrais de um usuário.
     *
     * @author eduardo
     * @apiNote Atualiza os dados cadastrais de um usuário existente (ID deve ser enviado no corpo).
     * @param dto novos dados do usuário (incluindo o id)
     * @return ResponseEntity com status 204 No Content
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> update(@Valid @RequestBody UsuarioPutRequestDto dto) {
        Usuario entity = objectMapperUtil.map(dto, Usuario.class);
        usuarioService.atualizar(dto.getId(), entity);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Inativar a conta de um usuário (soft-delete).
     *
     * @author eduardo
     * @apiNote Inativa logicamente a conta de um usuário (ativo = false).
     * @param id identificador do usuário
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        usuarioService.inativar(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    /**
     * Responsabilidade: Permitir que o usuário autenticado altere a própria senha.
     *
     * @author eduardo
     * @apiNote Exige a senha atual e libera a rota para qualquer perfil autenticado.
     * @param dto senha atual e nova senha
     * @return ResponseEntity com status 204 No Content
     */
    @PatchMapping(path = "/minha-senha",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> alterarMinhaSenha(@Valid @RequestBody AlterarSenhaRequestDto dto) {
        usuarioService.alterarMinhaSenha(dto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    /**
     * Responsabilidade: Validar credenciais de login e retornar dados do usuário autenticado.
     *
     * @author eduardo
     * @apiNote Autentica um usuário via login e senha.
     * @param dto credenciais de login
     * @return ResponseEntity com status 200 OK e o DTO do usuário autenticado
     */
    @PostMapping(path = "/login",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
        Usuario autenticado = usuarioService.autenticar(dto.getLogin(), dto.getSenha());
        LoginResponseDto resposta = new LoginResponseDto(
                jwtService.gerarToken(autenticado),
                autenticado.getNome(),
                autenticado.getNivelAcesso());
        return ResponseEntity.status(HttpStatus.OK).body(resposta);
    }
}
