package br.com.ifba.imposto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import br.com.ifba.imposto.entity.ImpostoIPTU;
import br.com.ifba.imovel.entity.Imovel;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ImpostoIPTUTest {

    private static final BigDecimal VALOR_M2_TERRENO = new BigDecimal("500.00");
    private static final BigDecimal VALOR_M2_CONSTRUCAO = new BigDecimal("800.00");

    private ImpostoIPTU iptu(String aliquotaTerreno, String aliquotaConstrucao) {
        ImpostoIPTU iptu = new ImpostoIPTU();
        iptu.setAliquotaTerreno(new BigDecimal(aliquotaTerreno));
        iptu.setAliquotaConstrucao(new BigDecimal(aliquotaConstrucao));
        return iptu;
    }

    private Imovel imovel(String areaTerreno, String areaConstruida, String valorVenal) {
        Imovel imovel = new Imovel();
        imovel.setAreaTerreno(new BigDecimal(areaTerreno));
        imovel.setAreaConstruida(new BigDecimal(areaConstruida));
        imovel.setValorVenal(new BigDecimal(valorVenal));
        return imovel;
    }

    @Test
    void usaValorVenalDoImovelQuandoPositivo() {
        ImpostoIPTU iptu = iptu("2.00", "1.00");
        Imovel imovel = imovel("100.00", "50.00", "100000.00");

        BigDecimal imposto = iptu.calcularImposto(
                imovel, VALOR_M2_TERRENO, VALOR_M2_CONSTRUCAO);

        // Imóvel edificado: 100.000,00 * 1% = 1.000,00
        assertEquals(new BigDecimal("1000.00"), imposto);
    }

    @Test
    void calculaPorAreaQuandoValorVenalAusente() {
        ImpostoIPTU iptu = iptu("2.00", "1.00");
        Imovel imovel = imovel("100.00", "0.00", "0.00");

        BigDecimal imposto = iptu.calcularImposto(
                imovel, VALOR_M2_TERRENO, VALOR_M2_CONSTRUCAO);

        // Terreno baldio: (100 * 500) * 2% = 1.000,00
        assertEquals(new BigDecimal("1000.00"), imposto);
    }

    @Test
    void calculaAreaConstruidaComValoresParametrizados() {
        ImpostoIPTU iptu = iptu("2.00", "1.00");
        Imovel imovel = imovel("10.00", "10.00", "0.00");

        BigDecimal imposto = iptu.calcularImposto(
                imovel, VALOR_M2_TERRENO, VALOR_M2_CONSTRUCAO);

        // ((10 * 500) + (10 * 800)) = 13.000,00 * 1% = 130,00
        assertEquals(new BigDecimal("130.00"), imposto);
    }

    @Test
    void arredondaComHalfEven() {
        ImpostoIPTU iptu = iptu("2.00", "2.50");
        Imovel imovel = imovel("1.00", "1.00", "100.05");

        BigDecimal imposto = iptu.calcularImposto(
                imovel, VALOR_M2_TERRENO, VALOR_M2_CONSTRUCAO);

        // 100,05 * 2,5% = 2,50125 -> 2,50 (HALF_EVEN)
        assertEquals(new BigDecimal("2.50"), imposto);
    }
}
