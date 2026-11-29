package br.com.ifba.lancamento.controller;

import br.com.ifba.lancamento.dto.LancamentoImpostoRequestDto;
import br.com.ifba.lancamento.dto.LancamentoImpostoResponseDto;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.lancamento.service.LancamentoImpostoIService;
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
 * Controller REST para o gerenciamento de Lançamentos de Impostos.
 * Mapeado para o caminho plural em português sem acentos: /lancamentos
 *
 * @author Eduardo Nascimento
 * @apiNote Controller da API REST v1 responsável pelas operações de lançamentos de impostos.
 */
@RestController
@RequestMapping(path = "/lancamentos")
@RequiredArgsConstructor
public class LancamentoImpostoController {

    private final LancamentoImpostoIService lancamentoService;

    /**
     * Responsabilidade: Realizar o lançamento tributário de um imóvel, calculando o valor venal e gerando boletos.
     * Status HTTP: Retorna 201 Created com o DTO do lançamento persistido.
     *
     * @apiNote Realiza um novo lançamento de imposto para um imóvel, gerando seus boletos parcelados.
     * @param dto dados do lançamento com ID do imóvel, ID do imposto e quantidade de parcelas
     * @return ResponseEntity com status 201 Created e o DTO do lançamento criado
     * @author eduardo
     */
    @PostMapping(path = "/save",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LancamentoImpostoResponseDto> salvar(@Valid @RequestBody LancamentoImpostoRequestDto dto) {
        LancamentoImposto entity = dto.paraEntidade();
        LancamentoImposto salvo = lancamentoService.salvar(entity, dto.quantidadeParcelas());
        return ResponseEntity.status(HttpStatus.CREATED).body(LancamentoImpostoResponseDto.deEntidade(salvo));
    }

    /**
     * Responsabilidade: Listar todos os lançamentos de impostos ativos.
     * Status HTTP: Retorna 200 OK com a lista de DTOs.
     *
     * @apiNote Lista todos os lançamentos de imposto ativos.
     * @return ResponseEntity com status 200 OK e a lista de DTOs dos lançamentos
     * @author eduardo
     */
    @GetMapping(path = "/findall", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<LancamentoImpostoResponseDto>> listarAtivos() {
        List<LancamentoImposto> ativos = lancamentoService.listarAtivos();
        List<LancamentoImpostoResponseDto> response = ativos.stream()
                .map(LancamentoImpostoResponseDto::deEntidade)
                .toList();
        return ResponseEntity.ok(response);
    }

    /**
     * Responsabilidade: Buscar um lançamento de imposto específico pelo ID.
     * Status HTTP: Retorna 200 OK se encontrado e ativo; retorna 404 Not Found se inexistente ou inativo.
     *
     * @apiNote Busca um lançamento de imposto pelo seu ID.
     * @param id identificador do lançamento
     * @return ResponseEntity com status 200 OK ou 404 Not Found se inexistente ou inativo
     * @author eduardo
     */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LancamentoImpostoResponseDto> buscarPorId(@PathVariable("id") Long id) {
        try {
            LancamentoImposto entity = lancamentoService.buscarPorId(id);
            if (entity == null || Boolean.FALSE.equals(entity.getAtivo())) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
            }
            return ResponseEntity.ok(LancamentoImpostoResponseDto.deEntidade(entity));
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().contains("não encontrado")) {
                throw e;
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * Responsabilidade: Atualizar as informações de cálculo ou tributo de um lançamento existente.
     * Status HTTP: Retorna 204 No Content; retorna 404 Not Found se não encontrado.
     *
     * @apiNote Atualiza um lançamento de imposto existente.
     * @param dto dados para atualização
     * @return ResponseEntity com status 204 No Content, ou 404 Not Found
     * @author eduardo
     */
    @PutMapping(path = "/update",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> atualizar(@Valid @RequestBody LancamentoImpostoRequestDto dto) {
        if (dto.id() == null) {
            throw new IllegalArgumentException("O ID do lançamento é obrigatório para atualização.");
        }
        try {
            LancamentoImposto entity = dto.paraEntidade();
            lancamentoService.atualizar(dto.id(), entity);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().contains("não encontrado")) {
                throw e;
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    /**
     * Responsabilidade: Inativar logicamente um lançamento de imposto (ativo = false).
     * Status HTTP: Retorna 204 No Content se inativado; retorna 404 Not Found se id inexistente.
     *
     * @apiNote Inativa logicamente o lançamento de imposto (ativo = false).
     * @param id identificador do lançamento
     * @return ResponseEntity com status 204 No Content se inativado, ou 404 Not Found
     * @author eduardo
     */
    @DeleteMapping(path = "/delete/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> inativar(@PathVariable("id") Long id) {
        try {
            lancamentoService.inativar(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            if (e.getMessage() == null || !e.getMessage().contains("não encontrado")) {
                throw e;
            }
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }
}
