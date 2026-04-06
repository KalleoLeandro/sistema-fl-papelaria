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
public class ImagemResponse {

	private String id;
	private String entityType;
	private Integer entityId;
	private String categoria;
	private String nomeArquivo;
	private String contentType;
	private Long tamanhoBytes;
	private Boolean principal;
	private LocalDateTime criadoEm;
}
