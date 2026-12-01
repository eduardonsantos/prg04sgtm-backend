package br.com.ifba.imovel.controller;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.imovel.dto.ImovelRequestDto;
import br.com.ifba.imovel.dto.ImovelResponseDto;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.imovel.service.ImovelIService;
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
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ImovelResponseDto> salvar(@Valid @RequestBody ImovelRequestDto dto) {
        Imovel entity = objectMapperUtil.map(dto, Imovel.class);
        Imovel salvo = imovelService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, ImovelResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os imóveis ativos cadastrados na prefeitura.
     * Status HTTP: Retorna 200 OK com a lista de DTOs.
     *
     * @apiNote Lista todos os imóveis que estão com status ativo no sistema.
     * @return ResponseEntity com status 200 OK e a lista de DTOs dos imóveis ativos
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ImovelResponseDto>> listarAtivos() {
        List<Imovel> ativos = imovelService.listarAtivos();
        List<ImovelResponseDto> response = objectMapperUtil.mapAll(ativos, ImovelResponseDto.class);
        return ResponseEntity.ok(response);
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
    public ResponseEntity<ImovelResponseDto> buscarPorId(@PathVariable("id") Long id) {
        Imovel entity = imovelService.buscarPorId(id);
        if (entity == null || Boolean.FALSE.equals(entity.getAtivo())) {
            throw new BusinessException("Recurso nao encontrado.");
        }
        return ResponseEntity.ok(objectMapperUtil.map(entity, ImovelResponseDto.class));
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
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody ImovelRequestDto dto) {
        if (dto.id() == null) {
            throw new BusinessException("O ID do imóvel é obrigatório para atualização.");
        }
        Imovel entity = objectMapperUtil.map(dto, Imovel.class);
        imovelService.atualizar(dto.id(), entity);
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
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        imovelService.inativar(id);
        return ResponseEntity.noContent().build();
    }
}
