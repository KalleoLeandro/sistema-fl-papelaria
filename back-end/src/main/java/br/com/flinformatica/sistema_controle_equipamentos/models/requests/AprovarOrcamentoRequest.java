package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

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
public class AprovarOrcamentoRequest {

	private int id_orcamento;
	private String forma_pagamento;
	private String observacoes;
	private List<PagamentoVendaRequest> pagamentos;
}

