package br.com.ifba;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import br.com.ifba.boleto.dto.BoletosPrefeituraPostRequestDto;
import br.com.ifba.boleto.entity.BoletosPrefeitura;
import br.com.ifba.contribuinte.dto.ContribuintePostRequestDto;
import br.com.ifba.contribuinte.dto.ContribuinteGetResponseDto;
import br.com.ifba.contribuinte.entity.Contribuinte;
import br.com.ifba.endereco.dto.EnderecoDto;
import br.com.ifba.imovel.dto.ImovelGetResponseDto;
import br.com.ifba.imovel.dto.ImovelPostRequestDto;
import br.com.ifba.imovel.dto.ImovelPutRequestDto;
import br.com.ifba.imovel.entity.Imovel;
import br.com.ifba.infrastructure.mapper.ObjectMapperUtil;
import br.com.ifba.lancamento.dto.LancamentoImpostoPostRequestDto;
import br.com.ifba.lancamento.entity.LancamentoImposto;
import br.com.ifba.pagamento.dto.PagamentoPostRequestDto;
import br.com.ifba.pagamento.entity.Pagamento;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DtoEntityMappingTest {

    private final ObjectMapperUtil objectMapperUtil = new ObjectMapperUtil();

    @Test
    void converteEnderecosCompostosEReferenciasPorId() {
        EnderecoDto enderecoDto = new EnderecoDto(
            "Rua das Flores",
            "10",
            "Apto 2",
            "Centro",
            "Salvador",
            "BA",
            "40000000"
        );

        Contribuinte contribuinte = objectMapperUtil.map(
            new ContribuintePostRequestDto("Pessoa Teste", "12345678900", "71999999999", "teste@example.com", enderecoDto),
            Contribuinte.class
        );
        assertNotNull(contribuinte.getEndereco());
        assertEquals("40000000", contribuinte.getEndereco().getCep());

        Imovel imovel = objectMapperUtil.map(
            new ImovelPostRequestDto("IM-001", new BigDecimal("100.00"), new BigDecimal("60.00"), new BigDecimal("150000.00"), 42L, enderecoDto, -11.1325, -42.1135),
            Imovel.class
        );
        assertEquals(42L, imovel.getContribuinte().getId());
        assertNotNull(imovel.getEndereco());
        assertEquals("Rua das Flores", imovel.getEndereco().getLogradouro());
        assertEquals(-11.1325, imovel.getLatitude());
        assertEquals(-42.1135, imovel.getLongitude());

        ImovelGetResponseDto imovelResposta = objectMapperUtil.map(imovel, ImovelGetResponseDto.class);
        assertEquals(-11.1325, imovelResposta.getLatitude());
        assertEquals(-42.1135, imovelResposta.getLongitude());

        Imovel imovelSemCoordenadas = objectMapperUtil.map(
            new ImovelPostRequestDto("IM-002", new BigDecimal("100.00"), new BigDecimal("60.00"), new BigDecimal("150000.00"), 42L, enderecoDto),
            Imovel.class
        );
        assertNull(imovelSemCoordenadas.getLatitude());
        assertNull(imovelSemCoordenadas.getLongitude());

        Imovel imovelAtualizado = objectMapperUtil.map(
            new ImovelPutRequestDto(1L, "IM-001", new BigDecimal("100.00"), new BigDecimal("60.00"), new BigDecimal("150000.00"), 42L, enderecoDto, false, -11.1338, -42.1148),
            Imovel.class
        );
        assertEquals(-11.1338, imovelAtualizado.getLatitude());
        assertEquals(-42.1148, imovelAtualizado.getLongitude());

        LancamentoImposto lancamento = objectMapperUtil.map(
            new LancamentoImpostoPostRequestDto(42L, 7L, 12, null, false),
            LancamentoImposto.class
        );
        assertEquals(42L, lancamento.getImovel().getId());
        assertEquals(7L, lancamento.getImposto().getId());

        BoletosPrefeitura boleto = objectMapperUtil.map(
            new BoletosPrefeituraPostRequestDto("123456789", new BigDecimal("125.00"), LocalDate.of(2026, 12, 31), null, 9L),
            BoletosPrefeitura.class
        );
        assertEquals(9L, boleto.getLancamentoImposto().getId());

        Pagamento pagamento = objectMapperUtil.map(
            new PagamentoPostRequestDto(13L, new BigDecimal("125.00"), LocalDate.now(),
                "BALCAO", null),
            Pagamento.class
        );
        assertEquals(13L, pagamento.getBoletoPrefeitura().getId());
    }

    @Test
    void converteEntidadeParaRespostaComEnderecoComposto() {
        EnderecoDto enderecoDto = new EnderecoDto(
            "Avenida Central",
            "25",
            null,
            "Comércio",
            "Salvador",
            "BA",
            "40000001"
        );
        Contribuinte contribuinte = new Contribuinte();
        contribuinte.setNome("Pessoa Teste");
        contribuinte.setEndereco(enderecoDto.paraEntidade());

        EnderecoDto endereco = objectMapperUtil.map(contribuinte, ContribuinteGetResponseDto.class).getEndereco();
        assertNotNull(endereco);
        assertEquals("Avenida Central", endereco.getLogradouro());
        assertEquals("40000001", endereco.getCep());
    }
}
