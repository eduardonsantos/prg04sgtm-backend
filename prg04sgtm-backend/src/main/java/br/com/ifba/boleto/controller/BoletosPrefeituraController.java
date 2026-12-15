package br.com.ifba.boleto.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.boleto.dto.BoletoStatusRequestDto;
import br.com.ifba.boleto.dto.BoletosPrefeituraPostRequestDto;
import br.com.ifba.boleto.dto.BoletosPrefeituraPutRequestDto;
import br.com.ifba.boleto.dto.BoletosPrefeituraGetResponseDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.service.BoletosPrefeituraIService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Controller REST para o gerenciamento de Boletos da Prefeitura.
 * Mapeado para o caminho plural em português sem acentos: /boletos
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de boletos da prefeitura.
 */
@RestController
@RequestMapping(path = "/boletos")
@RequiredArgsConstructor
public class BoletosPrefeituraController {

    private final BoletosPrefeituraIService boletoService;

    private final ObjectMapperUtil objectMapperUtil;

    /**
     * Responsabilidade: Emitir ou cadastrar manualmente um boleto da prefeitura.
     * Status HTTP: Retorna 201 Created com o DTO do boleto criado.
     *
     * @apiNote Emite/cadastra um novo boleto da prefeitura.
     * @param dto dados do boleto
     * @return ResponseEntity com status 201 Created e o DTO do boleto criado
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BoletosPrefeituraGetResponseDto> salvar(@Valid @RequestBody BoletosPrefeituraPostRequestDto dto) {
        BoletosPrefeitura entity = objectMapperUtil.map(dto, BoletosPrefeitura.class);
        BoletosPrefeitura salvo = boletoService.salvar(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, BoletosPrefeituraGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar todos os boletos da prefeitura de forma paginada.
     * Status HTTP: Retorna 200 OK com a página de DTOs.
     *
     * @apiNote Lista todos os boletos cadastrados no sistema com paginação.
     * @param pageable parâmetros de paginação e ordenação
     * @return ResponseEntity com status 200 OK e a página de DTOs dos boletos
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<BoletosPrefeituraGetResponseDto>> findAll(Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.boletoService.findAll(pageable).map(entity -> objectMapperUtil.map(entity, BoletosPrefeituraGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um boleto específico pelo ID.
     * Status HTTP: Retorna 200 OK se encontrado e ativo; retorna 404 Not Found se não encontrado ou inativo.
     *
     * @apiNote Busca um boleto pelo seu ID único.
     * @param id identificador do boleto
     * @return ResponseEntity com status 200 OK ou 404 Not Found se não encontrado ou inativo
     * @author eduardo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BoletosPrefeituraGetResponseDto> buscarPorId(@PathVariable("id") Long id) {
        BoletosPrefeitura entity = boletoService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, BoletosPrefeituraGetResponseDto.class));
    }

    @GetMapping(path = "/pendentes", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<BoletosPrefeituraGetResponseDto>> pendentes() {
        List<BoletosPrefeituraGetResponseDto> boletos = objectMapperUtil.mapAll(
                boletoService.listarPendentes(), BoletosPrefeituraGetResponseDto.class);
        return ResponseEntity.status(HttpStatus.OK).body(boletos);
    }

    @GetMapping(path = "/lancamento/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<BoletosPrefeituraGetResponseDto>> porLancamento(@PathVariable("id") Long id) {
        List<BoletosPrefeituraGetResponseDto> boletos = objectMapperUtil.mapAll(
                boletoService.listarPorLancamento(id), BoletosPrefeituraGetResponseDto.class);
        return ResponseEntity.status(HttpStatus.OK).body(boletos);
    }

    /**
     * Responsabilidade: Atualizar integralmente os dados de vencimento e valor de um boleto.
     * Status HTTP: Retorna 204 No Content; retorna 404 Not Found se não encontrado.
     *
     * @apiNote Atualiza os dados de um boleto existente.
     * @param dto novos dados do boleto
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody BoletosPrefeituraPutRequestDto dto) {
        BoletosPrefeitura entity = objectMapperUtil.map(dto, BoletosPrefeitura.class);
        boletoService.atualizar(dto.getId(), entity);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Inativar logicamente um boleto da prefeitura (ativo = false).
     * Status HTTP: Retorna 204 No Content se inativado; retorna 404 Not Found se id inexistente.
     *
     * @apiNote Realiza a exclusão lógica do boleto (ativo = false).
     * @param id identificador do boleto
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        boletoService.inativar(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @GetMapping(path = "/{id}/valor-atualizado", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<br.com.ifba.boleto.dto.ValorAtualizadoBoletoDto> valorAtualizado(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK).body(boletoService.valorAtualizado(id));
    }

    /**
     * Responsabilidade: Atualizar o status do boleto (PENDENTE, PAGO, VENCIDO).
     * Status HTTP: Retorna 200 OK com o DTO atualizado; retorna 404 Not Found se inexistente.
     *
     * @apiNote Atualiza exclusivamente o status de um boleto (ex: PENDENTE, PAGO, VENCIDO).
     * @param id identificador do boleto
     * @param dto novo status desejado
     * @return ResponseEntity com status 200 OK e o DTO atualizado, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @PatchMapping(path = "/{id}/status", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BoletosPrefeituraGetResponseDto> atualizarStatus(@PathVariable Long id, @Valid @RequestBody BoletoStatusRequestDto dto) {
        BoletosPrefeitura atualizado = boletoService.atualizarStatus(id, dto.getStatus());
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(atualizado, BoletosPrefeituraGetResponseDto.class));
    }
}
