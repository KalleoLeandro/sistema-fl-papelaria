package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class EmpresaResponse {	
	
	private int id;
	private String nome;
	private String cnpj;
	private String inscricao;
	private String infraestrutura;

}
