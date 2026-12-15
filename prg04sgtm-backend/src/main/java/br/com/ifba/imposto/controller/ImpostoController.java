package br.com.ifba.imposto.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.imposto.dto.ImpostoPostRequestDto;
import br.com.ifba.imposto.dto.ImpostoPutRequestDto;
import br.com.ifba.imposto.dto.ImpostoGetResponseDto;
import br.com.ifba.imposto.entity.Imposto;
import br.com.ifba.imposto.service.ImpostoIService;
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
 * Controller REST para o gerenciamento de Impostos.
 * Mapeado para o caminho plural em português sem acentos: /impostos
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de impostos.
 */
@RestController
@RequestMapping(path = "/impostos")
@RequiredArgsConstructor
public class ImpostoController {

    private final ImpostoIService impostoService;

    private final ObjectMapperUtil objectMapperUtil;

    /**
     * Responsabilidade: Cadastrar uma nova definição de imposto e suas alíquotas de cálculo.
     * Status HTTP: Retorna 201 Created com o DTO do imposto criado.
     *
     * @apiNote Cadastra uma nova configuração tributária de imposto (ex: IPTU com alíquotas).
     * @param dto dados do imposto a ser cadastrado
     * @return ResponseEntity com status 201 Created e o DTO do imposto criado
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImpostoGetResponseDto> salvar(@Valid @RequestBody ImpostoPostRequestDto dto) {
        Imposto entity = objectMapperUtil.map(dto, Imposto.class);
        Imposto salvo = impostoService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, ImpostoGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os impostos configurados para tributação de forma paginada.
     * Status HTTP: Retorna 200 OK com a página de DTOs.
     *
     * @apiNote Lista todos os impostos cadastrados no sistema com paginação.
     * @param pageable parâmetros de paginação e ordenação
     * @return ResponseEntity com status 200 OK e a página de DTOs dos impostos
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ImpostoGetResponseDto>> findAll(Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.impostoService.findAll(pageable).map(entity -> objectMapperUtil.map(entity, ImpostoGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um imposto específico pelo ID.
     * Status HTTP: Retorna 200 OK se encontrado e ativo; retorna 404 Not Found se inexistente ou inativo.
     *
     * @apiNote Busca um imposto pelo seu identificador único (ID).
     * @param id identificador do imposto
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     * @author eduardo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImpostoGetResponseDto> buscarPorId(@PathVariable("id") Long id) {
        Imposto entity = impostoService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, ImpostoGetResponseDto.class));
    }

    /**
     * Responsabilidade: Atualizar descrição, ano de exercício e alíquotas do imposto.
     * Status HTTP: Retorna 204 No Content; retorna 404 Not Found se inexistente.
     *
     * @apiNote Atualiza os dados de um imposto existente (descrição, ano de exercício e alíquotas).
     * @param dto novos dados do imposto
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody ImpostoPutRequestDto dto) {
        Imposto entity = objectMapperUtil.map(dto, Imposto.class);
        impostoService.atualizar(dto.getId(), entity);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Inativar logicamente um imposto (ativo = false).
     * Status HTTP: Retorna 204 No Content se inativado; retorna 404 Not Found se id inexistente.
     *
     * @apiNote Realiza a exclusão lógica do imposto (ativo = false).
     * @param id identificador do imposto
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        impostoService.inativar(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
