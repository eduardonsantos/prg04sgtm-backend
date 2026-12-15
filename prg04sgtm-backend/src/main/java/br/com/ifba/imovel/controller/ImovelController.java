package br.com.ifba.imovel.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.imovel.dto.ImovelPostRequestDto;
import br.com.ifba.imovel.dto.ImovelPutRequestDto;
import br.com.ifba.imovel.dto.ImovelGetResponseDto;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.imovel.service.ImovelIService;
import jakarta.validation.Valid;
import java.util.List;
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
 * Controller REST para o gerenciamento de Imóveis.
 * Mapeado para o caminho plural em português sem acentos: /imoveis
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de imóveis.
 */
@RestController
@RequestMapping(path = "/imoveis")
@RequiredArgsConstructor
public class ImovelController {

    private final ImovelIService imovelService;

    private final ObjectMapperUtil objectMapperUtil;

    /**
     * Responsabilidade: Cadastrar um novo imóvel associado a um contribuinte proprietário.
     * Status HTTP: Retorna 201 Created com o DTO do imóvel criado.
     *
     * @apiNote Cadastra um novo imóvel vinculado a um contribuinte.
     * @param dto dados do imóvel a ser cadastrado
     * @return ResponseEntity com status 201 Created e o DTO do imóvel criado
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImovelGetResponseDto> salvar(@Valid @RequestBody ImovelPostRequestDto dto) {
        Imovel entity = objectMapperUtil.map(dto, Imovel.class);
        Imovel salvo = imovelService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, ImovelGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os imóveis cadastrados na prefeitura de forma paginada.
     * Status HTTP: Retorna 200 OK com a página de DTOs.
     *
     * @apiNote Lista todos os imóveis cadastrados no sistema com paginação.
     * @param pageable parâmetros de paginação e ordenação
     * @return ResponseEntity com status 200 OK e a página de DTOs dos imóveis
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<ImovelGetResponseDto>> findAll(Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.imovelService.findAll(pageable).map(entity -> objectMapperUtil.map(entity, ImovelGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um imóvel específico pelo ID.
     * Status HTTP: Retorna 200 OK se encontrado e ativo; retorna 404 Not Found se inexistente ou inativo.
     *
     * @apiNote Busca um imóvel pelo seu identificador único (ID).
     * @param id identificador do imóvel
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     * @author eduardo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImovelGetResponseDto> buscarPorId(@PathVariable("id") Long id) {
        Imovel entity = imovelService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, ImovelGetResponseDto.class));
    }

    @GetMapping(path = "/contribuinte/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ImovelGetResponseDto>> findByContribuinte(@PathVariable("id") Long id) {
        List<ImovelGetResponseDto> imoveis = objectMapperUtil.mapAll(
                imovelService.listarPorContribuinteAtivo(id), ImovelGetResponseDto.class);
        return ResponseEntity.status(HttpStatus.OK).body(imoveis);
    }

    /**
     * Responsabilidade: Atualizar os dados de metragem, valor venal e endereço de um imóvel.
     * Status HTTP: Retorna 204 No Content; retorna 404 Not Found se não encontrado.
     *
     * @apiNote Atualiza os dados de um imóvel existente.
     * @param dto novos dados do imóvel
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody ImovelPutRequestDto dto) {
        Imovel entity = objectMapperUtil.map(dto, Imovel.class);
        imovelService.atualizar(dto.getId(), entity,
                Boolean.TRUE.equals(dto.getTransferirComDebitos()));
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Realizar exclusão lógica do imóvel marcando-o como inativo (ativo = false).
     * Status HTTP: Retorna 204 No Content se inativado; retorna 404 Not Found se id inexistente.
     *
     * @apiNote Realiza a exclusão lógica do imóvel (ativo = false).
     * @param id identificador do imóvel
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        imovelService.inativar(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
