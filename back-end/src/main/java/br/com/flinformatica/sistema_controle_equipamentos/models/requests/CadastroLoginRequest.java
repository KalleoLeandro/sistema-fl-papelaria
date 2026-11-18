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
public class CadastroLoginRequest {
	
	private String nome;
	private String login;
	private String senha;
	private String perfil;

 private Integer id_empresa;
 public CadastroLoginRequest(String nome,String login,String senha,String perfil){this.nome=nome;this.login=login;this.senha=senha;this.perfil=perfil;}
}

