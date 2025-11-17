package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AvulsoServiceImpl implements AvulsoService {

	private final AvulsoRepository repository;

	@Override
	@Transactional
	public void cadastrar(CadastrarAvulsoRequest request, String token) {
		repository.cadastrar(request);
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {
		return repository.listarPorPagina(limit, page);
	}

	@Override
	@Transactional
	public AvulsoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarAvulsoRequest request, String token) {
		repository.atualizar(request);		
	}

	@Override
	@Transactional
	public void excluir(int id, String token) {
		repository.excluir(id);		
	}

	@Override
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa) {
		return repository.listarPorAtributoEPagina(limit, page, pesquisa);		
	}

}
