package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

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
public class CriarOrcamentoRequest {

	private String origem_tipo;
	private Integer origem_id;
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
	private String observacoes;
}
