package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PagamentoResponse {

	private int id;
	private String codigo;
	private Integer id_venda;
	private LocalDateTime data_pagamento;
	private String forma_pagamento;
	private BigDecimal valor_pago;
	private BigDecimal troco;
	private String observacoes;
	private LocalDateTime criado_em;
}

