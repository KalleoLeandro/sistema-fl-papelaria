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
public class CadastrarManutencaoRequest {
	
	private int id_equipamento;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
	private LocalDateTime data_inicio;
	@JsonFormat(pattern = "dd/MM/yyyy HH:mm")
    private LocalDateTime data_fim;
	private String tipo_atendimento;
    private int status_atendimento = 1;
    private String tipo_servico;
	private String descricao;
	private String executores;
	private String observacoes;

	public CadastrarManutencaoRequest(int idEquipamento, LocalDateTime inicio, LocalDateTime fim,
			String tipoAtendimento, String tipoServico, String descricao, String executores, String observacoes) {
		this(idEquipamento, inicio, fim, tipoAtendimento, 1, tipoServico, descricao, executores, observacoes);
	}
}

