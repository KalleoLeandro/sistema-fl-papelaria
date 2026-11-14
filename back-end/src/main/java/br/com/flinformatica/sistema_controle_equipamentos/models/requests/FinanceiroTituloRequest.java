package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import java.time.LocalDate;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
@lombok.Data
public class FinanceiroTituloRequest {
 @NotBlank @Pattern(regexp="PAGAR|RECEBER") private String tipo;
 @NotBlank @Size(max=255) private String descricao;
 @Size(max=120) private String entidade_nome;
 private Integer id_fornecedor;
 @NotBlank @Size(max=40) private String categoria;
 @NotNull private LocalDate competencia;
 @NotNull private LocalDate vencimento;
 @NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) private BigDecimal valor;
 @Size(max=2000) private String observacoes;
}
