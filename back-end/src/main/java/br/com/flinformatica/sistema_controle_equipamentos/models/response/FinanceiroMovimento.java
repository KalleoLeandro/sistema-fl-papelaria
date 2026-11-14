package br.com.flinformatica.sistema_controle_equipamentos.models.response;
@lombok.Data
public class FinanceiroMovimento {
    private String origem_tipo;
    private Integer origem_id;
    private String tipo;
    private String descricao;
    private String entidade_nome;
    private String categoria;
    private java.time.LocalDate data_movimento;
    private java.math.BigDecimal valor;
    private String forma_pagamento;
    private boolean legado;
    private Integer id_baixa;
}
