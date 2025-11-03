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
public class HistoricoAtendimentoResponse {
	
	private int id;
	private LocalDateTime data_inicio;
	private LocalDateTime data_fim;
	private String tipo_servico;
	private String descricao;

}
