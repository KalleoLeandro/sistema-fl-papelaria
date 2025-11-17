package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAlteracoesRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmpresaServiceImpl implements EmpresaService {
	
	private final EmpresaRepository repository;
	private final GeralUtils geralUtils;
	private final HistoricoAlteracoesRepository historicoRepository;
	
	
	@Override
	@Transactional
	public void cadastrar(CadastrarEmpresaRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			int id = repository.cadastrar(request);		
			cadastro = geralUtils.retornaObjeto(token, "empresas", "cadastro");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);				
	}


	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {		
		return repository.listarPorPagina(limit, page);
	}


	@Override
	@Transactional
	public void atualizar(AtualizarEmpresaRequest request, String token) {		
		CadastroHistoricoAlteracaoDTO cadastro;
		try {			
			repository.atualizar(request);		
			cadastro = geralUtils.retornaObjeto(token, "empresas", "atualização");		
			cadastro.setId_tabela(request.getId());
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);
	}


	@Override
	@Transactional
	public EmpresaResponse buscarPorId(int id) {		
		return repository.buscarPorId(id);
	}


	@Override
	@Transactional
	public void salvarInfraestrutura(String texto, int id, String token) {
		repository.salvarInfraEstrutura(texto, id);		
	}


	@Override
	@Transactional
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {		
		return repository.listarPorPaginaENome(limit, page, nome);
	}


	@Override
	@Transactional
	public void excluir(int id, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			repository.excluir(id);
			cadastro = geralUtils.retornaObjeto(token, "empresas", "exclusão");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);				
	}
}
