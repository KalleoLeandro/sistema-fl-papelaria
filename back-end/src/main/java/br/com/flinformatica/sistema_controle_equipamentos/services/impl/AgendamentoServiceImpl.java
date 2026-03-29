package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAgendamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AgendamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AgendamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AgendamentoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AgendamentoServiceImpl implements AgendamentoService {

	private final AgendamentoRepository repository;

	@Override
	@Transactional
	public void cadastrar(CadastrarAgendamentoRequest request) {
		repository.cadastrar(request);
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {
		return repository.listarPorPagina(limit, page);
	}

	@Override
	@Transactional
	public AgendamentoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarAgendamentoRequest request) {
		repository.buscarPorId(request.getId());
		repository.atualizar(request);
	}

	@Override
	@Transactional
	public void excluir(int id) {
		repository.buscarPorId(id);
		repository.excluir(id);
	}
}

