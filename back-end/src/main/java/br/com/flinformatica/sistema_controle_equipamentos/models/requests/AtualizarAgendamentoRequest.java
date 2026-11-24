package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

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
public class AtualizarAgendamentoRequest {

	private int id;
	private String titulo;
	private String tipo_tarefa;
	private LocalDateTime data_agendamento;
	private LocalDateTime data_fim;
	private String fuso_horario;
	private Boolean dia_inteiro;
	private String local_evento;
	private String cor_google;
	private String detalhes;
	private boolean concluido;
}

