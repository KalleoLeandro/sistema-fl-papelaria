package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.dto.LucroDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.TipoAtendimentoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.DashboardRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.LoginRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.DashboardService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService{

	private final DashboardRepository repository;
	private final LoginRepository loginRepository;
	
	@Override
	public Map<String, Object> retornarLucrosMes() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("lucro", repository.retornarLucrosDoMes());
		return map;
	}

	@Override
	public Map<String, Object> retornarLucrosAno() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("lucro", repository.retornarLucrosDoAno());
		return map;
	}

	@Override
	public Map<String, Object> retornarContratosEncerrando() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarContratosAcabando());
		return map;
	}

	@Override
	public Map<String, Object> retornarTotalChamadosCancelados() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalCancelados());
		return map;
	}

	@Override
	public Map<String, Object> retornarTotalChamadosMes() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosMesPorExecutor(resolveExecutorNome()));
		return map;
	}

	@Override
	public Map<String, Object> retornarTotalChamadosAtrasados() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosAtrasadosPorExecutor(resolveExecutorNome()));
		return map;
	}

	@Override
	public Map<String, Object> retornarTotalChamadosAtendidosPorMim() {
		Map<String, Object> map = new HashMap<String, Object>();
		map.put("total", repository.retornarTotalChamadosFinalizadosPorExecutor(resolveExecutorNome()));
		return map;
	}

	@Override
	public List<LucroDTO> retornarTotalLucrosPorMes() {
		if (isAdmin()) {
			return repository.retornarTotalPorMes();
		}

		return repository.retornarTotalChamadosPorMesPorExecutor(resolveExecutorNome());
	}

	@Override
	public List<TipoAtendimentoDTO> retornarQuantidadeAtendimentosPorTipo() {
		if (isAdmin()) {
			return repository.retornarQuantidadeAtendimentoPorTipo();
		}

		return repository.retornarQuantidadeAtendimentoPorTipoPorExecutor(resolveExecutorNome());
	}

	private boolean isAdmin() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication != null
				&& authentication.getAuthorities().stream()
						.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
	}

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
