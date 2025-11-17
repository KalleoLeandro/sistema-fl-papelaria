package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.CadastroHistoricoAlteracaoDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EquipamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.HistoricoAlteracoesRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.EquipamentoService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.GeralUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EquipamentoServiceImpl implements EquipamentoService{
	
	private final EquipamentoRepository repository;
	private final GeralUtils geralUtils;
	private final HistoricoAlteracoesRepository historicoRepository;
	
	@Override
	@Transactional
	public void cadastrar(CadastrarEquipamentoRequest request, String token) {
		CadastroHistoricoAlteracaoDTO cadastro;
		try {
			int id = repository.cadastrar(request);		
			cadastro = geralUtils.retornaObjeto(token, "equipamentos", "cadastro");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);			
	}

	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page, int id_empresa) {		
		return repository.listarPorPagina(limit, page, id_empresa);
	}

	@Override
	@Transactional
	public EquipamentoResponse buscarPorId(int id) {		
		return repository.buscarPorId(id);
	}

	@Override
	@Transactional
	public void atualizar(AtualizarEquipamentoRequest request, String token) {		
		CadastroHistoricoAlteracaoDTO cadastro;
		try {			
			repository.atualizar(request);		
			cadastro = geralUtils.retornaObjeto(token, "equipamentos", "atualização");		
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
			cadastro = geralUtils.retornaObjeto(token, "equipamentos", "exclusão");		
			cadastro.setId_tabela(id);
		}
		catch (Exception e) {
			throw new DefaultErrorException(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
		}		
		historicoRepository.cadastrar(cadastro);
	}

}
