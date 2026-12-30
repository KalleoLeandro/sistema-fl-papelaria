package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.AgendaEventoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.ContratoCalendarioDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.DashboardRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.DashboardService;
import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarSync;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService{

	private static final int MAXIMO_DIAS_POR_DIA = 62;
	private static final int MAXIMO_ANOS = 10;

	private final DashboardRepository repository;
	private final GoogleCalendarSync googleCalendar;
	private final LoginRepository loginRepository;
	
	/**
	 * Executa o metodo retornarLucrosMes.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarLucrosMes() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("lucro", repository.retornarLucrosDoMes());
		return map;
	}

	/**
	 * Executa o metodo retornarLucrosAno.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarLucrosAno() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("lucro", repository.retornarLucrosDoAno());
		return map;
	}

	/**
	 * Executa o metodo retornarContratosEncerrando.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarContratosEncerrando() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarContratosAcabando());
		return map;
	}

	/**
	 * Executa o metodo retornarTotalChamadosCancelados.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarTotalChamadosCancelados() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalCancelados());
		return map;
	}

	/**
	 * Executa o metodo retornarTotalChamadosMes.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarTotalChamadosMes() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosMesPorExecutor(resolveExecutorNome()));
		return map;
	}

	/**
	 * Executa o metodo retornarTotalChamadosAtrasados.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarTotalChamadosAtrasados() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosAtrasadosPorExecutor(resolveExecutorNome()));
		return map;
	}

	/**
	 * Executa o metodo retornarTotalChamadosAtendidosPorMim.
	 * @return resultado da operacao.
	 */
	@Override
	public Map<String, Object> retornarTotalChamadosAtendidosPorMim() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosFinalizadosPorExecutor(resolveExecutorNome()));
		return map;
	}

	/**
	 * Executa o metodo retornarTotalLucrosPorMes.
	 * @return resultado da operacao.
	 */
	@Override
	public List<LucroDTO> retornarTotalLucrosPorMes() {
		if (isAdmin()) {
			return repository.retornarTotalPorMes();
		}

		return retornarChamadosPorMesDoUsuario();
	}

	@Override
	public List<LucroDTO> retornarChamadosPorMesDoUsuario() {
		return repository.retornarTotalChamadosPorMesPorExecutor(resolveExecutorNome());
	}

	/**
	 * Executa o metodo retornarQuantidadeAtendimentosPorTipo.
	 * @return resultado da operacao.
	 */
	@Override
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentosPorTipo() {
		if (isAdmin()) {
			return repository.retornarQuantidadeAtendimentoPorTipo();
		}

		return retornarAtendimentosPorTipoDoUsuario();
	}

	@Override
	public List<TipoAtendimentoDTO> retornarAtendimentosPorTipoDoUsuario() {
		return repository.retornarQuantidadeAtendimentoPorTipoPorExecutor(resolveExecutorNome());
	}

	/**
	 * Executa o metodo retornarTotalVendasPorMes.
	 * @return resultado da operacao.
	 */
	@Override
	public List<LucroDTO> retornarTotalVendasPorMes() {
		return repository.retornarTotalVendasPorMes();
	}

	@Override
	public List<LucroDTO> retornarFaturamentoPorPeriodo(LocalDate inicio, LocalDate fim) {
		if (fim.isBefore(inicio)) {
			throw new DefaultErrorException("A data final deve ser igual ou posterior a inicial.", HttpStatus.BAD_REQUEST);
		}
		if (!fim.isBefore(inicio.plusYears(MAXIMO_ANOS))) {
			throw new DefaultErrorException("Selecione um periodo de ate 10 anos.", HttpStatus.BAD_REQUEST);
		}

		boolean porDia = ChronoUnit.DAYS.between(inicio, fim) < MAXIMO_DIAS_POR_DIA;
		Map<String, Double> valores = new HashMap<>();
		repository.retornarReceitasPorPeriodo(inicio, fim, porDia)
				.forEach(item -> valores.put(item.getMes(), item.getValor()));

		// Dias e meses sem movimento aparecem zerados para nao distorcer o grafico.
		List<LucroDTO> serie = new ArrayList<>();
		if (porDia) {
			for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
				serie.add(new LucroDTO(dia.toString(), valores.getOrDefault(dia.toString(), 0.0)));
			}
		} else {
			for (YearMonth mes = YearMonth.from(inicio); !mes.isAfter(YearMonth.from(fim)); mes = mes.plusMonths(1)) {
				serie.add(new LucroDTO(mes.toString(), valores.getOrDefault(mes.toString(), 0.0)));
			}
		}
		return serie;
	}

	/**
	 * Executa o metodo retornarContratosCalendario.
	 * @return resultado da operacao.
	 */
	@Override
	public List<ContratoCalendarioDTO> retornarContratosCalendario() {
		return repository.retornarContratosCalendario();
	}

	/**
	 * Executa o metodo retornarAgendaEventos.
	 * @return resultado da operacao.
	 */
	@Override
	public List<AgendaEventoDTO> retornarAgendaEventos() {
		googleCalendar.consultar();
		return repository.retornarAgendaEventos();
	}

	/**
	 * Executa o metodo isAdmin.
	 * @return resultado da operacao.
	 */
	private boolean isAdmin() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication != null
				&& authentication.getAuthorities().stream()
						.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
	}

	/**
	 * Executa o metodo resolveExecutorNome.
	 * @return resultado da operacao.
	 */
	private String resolveExecutorNome() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof String principal) || principal.isBlank()) {
			return "";
		}

		try {
			return loginRepository.buscarPorLogin(principal).getNome();
		} catch (Exception exception) {
			return principal;
		}
	}
}

