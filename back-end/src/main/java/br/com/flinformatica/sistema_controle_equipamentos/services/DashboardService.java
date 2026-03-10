package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;

public interface DashboardService {

	public Map<String, Object> retornarLucrosMes();	
	public Map<String, Object> retornarLucrosAno();
	public Map<String, Object> retornarContratosEncerrando();
	public Map<String, Object> retornarTotalChamadosCancelados();
	public Map<String, Object> retornarTotalChamadosMes();
	public Map<String, Object> retornarTotalChamadosAtrasados();
	public Map<String, Object> retornarTotalChamadosAtendidosPorMim();
	
	public List<LucroDTO> retornarTotalLucrosPorMes();
	
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentosPorTipo();
	
	
	
}
