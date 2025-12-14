package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAlteracoesRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AvulsoServiceImpl implements AvulsoService {

	private final AvulsoRepository repository;
	private final GeralUtils geralUtils;
	private final HistoricoAlteracoesRepository historicoRepository;

	@Override
	@Transactional
	public void cadastrar(CadastrarAvulsoRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			int id = repository.cadastrar(request);;			
			cadastro = geralUtils.retornaObjeto(token, "avulsos", "cadastro");		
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
	public AvulsoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarAvulsoRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {			
			repository.atualizar(request);		
			cadastro = geralUtils.retornaObjeto(token, "avulsos", "atualização");		
			cadastro.setId_tabela(request.getId());
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);
	}

	@Override
	@Transactional
	public void excluir(int id, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			repository.excluir(id);
			cadastro = geralUtils.retornaObjeto(token, "atendimentos", "exclusão");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);				
	}

	@Override
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa) {
		return repository.listarPorAtributoEPagina(limit, page, pesquisa);		
	}

	@Override
	public void alterarStatus(int id, int status, String motivo_cancelamento, String token) {		
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			if(status > 4) {
				throw new DefaultErrorException("Status inválido", HttpStatus.BAD_REQUEST);
			}
			repository.alterarStatus(id, status, motivo_cancelamento);			
			cadastro = geralUtils.retornaObjeto(token, "avulsos", "alteração-status");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);	
		
	}

}
