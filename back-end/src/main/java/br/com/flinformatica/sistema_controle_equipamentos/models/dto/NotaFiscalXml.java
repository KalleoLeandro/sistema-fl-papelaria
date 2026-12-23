package br.com.flinformatica.sistema_controle_equipamentos.models.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record NotaFiscalXml(String chave, String numero, String serie, LocalDate emissao,
        Pessoa fornecedor, List<Item> itens, List<Parcela> parcelas,
        BigDecimal subtotal, BigDecimal desconto, BigDecimal frete, BigDecimal outrasDespesas, BigDecimal total) {

    public record Pessoa(String tipo, String documento, String nome, String fantasia, String inscricaoEstadual,
            String inscricaoMunicipal, String email, Endereco endereco) {}

    public record Endereco(String cep, String logradouro, String numero, String complemento, String bairro,
            String cidade, String uf, String telefone) {}

    public record Item(int linha, String codigo, String codigoBarras, String ncm, String cest, String nome, String unidade, BigDecimal quantidade,
            BigDecimal unitario, BigDecimal total) {}

    public record Parcela(String numero, LocalDate vencimento, BigDecimal valor) {}
}
