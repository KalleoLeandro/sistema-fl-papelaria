package br.com.flinformatica.sistema_controle_equipamentos.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;

public final class PagamentosUtils {
    private PagamentosUtils() {}

    public record PagamentoLiquido(PagamentoVendaRequest pagamento, BigDecimal troco) {}

    public static List<PagamentoLiquido> descontarTroco(List<PagamentoVendaRequest> pagamentos, BigDecimal total) {
        if (pagamentos == null) return List.of();
        BigDecimal entregue = BigDecimal.ZERO;
        BigDecimal dinheiro = BigDecimal.ZERO;
        for (var p : pagamentos) {
            if (p == null || p.getValor_pago() == null || p.getValor_pago().signum() < 0
                    || p.getForma_pagamento() == null || p.getForma_pagamento().isBlank()) {
                throw new DefaultErrorException("Pagamento invalido.", HttpStatus.BAD_REQUEST);
            }
            var valor = p.getValor_pago().setScale(2, RoundingMode.HALF_UP);
            entregue = entregue.add(valor);
            if ("DINHEIRO".equalsIgnoreCase(p.getForma_pagamento().trim())) dinheiro = dinheiro.add(valor);
        }
        BigDecimal troco = entregue.subtract(total).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (troco.compareTo(dinheiro) > 0) {
            throw new DefaultErrorException("O excedente deve ser devolvido em dinheiro. Ajuste os pagamentos sem dinheiro.", HttpStatus.BAD_REQUEST);
        }
        List<PagamentoLiquido> result = new ArrayList<>();
        for (var p : pagamentos) {
            var valor = p.getValor_pago().setScale(2, RoundingMode.HALF_UP);
            var desconto = "DINHEIRO".equalsIgnoreCase(p.getForma_pagamento().trim()) ? troco.min(valor) : BigDecimal.ZERO;
            troco = troco.subtract(desconto);
            result.add(new PagamentoLiquido(new PagamentoVendaRequest(p.getData_pagamento(),
                    p.getForma_pagamento().trim().toUpperCase(java.util.Locale.ROOT), valor.subtract(desconto), p.getObservacoes()), desconto));
        }
        return result;
    }
}
