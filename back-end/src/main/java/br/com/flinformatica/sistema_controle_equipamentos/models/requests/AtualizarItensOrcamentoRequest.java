package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;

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
public class AtualizarItensOrcamentoRequest {

	private int id_orcamento;
	@JsonFormat(pattern = "dd/MM/yyyy")
	private LocalDate validade_em;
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
	private String status;
	private String observacoes;
	private List<OrcamentoItemRequest> itens;
}

