package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.math.BigDecimal;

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
public class OrcamentoItemRequest {

	private String tipo_item;
	private Integer id_produto;
	private Integer codigo_servico;
	private String descricao;
	private BigDecimal quantidade;
	private BigDecimal valor_unitario;
	private BigDecimal percentual_desconto;
	private BigDecimal valor_desconto;
	private Integer ordem;
	private Boolean desconto_definido;

	public OrcamentoItemRequest(String tipoItem, Integer produto, Integer servico, String descricao,
			BigDecimal quantidade, BigDecimal valorUnitario, BigDecimal percentual, BigDecimal desconto, Integer ordem) {
		this(tipoItem, produto, servico, descricao, quantidade, valorUnitario, percentual, desconto, ordem, null);
	}
}

