package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import java.time.LocalDate;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
@lombok.Data
public class FinanceiroBaixaRequest {
 @NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) private BigDecimal valor;
 @NotNull private LocalDate data_pagamento;
 @NotBlank @Pattern(regexp="PIX|BOLETO|CARTAO_CREDITO|CARTAO_DEBITO|DINHEIRO|TRANSFERENCIA") private String forma_pagamento;
 @Size(max=1000) private String observacoes;
}
