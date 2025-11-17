package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.time.LocalDateTime;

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
public class AvulsoResponse {	
	private int id;
	private String nome_cliente;	
	private LocalDateTime data_inicio;	
    private LocalDateTime data_fim;
	private String tipo_pessoa;
    private String cpf_cnpj;
    private String executor;
    private String descricao;
    private double valor_servico;
}
