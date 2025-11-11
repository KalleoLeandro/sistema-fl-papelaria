package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoManutencao;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.HistoricoManutencaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HistoricoManutencaoServiceImpl implements HistoricoManutencaoService {

	private final HistoricoManutencaoRepository repository;

	public void cadastrar(CadastrarHistoricoManutencao request) {
		repository.cadastrarManutencao(request);
	}

	@Override
	public Map<String, Object> listarPorPagina(int limit, int page, int id) {
		return repository.listarPorPagina(limit, page, id);
	}

	@Override
	public HistoricoManutencaoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	public void atualizar(AtualizarHistoricoManutencao request) {
		repository.atualizar(request);
	}

	@Override
	public void excluir(int id) {
		repository.excluir(id);

	}

}
