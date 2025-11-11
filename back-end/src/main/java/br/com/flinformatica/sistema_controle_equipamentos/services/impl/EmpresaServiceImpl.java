package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmpresaServiceImpl implements EmpresaService {
	
	private final EmpresaRepository repository;
	
	
	@Override
	public void cadastrar(CadastrarEmpresaRequest request) {
		repository.cadastrarEmpresa(request);		
	}


	@Override
	public Map<String, Object> listarPorPagina(int limit, int page) {		
		return repository.listarPorPagina(limit, page);
	}


	@Override
	public void atualizar(AtualizarEmpresaRequest request) {		
		repository.atualizar(request);
	}


	@Override
	public EmpresaResponse buscarPorId(int id) {		
		return repository.buscarPorId(id);
	}


	@Override
	public void salvarInfraestrutura(String texto, int id) {
		repository.salvarInfraEstrutura(texto, id);		
	}


	@Override
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {		
		return repository.listarPorPaginaENome(limit, page, nome);
	}


	@Override
	public void excluir(int id) {
		repository.excluir(id);		
	}

}
