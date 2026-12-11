package br.com.ifba.client;

import br.com.ifba.boleto.dto.BoletosPrefeituraPostRequestDto;
import br.com.ifba.contribuinte.dto.ContribuintePostRequestDto;
import br.com.ifba.endereco.dto.EnderecoDto;
import br.com.ifba.imovel.dto.ImovelPostRequestDto;
import br.com.ifba.imposto.dto.ImpostoPostRequestDto;
import br.com.ifba.lancamento.dto.LancamentoImpostoPostRequestDto;
import br.com.ifba.pagamento.dto.PagamentoPostRequestDto;
import br.com.ifba.usuario.dto.UsuarioPostRequestDto;
import java.time.LocalDate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Cliente HTTP síncrono utilizando Spring WebClient para consumir os endpoints REST dos 7 domínios.
 *
 * @author Eduardo Nascimento
 */
@Slf4j
public class SpringClient {

    /**
     * Executa chamadas POST e GET paginadas para todos os domínios da API local em ordem de dependência.
     *
     * @param args argumentos de linha de comando
     */
    public static void main(String[] args) {
        WebClient webClient = WebClient.builder()
                .baseUrl("http://localhost:8080")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();

        testarUsuario(webClient);
        testarContribuinte(webClient);
        testarImovel(webClient);
        testarImposto(webClient);
        testarLancamentoImposto(webClient);
        testarBoletosPrefeitura(webClient);
        testarPagamento(webClient);
    }

    private static void testarUsuario(WebClient webClient) {
        UsuarioPostRequestDto dto = new UsuarioPostRequestDto(
                "Fiscal Client",
                "fiscal.client",
                "Fiscal123",
                "FISCAL"
        );
        String postResponse = webClient.post()
                .uri("/usuarios/save")
                .body(Mono.just(dto), UsuarioPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /usuarios/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/usuarios/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /usuarios/findall: {}", getResponse);
    }

    private static void testarContribuinte(WebClient webClient) {
        ContribuintePostRequestDto dto = new ContribuintePostRequestDto(
                "Maria Client",
                "12345678901",
                "71999998888",
                "maria.client@example.com",
                criarEnderecoExemplo()
        );
        String postResponse = webClient.post()
                .uri("/contribuintes/save")
                .body(Mono.just(dto), ContribuintePostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /contribuintes/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/contribuintes/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /contribuintes/findall: {}", getResponse);
    }

    private static void testarImovel(WebClient webClient) {
        ImovelPostRequestDto dto = new ImovelPostRequestDto(
                "IMOVEL-CLIENT-01",
                new java.math.BigDecimal("250.00"),
                new java.math.BigDecimal("120.00"),
                new java.math.BigDecimal("350000.00"),
                1L,
                criarEnderecoExemplo()
        );
        String postResponse = webClient.post()
                .uri("/imoveis/save")
                .body(Mono.just(dto), ImovelPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /imoveis/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/imoveis/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /imoveis/findall: {}", getResponse);
    }

    private static void testarImposto(WebClient webClient) {
        ImpostoPostRequestDto dto = new ImpostoPostRequestDto(
                "IPTU 2026 Client",
                2026,
                new java.math.BigDecimal("3.00"),
                new java.math.BigDecimal("1.00")
        );
        String postResponse = webClient.post()
                .uri("/impostos/save")
                .body(Mono.just(dto), ImpostoPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /impostos/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/impostos/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /impostos/findall: {}", getResponse);
    }

    private static void testarLancamentoImposto(WebClient webClient) {
        LancamentoImpostoPostRequestDto dto = new LancamentoImpostoPostRequestDto(
                1L,
                1L,
                12,
                null,
                false
        );
        String postResponse = webClient.post()
                .uri("/lancamentos/save")
                .body(Mono.just(dto), LancamentoImpostoPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /lancamentos/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/lancamentos/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /lancamentos/findall: {}", getResponse);
    }

    private static void testarBoletosPrefeitura(WebClient webClient) {
        BoletosPrefeituraPostRequestDto dto = new BoletosPrefeituraPostRequestDto(
                null,
                new java.math.BigDecimal("350.00"),
                LocalDate.of(2027, 12, 31),
                "PENDENTE",
                1L
        );
        String postResponse = webClient.post()
                .uri("/boletos/save")
                .body(Mono.just(dto), BoletosPrefeituraPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /boletos/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/boletos/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /boletos/findall: {}", getResponse);
    }

    private static void testarPagamento(WebClient webClient) {
        PagamentoPostRequestDto dto = new PagamentoPostRequestDto(
                1L, new java.math.BigDecimal("100.00"), java.time.LocalDate.now(),
                "BALCAO", null);
        String postResponse = webClient.post()
                .uri("/pagamentos/save")
                .body(Mono.just(dto), PagamentoPostRequestDto.class)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("POST /pagamentos/save: {}", postResponse);

        String getResponse = webClient.get()
                .uri("/pagamentos/findall?page=0&size=5")
                .retrieve()
                .bodyToMono(String.class)
                .block();
        log.info("GET /pagamentos/findall: {}", getResponse);
    }

    private static EnderecoDto criarEnderecoExemplo() {
        return new EnderecoDto(
                "Rua das Flores",
                "100",
                "Apto 2",
                "Centro",
                "Salvador",
                "BA",
                "40000000"
        );
    }
}
