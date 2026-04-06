package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificacaoResponse {

	private String id;
	private String titulo;
	private String mensagem;
	private String tipo_registro;
	private Long registro_id;
	private Integer usuario_origem_id;
	private String usuario_origem_nome;
	private boolean lida;
	private LocalDateTime criado_em;
	private LocalDateTime lida_em;
}
