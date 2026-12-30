package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class AvulsoResponse {	
	private int id;
    private Integer id_chamado;
    @com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
    private String titulo_chamado;
    private Integer id_empresa;
    private Integer codigo_cliente;
    private String prioridade;
	private String nome_cliente;	
	private LocalDateTime data_entrada;
	private LocalDateTime data_inicio;	
    private LocalDateTime data_fim;
    private LocalDateTime prazo_previsto;
    private LocalDateTime tma_finalizado_em;
    private Long tma_segundos;
    private String motivo_bloqueio;
	private String tipo_pessoa;
    private String cpf_cnpj;
    private String ie;
    private String razao_social;
    private String tipo_atendimento;
    private String executores;    
    private String descricao;
    private String observacoes;
    private String cep;
    private String endereco;
    private int numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
    private String telefone;
    private String celular;
    private String email;
    private String contato;
    private String forma_pagamento;
    private int status_atendimento;
    private String motivo_cancelamento;
    private int deslocamento;
    private double valor_deslocamento;
    private double total;
    private java.math.BigDecimal desconto_recebimento;
    private String observacoes_recebimento;
    private List<PagamentoResponse> pagamentos;
    private String laudo_tecnico;
    private String solucao_problema;
    private String observacoes_cliente;
}
