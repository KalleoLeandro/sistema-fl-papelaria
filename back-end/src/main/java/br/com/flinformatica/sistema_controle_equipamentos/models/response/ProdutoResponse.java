package br.com.flinformatica.sistema_controle_equipamentos.models.response;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;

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
public class ProdutoResponse {

	private int id;
	private String codigo;
	private String ncm;
    private DetalhesProduto detalhes;
	private java.util.List<String> codigosAdicionais;
	private String nome;
	private String descricao;
	private String unidade_medida;
	private BigDecimal valor_venda;
	/** Preenchido somente na consulta de um produto. */
	private BigDecimal valor_custo;
	private BigDecimal estoque_atual;
	private BigDecimal estoque_minimo;
	private boolean ativo;
	private String imagem_exibicao_id;
	private LocalDateTime criado_em;
	private LocalDateTime atualizado_em;
}

