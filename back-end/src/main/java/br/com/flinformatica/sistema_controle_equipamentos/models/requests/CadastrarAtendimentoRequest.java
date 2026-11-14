package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.time.LocalDateTime;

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
public class CadastrarAtendimentoRequest {
	
	private int id_empresa;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
	private LocalDateTime data_inicio;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
    private LocalDateTime data_fim;
    private String solicitante;
    private String tipo_atendimento;
    private int status_atendimento = 1;
    private String executores;
    private String descricao;
    private double valor_servico;
    private String observacoes;

	public CadastrarAtendimentoRequest(int idEmpresa, LocalDateTime inicio, LocalDateTime fim, String solicitante,
			String tipoAtendimento, String executores, String descricao, double valorServico, String observacoes) {
		this(idEmpresa, inicio, fim, solicitante, tipoAtendimento, 1, executores, descricao, valorServico, observacoes);
	}
}

