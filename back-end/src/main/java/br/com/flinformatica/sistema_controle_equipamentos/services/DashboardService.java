package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;
import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;

public interface DashboardService {

	/**
	 * Executa o metodo retornarLucrosMes.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarLucrosMes();	
	/**
	 * Executa o metodo retornarLucrosAno.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarLucrosAno();
	/**
	 * Executa o metodo retornarContratosEncerrando.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarContratosEncerrando();
	/**
	 * Executa o metodo retornarTotalChamadosCancelados.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarTotalChamadosCancelados();
	/**
	 * Executa o metodo retornarTotalChamadosMes.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarTotalChamadosMes();
	/**
	 * Executa o metodo retornarTotalChamadosAtrasados.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarTotalChamadosAtrasados();
	/**
	 * Executa o metodo retornarTotalChamadosAtendidosPorMim.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> retornarTotalChamadosAtendidosPorMim();
	
	/**
	 * Executa o metodo retornarTotalLucrosPorMes.
	 * @return resultado da operacao.
	 */
	public List<LucroDTO> retornarTotalLucrosPorMes();

	List<LucroDTO> retornarChamadosPorMesDoUsuario();
	
	/**
	 * Executa o metodo retornarQuantidadeAtendimentosPorTipo.
	 * @return resultado da operacao.
	 */
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentosPorTipo();

	List<TipoAtendimentoDTO> retornarAtendimentosPorTipoDoUsuario();

	/**
	 * Executa o metodo retornarTotalVendasPorMes.
	 * @return resultado da operacao.
	 */
	public List<LucroDTO> retornarTotalVendasPorMes();

	/**
	 * Faturamento do intervalo, por dia ou por mes conforme a duracao.
	 */
	public List<LucroDTO> retornarFaturamentoPorPeriodo(java.time.LocalDate inicio, java.time.LocalDate fim);

	/**
	 * Executa o metodo retornarContratosCalendario.
	 * @return resultado da operacao.
	 */
	public List<ContratoCalendarioDTO> retornarContratosCalendario();

	/**
	 * Executa o metodo retornarAgendaEventos.
	 * @return resultado da operacao.
	 */
	public List<AgendaEventoDTO> retornarAgendaEventos();
	
	
	
}

