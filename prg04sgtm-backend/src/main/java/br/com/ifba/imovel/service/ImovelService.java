package br.com.ifba.imovel.service;

import br.com.ifba.infrastructure.exception.BusinessException;
import br.com.ifba.infrastructure.exception.ResourceNotFoundException;

import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.entity.Endereco;
import br.com.ifba.contribuinte.repository.ContribuinteRepository;
import br.com.ifba.infrastructure.util.StringUtil;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.imovel.repository.ImovelRepository;
import br.com.ifba.lancamento.repository.LancamentoImpostoRepository;
import br.com.ifba.usuario.service.UsuarioAutenticadoProvider;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 *
 * @author eduar
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ImovelService implements ImovelIService {

    private final ImovelRepository       imovelRepository;

    private final ContribuinteRepository contribuinteRepository; // para buscar o dono do imóvel

    private final LancamentoImpostoRepository lancamentoRepository;

    private final BoletosPrefeituraRepository boletoRepository;

    private final UsuarioAutenticadoProvider usuarioAutenticadoProvider;

    @Value("${iptu.valor-m2-terreno:500.00}")
    private BigDecimal valorM2Terreno;

    @Value("${iptu.valor-m2-construcao:800.00}")
    private BigDecimal valorM2Construcao;

    private static final Logger log = LoggerFactory.getLogger(ImovelService.class);


    @Override
    public Imovel salvar(Imovel imovel) {
        log.info("Iniciando o processo de salvar Imovel.");
        if (imovel == null || imovel.getId() != null) {
            throw new BusinessException("Dados inválidos para criação.");
        }
        validarImovel(imovel);

        // Verifica unicidade da inscrição imobiliária
        Optional<Imovel> duplicado =
                imovelRepository.findByInscricaoImobiliaria(imovel.getInscricaoImobiliaria());
        if (duplicado.isPresent()) {
            throw new BusinessException("Esta inscrição imobiliária já está cadastrada no sistema.");
        }

        // Garante que o Contribuinte informado existe no banco antes de associar
        Contribuinte contribuinte = buscarContribuintePorId(imovel.getContribuinte().getId());
        imovel.setContribuinte(contribuinte);

        // CascadeType.ALL garante que o Endereco é persistido junto com o Imovel
        return imovelRepository.save(imovel);
    }


    @Override
    public Imovel atualizar(Long id, Imovel dadosNovos) {
        return atualizar(id, dadosNovos, false);
    }

    @Override
    public Imovel atualizar(Long id, Imovel dadosNovos, boolean transferirComDebitos) {
        log.info("Iniciando processo de atualização de Imovel para o ID: {}", id);
        if (id == null || dadosNovos == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }

        Imovel imovelExistente = buscarPorId(id);

        BigDecimal areaTerrenoAnterior    = imovelExistente.getAreaTerreno();
        BigDecimal areaConstruidaAnterior = imovelExistente.getAreaConstruida();
        BigDecimal valorVenalAnterior     = imovelExistente.getValorVenal();
        Long contribuinteAnteriorId = imovelExistente.getContribuinte() != null
                ? imovelExistente.getContribuinte().getId()
                : null;

        // Verifica unicidade da nova inscrição imobiliária (ignora o próprio registro)
        Optional<Imovel> duplicado =
                imovelRepository.findByInscricaoImobiliaria(dadosNovos.getInscricaoImobiliaria());
        if (duplicado.isPresent() && !duplicado.get().getId().equals(id)) {
            throw new BusinessException(
                    "Esta inscrição imobiliária já está sendo utilizada por outro imóvel.");
        }

        // Atualiza os campos simples
        imovelExistente.setInscricaoImobiliaria(dadosNovos.getInscricaoImobiliaria());
        imovelExistente.setAreaTerreno(dadosNovos.getAreaTerreno());
        imovelExistente.setAreaConstruida(dadosNovos.getAreaConstruida());
        imovelExistente.setValorVenal(dadosNovos.getValorVenal());
        imovelExistente.setLatitude(dadosNovos.getLatitude());
        imovelExistente.setLongitude(dadosNovos.getLongitude());

        // Atualiza o Contribuinte se foi alterado
        Long contribuinteNovoId = dadosNovos.getContribuinte() != null
                ? dadosNovos.getContribuinte().getId()
                : null;
        if (contribuinteNovoId != null && !contribuinteNovoId.equals(contribuinteAnteriorId)) {
            if (!podeEditarDadosFiscais()) {
                throw new AccessDeniedException(
                        "Somente perfis ADMIN, GERENTE ou FISCAL podem alterar o proprietário do imóvel.");
            }
            if (!transferirComDebitos
                    && boletoRepository.countEmAbertoPorImovel(id) > 0) {
                throw new BusinessException(
                        "O imóvel possui boletos em aberto. Informe "
                        + "transferirComDebitos=true para transferir a propriedade.");
            }
            Contribuinte novoContribuinte = buscarContribuintePorId(contribuinteNovoId);
            imovelExistente.setContribuinte(novoContribuinte);
        }

        // Merge in-place do Endereco — mesmo padrão de ContribuinteService
        Endereco enderecoNovo       = dadosNovos.getEndereco();
        Endereco enderecoGerenciado = imovelExistente.getEndereco();

        if (enderecoNovo == null) {
            throw new BusinessException("Os dados de endereço do imóvel são obrigatórios.");
        }

        if (enderecoGerenciado == null) {
            imovelExistente.setEndereco(enderecoNovo);
        } else {
            enderecoGerenciado.setLogradouro(enderecoNovo.getLogradouro());
            enderecoGerenciado.setNumero(enderecoNovo.getNumero());
            enderecoGerenciado.setComplemento(enderecoNovo.getComplemento());
            enderecoGerenciado.setBairro(enderecoNovo.getBairro());
            enderecoGerenciado.setCidade(enderecoNovo.getCidade());
            enderecoGerenciado.setEstado(enderecoNovo.getEstado());
            enderecoGerenciado.setCep(enderecoNovo.getCep());
        }

        validarImovel(imovelExistente);

        boolean dadosFiscaisAlterados =
                valorDiferente(areaTerrenoAnterior, imovelExistente.getAreaTerreno())
                || valorDiferente(areaConstruidaAnterior, imovelExistente.getAreaConstruida())
                || valorDiferente(valorVenalAnterior, imovelExistente.getValorVenal());
        if (dadosFiscaisAlterados && !podeEditarDadosFiscais()
                && lancamentoRepository.existsByImovelIdAndAnoAndAtivoTrue(
                        id, LocalDate.now().getYear())) {
            throw new AccessDeniedException(
                    "Somente perfis ADMIN, GERENTE ou FISCAL podem alterar área ou valor venal "
                    + "de imóvel com lançamento ativo no exercício atual.");
        }

        return imovelRepository.save(imovelExistente);
    }


    @Override
    public Imovel buscarPorId(Long id) {
        log.info("Buscando Imovel de ID: {}.", id);

        if (id == null) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        Imovel imovel = imovelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Recurso não encontrado."));
        if (!Boolean.TRUE.equals(imovel.getAtivo())) {
            throw new ResourceNotFoundException("Recurso não encontrado.");
        }
        return imovel;
    }


    @Override
    public Page<Imovel> findAll(Pageable pageable) {
        log.info("Listando todos os Imóveis ativos.");
        return imovelRepository.findByAtivoTrue(pageable);
    }


    @Override
    public List<Imovel> listarPorContribuinteAtivo(Long contribuinteId) {
        log.info("Listando imóveis ativos do Contribuinte ID: {}", contribuinteId);
        return imovelRepository.findByContribuinteIdAndAtivoTrue(contribuinteId);
    }

    @Override
    public void inativar(Long id) {
        log.info("Iniciando a INATIVAÇÃO do Imóvel ID: {}", id);

        if (id == null || id <= 0) {
            log.error("Tentativa de deletar com ID nulo ou inválido.");
            throw new BusinessException("O ID do imóvel é inválido.");
        }

        Imovel imovel = buscarPorId(id);

        if (lancamentoRepository.existsByImovelIdAndAtivoTrue(id)) {
            throw new BusinessException(
                    "Não é possível inativar um imóvel com lançamentos ativos.");
        }

        imovel.inativar();
        imovelRepository.save(imovel);

        log.info("Imóvel ID {} inativado com sucesso.", id);
    }

    public void validarImovel(Imovel imovel) {
        log.info("Executando a validação de negócio para Imovel.");

        if (imovel == null) {
            log.error("Falha: objeto Imovel nulo.");
            throw new BusinessException("Os dados do imóvel não foram preenchidos.");
        }

        // Inscrição imobiliária
        if (StringUtil.isNullOrEmpty(imovel.getInscricaoImobiliaria())) {
            throw new BusinessException("A inscrição imobiliária é obrigatória.");
        }
        imovel.setInscricaoImobiliaria(imovel.getInscricaoImobiliaria().trim().toUpperCase());

        // Área do terreno
        if (imovel.getAreaTerreno() == null
                || imovel.getAreaTerreno().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("A área do terreno deve ser maior que zero.");
        }

        // Área construída
        if (imovel.getAreaConstruida() == null
                || imovel.getAreaConstruida().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("A área construída não pode ser negativa.");
        }

        // Valor venal: opcional; quando ausente/zero, calcula pela metragem (PGV).
        if (imovel.getValorVenal() == null
                || imovel.getValorVenal().compareTo(BigDecimal.ZERO) <= 0) {
            boolean temArea = (imovel.getAreaTerreno() != null
                        && imovel.getAreaTerreno().signum() > 0)
                    || (imovel.getAreaConstruida() != null
                        && imovel.getAreaConstruida().signum() > 0);
            if (!temArea) {
                throw new BusinessException(
                        "Informe o valor venal ou ao menos uma área maior que zero.");
            }
            imovel.setValorVenal(
                    imovel.calcularValorVenal(valorM2Terreno, valorM2Construcao));
        }
        if (imovel.getValorVenal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O valor venal deve ser maior que zero.");
        }

        // Contribuinte obrigatório
        if (imovel.getContribuinte() == null) {
            throw new BusinessException("O imóvel deve estar associado a um contribuinte.");
        }

        // Coordenadas geográficas (opcionais)
        validarCoordenadas(imovel.getLatitude(), imovel.getLongitude());

        // Endereço
        validarEndereco(imovel.getEndereco());

        log.info("Validação de Imovel concluída com sucesso.");
    }

    private boolean podeEditarDadosFiscais() {
        String nivel = usuarioAutenticadoProvider.get().getNivelAcesso();
        if (nivel == null) {
            return false;
        }
        String normalizado = nivel.trim().toUpperCase();
        return "ADMIN".equals(normalizado) || "GERENTE".equals(normalizado)
                || "FISCAL".equals(normalizado);
    }

    private boolean valorDiferente(BigDecimal atual, BigDecimal novo) {
        if (atual == null || novo == null) {
            return atual != novo;
        }
        return atual.compareTo(novo) != 0;
    }

    private Contribuinte buscarContribuintePorId(Long contribuinteId) {
        Contribuinte contribuinte = contribuinteRepository.findById(contribuinteId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Contribuinte de ID " + contribuinteId + " não encontrado no banco de dados."));
        if (!Boolean.TRUE.equals(contribuinte.getAtivo())) {
            throw new BusinessException("O contribuinte informado está inativo.");
        }
        return contribuinte;
    }


    private void validarCoordenadas(Double latitude, Double longitude) {
        if (latitude != null && (!Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0)) {
            throw new BusinessException("A latitude deve estar entre -90.0 e 90.0.");
        }
        if (longitude != null && (!Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0)) {
            throw new BusinessException("A longitude deve estar entre -180.0 e 180.0.");
        }
    }

    // Valida Endereco (mesmo padrão de ContribuinteService)
    private void validarEndereco(Endereco endereco) {
        if (endereco == null) {
            throw new BusinessException("Os dados de endereço do imóvel são obrigatórios.");
        }
        if (StringUtil.isNullOrEmpty(endereco.getLogradouro())) {
            throw new BusinessException("O logradouro do endereço é obrigatório.");
        }
        if (StringUtil.isNullOrEmpty(endereco.getNumero())) {
            throw new BusinessException("O número do endereço é obrigatório.");
        }
        if (StringUtil.isNullOrEmpty(endereco.getBairro())) {
            throw new BusinessException("O bairro do endereço é obrigatório.");
        }
        if (StringUtil.isNullOrEmpty(endereco.getCidade())) {
            throw new BusinessException("A cidade do endereço é obrigatória.");
        }
        if (StringUtil.isNullOrEmpty(endereco.getEstado())
                || endereco.getEstado().trim().length() != 2) {
            throw new BusinessException("O estado deve ser informado com a sigla de 2 letras (ex: BA).");
        }
        String cepDigitos = endereco.getCep() == null ? "" : endereco.getCep().replaceAll("\\D", "");
        if (cepDigitos.length() != 8) {
            throw new BusinessException("O CEP deve ter exatamente 8 dígitos.");
        }

        // Normaliza
        endereco.setLogradouro(endereco.getLogradouro().trim());
        endereco.setNumero(endereco.getNumero().trim());
        if (!StringUtil.isNullOrEmpty(endereco.getComplemento())) {
            endereco.setComplemento(endereco.getComplemento().trim());
        }
        endereco.setBairro(endereco.getBairro().trim());
        endereco.setCidade(endereco.getCidade().trim());
        endereco.setEstado(endereco.getEstado().trim().toUpperCase());
        endereco.setCep(cepDigitos);
    }
}
