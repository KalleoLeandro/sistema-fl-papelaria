package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class CadastrarAvulsoRequest {

	private String nome_cliente;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
	private LocalDateTime data_inicio;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
    private LocalDateTime data_fim;
	private String tipo_pessoa;
    private String cpf_cnpj;
    private String ie;
    private String razao_social;
    private String tipo_atendimento;
    private int status_atendimento = 1;
    private String executores;
    private String descricao;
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
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String forma_pagamento;
    private int deslocamento;
    private double valor_deslocamento;
    private double total;
    private String observacoes;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<PagamentoVendaRequest> pagamentos;

	public CadastrarAvulsoRequest(String nomeCliente, LocalDateTime inicio, LocalDateTime fim, String tipoPessoa,
			String cpfCnpj, String ie, String razaoSocial, String tipoAtendimento, String executores,
			String descricao, String cep, String endereco, int numero, String complemento, String bairro,
			String cidade, String uf, String telefone, String celular, String email, String contato,
			String formaPagamento, int deslocamento, double valorDeslocamento, double total,
			String observacoes, List<PagamentoVendaRequest> pagamentos) {
		this(nomeCliente, inicio, fim, tipoPessoa, cpfCnpj, ie, razaoSocial, tipoAtendimento, 1, executores,
				descricao, cep, endereco, numero, complemento, bairro, cidade, uf, telefone, celular, email,
				contato, formaPagamento, deslocamento, valorDeslocamento, total, observacoes, pagamentos, "MEDIA", null, null, null, null, null);
	}
 private String prioridade;
 @Size(max = 120)
 private String titulo;
    private String laudo_tecnico;
    private String solucao_problema;
    private String observacoes_cliente;
    private Integer codigo_cliente;
}
