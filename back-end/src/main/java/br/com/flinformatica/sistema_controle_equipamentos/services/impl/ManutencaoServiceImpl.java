package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAlteracoesRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ManutencaoService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ManutencaoServiceImpl implements ManutencaoService {

	private final ManutencaoRepository repository;
	private final GeralUtils geralUtils;
	private final HistoricoAlteracoesRepository historicoRepository; 

	public void cadastrar(CadastrarManutencaoRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			int id = repository.cadastrar(request);		
			cadastro = geralUtils.retornaObjeto(token, "manutencao", "cadastro");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);		
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page, int id) {
		return repository.listarPorPagina(limit, page, id);
	}

	@Override
	@Transactional
	public ManutencaoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarManutencaoRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {			
			repository.atualizar(request);		
			cadastro = geralUtils.retornaObjeto(token, "manutencao", "atualização");		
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
			cadastro = geralUtils.retornaObjeto(token, "manutencao", "exclusão");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);

	}

	@Override
	public void alterarStatus(int id, int status, String motivo_cancelamento, String token) {		
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			if(status > 4) {
				throw new DefaultErrorException("Status inválido", HttpStatus.BAD_REQUEST);
			}
			repository.alterarStatus(id, status, motivo_cancelamento);			
			cadastro = geralUtils.retornaObjeto(token, "manutencao", "alteração-status");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);	
	}

}
