package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record HistoricoCaixaResponse(LocalDate dia, BigDecimal total, List<Venda> vendas) {
    public record Venda(int id, String codigo, LocalDateTime horario, String cliente,
                        String pagamento, BigDecimal valor, List<Item> itens) {}
    public record Item(String descricao, BigDecimal quantidade) {}
}
