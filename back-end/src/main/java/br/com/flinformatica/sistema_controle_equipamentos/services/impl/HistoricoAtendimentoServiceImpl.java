package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarHistoricoAtendimento;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoAtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAtendimentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.HistoricoAtendimentoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HistoricoAtendimentoServiceImpl implements HistoricoAtendimentoService{
	
	private final HistoricoAtendimentoRepository repository;
	
	@Override
	public void cadastrar(CadastrarHistoricoAtendimento request) {
		repository.cadastrarAtendimento(request);
	}

	@Override
	public Map<String, Object> listarPorPagina(int limit, int page, int id) {		
		return repository.listarPorPagina(limit, page, id);
	}

	@Override
	public HistoricoAtendimentoResponse buscarPorId(int id) {		
		return repository.buscarPorId(id);
	}

	@Override
	public void atualizar(AtualizarHistoricoAtendimento request) {		
		repository.atualizar(request);
	}

	@Override
	public void excluir(int id) {		
		repository.excluir(id);
	}

}
