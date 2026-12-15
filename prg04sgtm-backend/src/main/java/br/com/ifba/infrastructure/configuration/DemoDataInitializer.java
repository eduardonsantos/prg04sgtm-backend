package br.com.ifba.infrastructure.configuration;

import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.boleto.repository.BoletosPrefeituraRepository;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.contribuinte.repository.ContribuinteRepository;
import br.com.ifba.contribuinte.service.ContribuinteIService;
import br.com.ifba.endereco.entity.Endereco;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.imovel.service.ImovelIService;
import br.com.ifba.imposto.entity.ImpostoIPTU;
import br.com.ifba.imposto.service.ImpostoIService;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.lancamento.service.LancamentoImpostoIService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Popula dados de demonstração quando o perfil "dev" está ativo.
 * Idempotente: não faz nada se o contribuinte de referência já existir.
 */
@Component
@Profile("dev")
@Slf4j
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private static final String CPF_REFERENCIA = "52998224725";

    private final ContribuinteRepository contribuinteRepository;

    private final ContribuinteIService contribuinteService;

    private final ImovelIService imovelService;

    private final ImpostoIService impostoService;

    private final LancamentoImpostoIService lancamentoService;

    private final BoletosPrefeituraRepository boletoRepository;

    @Override
    public void run(String... args) {
        if (contribuinteRepository.findByCpfCnpjAndAtivoTrue(CPF_REFERENCIA).isPresent()) {
            log.info("Dados de demonstração já existem. Nada a fazer.");
            return;
        }

        log.info("Criando dados de demonstração (perfil dev)...");

        Contribuinte maria = contribuinteService.salvar(criarContribuinte(
                "Maria Oliveira", CPF_REFERENCIA, "71999990001", "maria@demo.com",
                "Rua das Flores", "10", "Centro", "Salvador", "BA", "40000000"));

        Contribuinte joao = contribuinteService.salvar(criarContribuinte(
                "João Pereira", "11144477735", "71999990002", "joao@demo.com",
                "Avenida Central", "250", "Comércio", "Salvador", "BA", "40000001"));

        Imovel casa = imovelService.salvar(criarImovel(
                "DEMO-001", "120.00", "80.00", "250000.00", maria,
                "Rua das Flores", "10", "Centro", "Salvador", "BA", "40000000",
                -11.1325, -42.1135));

        Imovel terreno = imovelService.salvar(criarImovel(
                "DEMO-002", "300.00", "0.00", "180000.00", joao,
                "Avenida Central", "250", "Comércio", "Salvador", "BA", "40000001",
                -11.1338, -42.1148));

        ImpostoIPTU iptu = new ImpostoIPTU();
        iptu.setDescricao("IPTU Urbano " + LocalDate.now().getYear());
        iptu.setAnoExercicio(LocalDate.now().getYear());
        iptu.setAliquotaTerreno(new BigDecimal("1.5000"));
        iptu.setAliquotaConstrucao(new BigDecimal("0.8000"));
        iptu.setAtivo(true);
        ImpostoIPTU iptuSalvo = (ImpostoIPTU) impostoService.salvar(iptu);

        LancamentoImposto lancamentoCasa = lancamentoService.salvar(
                criarLancamento(casa, iptuSalvo), 3);

        LancamentoImposto lancamentoTerreno = lancamentoService.salvar(
                criarLancamento(terreno, iptuSalvo), 1);

        // Deixa o primeiro boleto da casa vencido para a demonstração de juros/multa.
        List<BoletosPrefeitura> boletosCasa = boletoRepository
                .findByLancamentoImpostoIdAndAtivoTrue(lancamentoCasa.getId());
        if (!boletosCasa.isEmpty()) {
            BoletosPrefeitura vencido = boletosCasa.get(0);
            vencido.setDataVencimento(LocalDate.now().minusDays(15));
            vencido.setStatus("VENCIDO");
            boletoRepository.save(vencido);
        }

        log.info("Dados de demonstração criados: 2 contribuintes, 2 imóveis, "
                + "1 IPTU, 2 lançamentos ({} e {}).",
                lancamentoCasa.getId(), lancamentoTerreno.getId());
    }

    private Contribuinte criarContribuinte(String nome, String cpfCnpj, String telefone,
            String email, String logradouro, String numero, String bairro,
            String cidade, String estado, String cep) {
        Contribuinte contribuinte = new Contribuinte();
        contribuinte.setNome(nome);
        contribuinte.setCpfCnpj(cpfCnpj);
        contribuinte.setTelefone(telefone);
        contribuinte.setEmail(email);
        contribuinte.setAtivo(true);
        contribuinte.setEndereco(criarEndereco(logradouro, numero, bairro, cidade, estado, cep));
        return contribuinte;
    }

    private Imovel criarImovel(String inscricao, String areaTerreno, String areaConstruida,
            String valorVenal, Contribuinte contribuinte, String logradouro, String numero,
            String bairro, String cidade, String estado, String cep,
            Double latitude, Double longitude) {
        Imovel imovel = new Imovel();
        imovel.setInscricaoImobiliaria(inscricao);
        imovel.setAreaTerreno(new BigDecimal(areaTerreno));
        imovel.setAreaConstruida(new BigDecimal(areaConstruida));
        imovel.setValorVenal(new BigDecimal(valorVenal));
        imovel.setAtivo(true);
        imovel.setLatitude(latitude);
        imovel.setLongitude(longitude);
        imovel.setContribuinte(contribuinte);
        imovel.setEndereco(criarEndereco(logradouro, numero, bairro, cidade, estado, cep));
        return imovel;
    }

    private LancamentoImposto criarLancamento(Imovel imovel, ImpostoIPTU imposto) {
        LancamentoImposto lancamento = new LancamentoImposto();
        lancamento.setImovel(imovel);
        lancamento.setImposto(imposto);
        lancamento.setAtivo(true);
        return lancamento;
    }

    private Endereco criarEndereco(String logradouro, String numero, String bairro,
            String cidade, String estado, String cep) {
        Endereco endereco = new Endereco();
        endereco.setLogradouro(logradouro);
        endereco.setNumero(numero);
        endereco.setBairro(bairro);
        endereco.setCidade(cidade);
        endereco.setEstado(estado);
        endereco.setCep(cep);
        return endereco;
    }
}
