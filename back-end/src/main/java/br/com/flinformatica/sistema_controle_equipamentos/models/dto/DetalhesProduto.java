package br.com.flinformatica.sistema_controle_equipamentos.models.dto;

import java.util.StringJoiner;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DetalhesProduto(
        @Size(max=100) String categoria,
        @Size(max=100) String marca,
        @Size(max=200) String fornecedorPrincipal,
        @Size(max=60) String codigoRef,
        @Pattern(regexp="[0-9]{6,7}") String cest) {

    public static final DetalhesProduto VAZIO = new DetalhesProduto(null, null, null, null, null);

    public DetalhesProduto {
        categoria = limpar(categoria);
        marca = limpar(marca);
        fornecedorPrincipal = limpar(fornecedorPrincipal);
        codigoRef = limpar(codigoRef);
        cest = limpar(cest);
    }

    private static String limpar(String campo) {
        return campo == null || campo.isBlank() ? null : campo.strip();
    }

    public DetalhesProduto comFornecedorPadrao(String fornecedor) {
        return fornecedorPrincipal == null
                ? new DetalhesProduto(categoria, marca, fornecedor, codigoRef, cest) : this;
    }

    public String descricao(String complemento) {
        var linhas = new StringJoiner("\n");
        if (categoria != null) linhas.add("Categoria: " + categoria);
        if (marca != null) linhas.add("Marca: " + marca);
        if (fornecedorPrincipal != null) linhas.add("Fornecedor Principal: " + fornecedorPrincipal);
        if (codigoRef != null) linhas.add("Código Ref.: " + codigoRef);
        if (cest != null) linhas.add("CEST: " + cest);
        String texto = limpar(complemento);
        if (texto != null && (texto.equals(linhas.toString()) || texto.startsWith(linhas + "\n"))) return texto;
        if (texto != null) linhas.add(texto);
        return linhas.length() == 0 ? null : linhas.toString();
    }
}
