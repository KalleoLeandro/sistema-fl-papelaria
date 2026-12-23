package br.com.flinformatica.sistema_controle_equipamentos.models.requests;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;

import java.math.BigDecimal;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CadastrarProdutoRequest {

	private String codigo;
    private java.util.List<String> codigosAdicionais;
	private String ncm;
    @jakarta.validation.Valid private DetalhesProduto detalhes;
	private String nome;
	private String descricao;
	private String unidade_medida;
	private BigDecimal valor_venda;
	private BigDecimal estoque_atual;
	private BigDecimal estoque_minimo;
	private Boolean ativo;
}

