package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
	@Transactional
	public void cadastrar(CadastrarEmpresaRequest request) {
		repository.cadastrarEmpresa(request);		
	}


	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {		
		return repository.listarPorPagina(limit, page);
	}


	@Override
	@Transactional
	public void atualizar(AtualizarEmpresaRequest request) {		
		repository.atualizar(request);
	}


	@Override
	@Transactional
	public EmpresaResponse buscarPorId(int id) {		
		return repository.buscarPorId(id);
	}


	@Override
	@Transactional
	public void salvarInfraestrutura(String texto, int id) {
		repository.salvarInfraEstrutura(texto, id);		
	}


	@Override
	@Transactional
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {		
		return repository.listarPorPaginaENome(limit, page, nome);
	}


	@Override
	@Transactional
	public void excluir(int id) {
		repository.excluir(id);		
	}

}
