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
public class LoginAtualizacaoResponse {	
	private int id;
	private String nome;
	private String login;	
	private String perfil;
 private Integer id_empresa;
 public LoginAtualizacaoResponse(int id,String nome,String login,String perfil){this.id=id;this.nome=nome;this.login=login;this.perfil=perfil;}
}

