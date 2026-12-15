package br.com.ifba.contribuinte.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.contribuinte.dto.ContribuintePostRequestDto;
import br.com.ifba.contribuinte.dto.ContribuintePutRequestDto;
import br.com.ifba.contribuinte.dto.ContribuinteGetResponseDto;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.contribuinte.service.ContribuinteIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Controller REST para o gerenciamento de Contribuintes.
 * Mapeado para o caminho plural em português sem acentos: /contribuintes
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de contribuintes.
 */
@RestController
@RequestMapping(path = "/contribuintes")
@RequiredArgsConstructor
public class ContribuinteController {

    private final ContribuinteIService contribuinteService;

    private final ObjectMapperUtil objectMapperUtil;

    /**
     * Responsabilidade: Cadastrar um novo contribuinte no sistema com endereço cascateado.
     * Status HTTP: Retorna 201 Created com o DTO do contribuinte gerado.
     *
     * @apiNote Cadastra um novo contribuinte.
     * @param dto dados do contribuinte a ser cadastrado
     * @return ResponseEntity com status 201 Created e o DTO do contribuinte criado
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ContribuinteGetResponseDto> salvar(@Valid @RequestBody ContribuintePostRequestDto dto) {
        Contribuinte entity = objectMapperUtil.map(dto, Contribuinte.class);
        Contribuinte salvo = contribuinteService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, ContribuinteGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os contribuintes cadastrados no sistema de forma paginada.
     * Status HTTP: Retorna 200 OK com a página de DTOs.
     *
     * @apiNote Lista todos os contribuintes cadastrados no sistema com paginação.
     * @param pageable parâmetros de paginação e ordenação
     * @return ResponseEntity com status 200 OK e a página de DTOs dos contribuintes
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ContribuinteGetResponseDto>> findAll(Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.contribuinteService.findAll(pageable).map(entity -> objectMapperUtil.map(entity, ContribuinteGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um contribuinte específico pelo ID.
     * Status HTTP: Retorna 200 OK se encontrado e ativo; retorna 404 Not Found se inexistente ou inativo.
     *
     * @apiNote Busca um contribuinte pelo seu identificador único (ID).
     * @param id identificador do contribuinte
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     * @author eduardo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ContribuinteGetResponseDto> buscarPorId(@PathVariable("id") Long id) {
        Contribuinte entity = contribuinteService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, ContribuinteGetResponseDto.class));
    }

    /**
     * Responsabilidade: Atualizar integralmente os dados de um contribuinte e seu respectivo endereço.
     * Status HTTP: Retorna 204 No Content se sucesso; retorna 404 Not Found se não existir.
     *
     * @apiNote Atualiza os dados de um contribuinte existente.
     * @param dto novos dados do contribuinte
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody ContribuintePutRequestDto dto) {
        Contribuinte entity = objectMapperUtil.map(dto, Contribuinte.class);
        contribuinteService.atualizar(dto.getId(), entity);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Realizar exclusão lógica (soft-delete) marcando o contribuinte como inativo (ativo = false).
     * Status HTTP: Retorna 204 No Content se executado com sucesso; retorna 404 Not Found se id inexistente.
     *
     * @apiNote Realiza a exclusão lógica do contribuinte (ativo = false).
     * @param id identificador do contribuinte
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        contribuinteService.inativar(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
