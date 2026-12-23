package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarServicoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ServicoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ServicoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ServicoServiceImpl implements ServicoService {

	private final ServicoRepository repository;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	@Override
	@Transactional
	public void cadastrar(CadastrarServicoRequest request) {
		repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual());
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> listarPorPagina(int limit, int page, String pesquisa) {
		return repository.listarPorPagina(limit, page, pesquisa);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ServicoResponse> listarAtivos() {
		return repository.listarAtivos();
	}

	@Override
	@Transactional(readOnly = true)
	public ServicoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarServicoRequest request) {
		repository.buscarPorId(request.getId());
		repository.atualizar(request);
		notificacaoService.notificarAlteracao("SERVICO", request.getId(), "atualizou");
	}

	@Override
	@Transactional
	public void excluir(int id) {
		repository.buscarPorId(id);
		repository.excluir(id);
	}
}

