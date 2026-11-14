package br.com.flinformatica.sistema_controle_equipamentos.utils;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;

class PagamentosUtilsTest {
    private PagamentoVendaRequest pagamento(String forma, String valor) {
        return new PagamentoVendaRequest(null, forma, new BigDecimal(valor), null);
    }

    @Test
    void descontaTrocoSomenteDoDinheiroIndependenteDaOrdem() {
        for (var lista : List.of(
                List.of(pagamento("DINHEIRO", "100"), pagamento("PIX", "20")),
                List.of(pagamento("PIX", "20"), pagamento("DINHEIRO", "100")))) {
            var result = PagamentosUtils.descontarTroco(lista, new BigDecimal("100"));
            var dinheiro = result.stream().filter(p -> p.pagamento().getForma_pagamento().equals("DINHEIRO")).findFirst().orElseThrow();
            var pix = result.stream().filter(p -> p.pagamento().getForma_pagamento().equals("PIX")).findFirst().orElseThrow();
            assertEquals(new BigDecimal("80.00"), dinheiro.pagamento().getValor_pago());
            assertEquals(new BigDecimal("20.00"), dinheiro.troco());
            assertEquals(new BigDecimal("20.00"), pix.pagamento().getValor_pago());
        }
    }

    @Test
    void naoDevolveTrocoDePagamentoEletronicoExcedente() {
        assertThrows(DefaultErrorException.class, () -> PagamentosUtils.descontarTroco(
                List.of(pagamento("PIX", "120"), pagamento("DINHEIRO", "10")), new BigDecimal("100")));
    }

    @Test
    void preservaDinheiroInteiramenteDevolvidoEValoresEmCentavos() {
        var result = PagamentosUtils.descontarTroco(List.of(pagamento("PIX", "99.99"), pagamento("DINHEIRO", "100")), new BigDecimal("99.99"));
        assertEquals(new BigDecimal("0.00"), result.get(1).pagamento().getValor_pago());
        assertEquals(new BigDecimal("100.00"), result.get(1).troco());
    }

    @Test
    void mantemRecebimentosParciaisSemInventarTroco() {
        var result = PagamentosUtils.descontarTroco(List.of(pagamento("DINHEIRO", "40")), new BigDecimal("100"));
        assertEquals(new BigDecimal("40.00"), result.get(0).pagamento().getValor_pago());
        assertEquals(0, result.get(0).troco().signum());
    }
}
