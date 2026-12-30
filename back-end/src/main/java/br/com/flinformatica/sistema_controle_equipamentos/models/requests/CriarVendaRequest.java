package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.math.BigDecimal;
import java.util.List;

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
public class CriarVendaRequest {

	private String origem_tipo;
	private Integer id_ordem_servico;
	private BigDecimal desconto_financeiro;
    private BigDecimal acrescimo_financeiro;
	private String cliente_nome;
	private String cliente_documento;
	private String cep;
	private String endereco;
	private Integer numero;
	private String complemento;
	private String bairro;
	private String cidade;
	private String uf;
	private String telefone;
	private String celular;
	private String email;
	private String contato;
	private String forma_pagamento;
	private String observacoes;
	private List<PagamentoVendaRequest> pagamentos;
	private List<OrcamentoItemRequest> itens;
}
