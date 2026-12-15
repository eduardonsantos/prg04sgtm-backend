package br.com.ifba.pagamento.controller;

import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.pagamento.dto.PagamentoPostRequestDto;
import br.com.ifba.pagamento.dto.PagamentoPutRequestDto;
import br.com.ifba.pagamento.dto.PagamentoGetResponseDto;
import br.com.ifba.pagamento.entity.Pagamento;
import br.com.ifba.pagamento.service.PagamentoIService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Controller REST para o gerenciamento de Pagamentos.
 * Mapeado para o caminho plural em português sem acentos: /pagamentos
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de pagamentos.
 */
@RestController
@RequestMapping(path = "/pagamentos")
@RequiredArgsConstructor
public class PagamentoController {

    private final PagamentoIService pagamentoService;

    private final ObjectMapperUtil objectMapperUtil;

    /**
     * Responsabilidade: Registrar baixa manual de pagamento em um boleto da prefeitura.
     * Status HTTP: Retorna 201 Created com o DTO do pagamento gerado.
     *
     * @apiNote Registra a baixa manual de pagamento de um boleto por um usuário operador.
     * @param dto dados contendo o ID do boleto e o ID do usuário operador
     * @return ResponseEntity com status 201 Created e o DTO do pagamento registrado
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PagamentoGetResponseDto> salvar(@Valid @RequestBody PagamentoPostRequestDto dto) {
        Pagamento solicitacao = objectMapperUtil.map(dto, Pagamento.class);
        Pagamento salvo = pagamentoService.salvar(solicitacao);
        return ResponseEntity.status(HttpStatus.CREATED).body(objectMapperUtil.map(salvo, PagamentoGetResponseDto.class));
    }

    /**
     * Responsabilidade: Listar os pagamentos registrados no sistema de forma paginada.
     * Status HTTP: Retorna 200 OK com a página de DTOs.
     *
     * @apiNote Com {@code incluirEstornados=true} também retorna os pagamentos
     *          inativos com status ESTORNADO e os campos de auditoria preenchidos.
     * @param pageable parâmetros de paginação e ordenação
     * @param incluirEstornados inclui os pagamentos estornados quando {@code true}
     * @return ResponseEntity com status 200 OK e a página de DTOs dos pagamentos
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Page<PagamentoGetResponseDto>> findAll(Pageable pageable,
            @RequestParam(name = "incluirEstornados", defaultValue = "false") boolean incluirEstornados) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(this.pagamentoService.findAll(pageable, incluirEstornados)
                        .map(entity -> objectMapperUtil.map(entity, PagamentoGetResponseDto.class)));
    }

    /**
     * Responsabilidade: Buscar um pagamento específico por ID.
     * Status HTTP: Retorna 200 OK se encontrado; retorna 404 Not Found se não existir.
     *
     * @apiNote Busca um pagamento pelo seu ID, incluindo os já estornados, para que
     *          o histórico de estorno permaneça legível por ADMIN, FISCAL e ATENDENTE.
     * @param id identificador do pagamento
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL','ATENDENTE')")
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PagamentoGetResponseDto> buscarPorId(@PathVariable("id") Long id) {
        Pagamento entity = pagamentoService.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(objectMapperUtil.map(entity, PagamentoGetResponseDto.class));
    }

    @GetMapping(path = "/usuario/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<PagamentoGetResponseDto>> porUsuario(@PathVariable("id") Long id) {
        List<PagamentoGetResponseDto> pagamentos = objectMapperUtil.mapAll(
                pagamentoService.listarPorUsuario(id), PagamentoGetResponseDto.class);
        return ResponseEntity.status(HttpStatus.OK).body(pagamentos);
    }

    /**
     * Responsabilidade: Atualizar dados de um registro de pagamento.
     * Status HTTP: Retorna 204 No Content; retorna 404 Not Found se não existir.
     *
     * @apiNote Atualiza dados de um pagamento existente.
     * @param dto dados do pagamento
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody PagamentoPutRequestDto dto) {
        Pagamento entity = objectMapperUtil.map(dto, Pagamento.class);
        pagamentoService.atualizar(dto.getId(), entity);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Responsabilidade: Realizar o estorno do pagamento (inativa o pagamento e reabre o boleto como PENDENTE).
     * Status HTTP: Retorna 204 No Content após o estorno; 400 Bad Request se o pagamento
     * já estiver estornado; 404 Not Found se o id não existir.
     *
     * @apiNote Realiza o estorno do pagamento (inativação lógica com ativo = false e retorno do boleto para PENDENTE).
     * @param id identificador do pagamento
     * @return ResponseEntity com status 204 No Content se estornado, 400 se já estornado ou 404 Not Found
     * @author eduardo
     */
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE','FISCAL')")
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> estornar(@PathVariable("id") Long id,
            @RequestParam(required = false) String motivo) {
        pagamentoService.estornar(id, motivo);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
