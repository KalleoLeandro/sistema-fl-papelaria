package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AtualizarServicoRequest {

	@jakarta.validation.constraints.Positive
    private int codigo;
	private String nome;
	private String descricao;
	private BigDecimal valor_padrao;
	private Boolean ativo;
}

