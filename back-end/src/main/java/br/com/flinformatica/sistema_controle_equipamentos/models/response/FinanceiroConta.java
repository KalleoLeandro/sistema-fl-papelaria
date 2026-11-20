package br.com.flinformatica.sistema_controle_equipamentos.models.response;
@lombok.Data
public class FinanceiroConta {
 private Integer id_compra;
 private boolean servicos_os_recebiveis;
    private String origem_tipo;
    private Integer origem_id;
    private String tipo;
    private String descricao;
    private String entidade_nome;
    private Integer id_fornecedor;
    private String categoria;
    private java.time.LocalDate competencia;
    private java.time.LocalDate vencimento;
    private java.math.BigDecimal valor;
    private java.math.BigDecimal valor_bruto;
    private java.math.BigDecimal desconto;
    private boolean cancelado;
    private Integer id_os;
    private java.math.BigDecimal valor_baixado;
    private java.math.BigDecimal saldo;
    private String situacao;
}
