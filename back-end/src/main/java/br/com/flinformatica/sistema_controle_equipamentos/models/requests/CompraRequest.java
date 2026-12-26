package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class CompraRequest {
 @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
 @Size(max=40) private String categoria;
 @Positive private Integer id_fornecedor;
 @NotNull @Pattern(regexp="MANUAL|PRODUTO|XML") private String origem="MANUAL";
 @NotNull private LocalDate data_compra;
 @NotNull private LocalDate vencimento;
 @Size(max=60) private String numero_documento;
 @Pattern(regexp="[0-9]{44}|[ ]*") private String chave_nfe;
 @NotBlank @Pattern(regexp="[0-9a-fA-F-]{36}") private String chave_operacao;
 @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal desconto=BigDecimal.ZERO;
 @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal frete=BigDecimal.ZERO;
 @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal outras_despesas=BigDecimal.ZERO;
 @Size(max=2000) private String observacoes;
 private boolean ja_pago;
 private LocalDate data_pagamento;
 @Pattern(regexp="PIX|BOLETO|CARTAO_CREDITO|CARTAO_DEBITO|DINHEIRO|TRANSFERENCIA") private String forma_pagamento;
 @NotEmpty @Size(max=200) private List<@NotNull @Valid Item> itens;
 @Data public static class Item {
  @Positive private Integer id_produto;
  @Size(max=40) private String codigo;
  @Pattern(regexp="(?:[0-9]{8})?",message="NCM deve conter oito dígitos") private String ncm;
    @jakarta.validation.Valid private DetalhesProduto detalhes;
  @Size(max=200) private List<@NotBlank @Size(max=40) String> codigosAdicionais;
  @NotBlank @Size(max=120) private String nome;
  @Size(max=2000) private String descricao;
  @NotBlank @Size(max=20) private String unidade_medida;
  @NotNull @DecimalMin("0.001") @Digits(integer=9,fraction=3) private BigDecimal quantidade;
  @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal valor_unitario;
  @DecimalMin("0") @Digits(integer=10,fraction=2) private BigDecimal valor_venda;
  @DecimalMin("0") @Digits(integer=9,fraction=3) private BigDecimal estoque_minimo;
 }
}
