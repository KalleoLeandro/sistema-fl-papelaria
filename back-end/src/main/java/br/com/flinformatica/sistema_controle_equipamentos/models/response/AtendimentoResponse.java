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
public class AtendimentoResponse {
	
	private int id;
    private Integer id_os;
	private int id_empresa;
	private LocalDateTime data_inicio;
	private LocalDateTime data_fim;
	private String solicitante;
	private String tipo_atendimento;
	private String executores;	
	private String descricao;
	private double valor_servico;
	private String observacoes;
	private int status_atendimento;
	private String motivo_cancelamento;

}

