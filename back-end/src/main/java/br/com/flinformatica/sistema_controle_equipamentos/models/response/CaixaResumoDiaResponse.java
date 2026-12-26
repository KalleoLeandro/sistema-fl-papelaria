package br.com.flinformatica.sistema_controle_equipamentos.models.response;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CaixaResumoDiaResponse {

	private LocalDate data_referencia;
    private boolean fechado;
    private List<LocalDate> pendentes;
	private List<CaixaResumoPagamentoResponse> resumo;
	private List<CaixaFechamentoResponse> fechamentos;
}
