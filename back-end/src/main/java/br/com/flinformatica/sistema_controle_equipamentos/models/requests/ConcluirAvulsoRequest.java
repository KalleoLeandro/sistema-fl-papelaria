package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class ConcluirAvulsoRequest {
    @NotNull @DecimalMin("0.00")
    private BigDecimal total_esperado;
    @NotNull @DecimalMin("0.00")
    private BigDecimal desconto = BigDecimal.ZERO;
    @Size(max = 2000)
    private String observacoes;
    @NotNull @Size(max = 20)
    private List<PagamentoVendaRequest> pagamentos;
}
