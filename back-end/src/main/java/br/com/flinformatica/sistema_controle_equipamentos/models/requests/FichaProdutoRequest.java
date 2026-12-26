package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;

public record FichaProdutoRequest(
        @NotNull @Valid DetalhesProduto detalhes,
        @Size(max=2000) String complemento,
        @NotNull List<String> codigosAdicionais,
        String ncm,
        @Valid Edicao edicao) {

    public record Edicao(
            @NotBlank @Size(max=120) String nome,
            @NotBlank @Size(max=20) String unidade,
            @NotNull @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal valorVenda,
            @NotNull @Digits(integer=10,fraction=2) BigDecimal valorVendaOriginal,
            @NotNull @DecimalMin("0") @Digits(integer=9,fraction=3) BigDecimal estoqueMinimo,
            @NotNull @Digits(integer=9,fraction=3) BigDecimal estoqueAtual,
            @NotNull @Digits(integer=9,fraction=3) BigDecimal estoqueOriginal,
            @NotNull Boolean ativo,
            @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal valorCusto) {}
}
