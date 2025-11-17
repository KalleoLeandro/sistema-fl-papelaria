package br.com.flinformatica.sistema_controle_equipamentos.models.dto;

import java.time.LocalDateTime;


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
public class CadastroHistoricoAlteracaoDTO {
	
	private String tabela;
	private int id_tabela;
    private String nome_usuario;
    private String tipo_alteracao;    
    private LocalDateTime data_alteracao; 
    

}
