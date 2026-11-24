package br.com.flinformatica.sistema_controle_equipamentos.models.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgendaEventoDTO {

	private String tipo;
	private Integer referenciaId;
	private Integer empresaId;
	private String titulo;
	private String subtitulo;
	private LocalDateTime dataEvento;
	private LocalDateTime dataFim;
	private Boolean diaInteiro;
	private String corGoogle;
	private Boolean concluido;
}

