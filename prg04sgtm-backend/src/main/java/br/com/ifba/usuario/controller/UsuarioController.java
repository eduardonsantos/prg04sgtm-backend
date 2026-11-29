package br.com.ifba.usuario.controller;

import br.com.ifba.usuario.dto.LoginRequestDto;
import br.com.ifba.usuario.dto.UsuarioRequestDto;
import br.com.ifba.usuario.dto.UsuarioResponseDto;
import br.com.ifba.usuario.entity.Usuario;
import br.com.ifba.usuario.service.UsuarioIService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    /**
     * Responsabilidade: Cadastrar um novo usuário com nível de acesso (ADMIN, FISCAL ou ATENDENTE).
     *
     * @author eduardo
     * @apiNote Cadastra um novo usuário no sistema.
     * @param dto dados do usuário a ser cadastrado
     * @return ResponseEntity com status 201 Created e o DTO do usuário criado
     */
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResponseDto> save(@Valid @RequestBody UsuarioRequestDto dto) {
        Usuario entity = dto.paraEntidade();
        Usuario salvo = usuarioService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponseDto.deEntidade(salvo));
    }

    /**
     * Responsabilidade: Listar todos os usuários com cadastro ativo no sistema.
     *
     * @author eduardo
     * @apiNote Lista todos os usuários que estão com status ativo.
     * @return ResponseEntity com status 200 OK e a lista de DTOs dos usuários ativos
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<UsuarioResponseDto>> findAll() {
        List<Usuario> ativos = usuarioService.listarAtivos();
        List<UsuarioResponseDto> response = ativos.stream()
                .map(UsuarioResponseDto::deEntidade)
                .toList();
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    /**
     * Responsabilidade: Buscar um usuário específico por ID.
     *
     * @author eduardo
     * @apiNote Busca um usuário pelo seu identificador único (ID).
     * @param id identificador do usuário
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<UsuarioResponseDto> findById(@PathVariable("id") Long id) {
        Usuario entity = usuarioService.buscarPorId(id);
        if (entity == null || Boolean.FALSE.equals(entity.getAtivo())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return ResponseEntity.status(HttpStatus.OK).body(UsuarioResponseDto.deEntidade(entity));
    }

    /**
     * Responsabilidade: Atualizar os dados cadastrais de um usuário.
     *
     * @author eduardo
     * @apiNote Atualiza os dados cadastrais de um usuário existente (ID deve ser enviado no corpo).
     * @param dto novos dados do usuário (incluindo o id)
     * @return ResponseEntity com status 204 No Content
     */
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> update(@Valid @RequestBody UsuarioRequestDto dto) {
        if (dto.id() == null) {
            throw new IllegalArgumentException("O ID do usuário é obrigatório para atualização.");
        }
        try {
            Usuario entity = dto.paraEntidade();
            usuarioService.atualizar(dto.id(), entity);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().toLowerCase().contains("não encontrado")) {
                throw e;
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * Responsabilidade: Inativar a conta de um usuário (soft-delete).
     *
     * @author eduardo
     * @apiNote Inativa logicamente a conta de um usuário (ativo = false).
     * @param id identificador do usuário
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     */
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        try {
            usuarioService.inativar(id);
            return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().toLowerCase().contains("não encontrado")) {
                throw e;
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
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
    public ResponseEntity<UsuarioResponseDto> login(@Valid @RequestBody LoginRequestDto dto) {
        try {
            Usuario autenticado = usuarioService.autenticar(dto.login(), dto.senha());
            return ResponseEntity.status(HttpStatus.OK).body(UsuarioResponseDto.deEntidade(autenticado));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }
}
