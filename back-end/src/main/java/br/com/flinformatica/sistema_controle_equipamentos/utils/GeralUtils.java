package br.com.flinformatica.sistema_controle_equipamentos.utils;


import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.Date;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.caelum.stella.validation.CPFValidator;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GeralUtils {
	
	private final JwtUtils jwtUtils;

	public boolean isCpfInvalido(String args) {
		CPFValidator cpfValidator = new CPFValidator();
		try {
			cpfValidator.assertValid(args);
			return false;
		} catch (Exception e) {
			return true;
		}
	}

	public String converterData(Date data) {
		try {
			String formatoDeDestino = "dd/MM/yyyy";
			SimpleDateFormat sdfDestino = new SimpleDateFormat(formatoDeDestino);
			String dataFormatada = sdfDestino.format(data);
			return dataFormatada;
		} catch (Exception e) {
			return "";
		}
	}

	public String converterDataPorTexto(String data) {
		try {
			String[] dataParcial = data.split("-");
			return dataParcial[2] + "-" + dataParcial[1] + "-" + dataParcial[0];
		} catch (Exception e) {
			return "";
		}
	}
	
	public String convertToJson(Object obj) {
	    try {
	        return new ObjectMapper().writeValueAsString(obj);
	    } catch (Exception e) {
	        throw new RuntimeException("Erro ao converter objeto para JSON", e);
	    }
	}

	public CadastroHistoricoAlteracaoDTO retornaObjeto(String token, String tabela, String tipoAlteracao) throws Exception {
		CadastroHistoricoAlteracaoDTO dto = new CadastroHistoricoAlteracaoDTO();
		dto.setNome_usuario(jwtUtils.getLoginFromToken(token));			
		dto.setData_alteracao(LocalDateTime.now());
		dto.setTabela(tabela);
		dto.setTipo_alteracao(tipoAlteracao);		
		return dto;
	}
}
