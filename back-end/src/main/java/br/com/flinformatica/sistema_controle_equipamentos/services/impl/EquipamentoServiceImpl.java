package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEquipamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EquipamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EquipamentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.EquipamentoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EquipamentoServiceImpl implements EquipamentoService{
	
	private final EquipamentoRepository equipamentoRepository;
	
	@Override	
	public void cadastrar(CadastrarEquipamentoRequest request) {
		equipamentoRepository.cadastrarEquipamento(request);		
	}

	@Override
	public Map<String, Object> listarPorPagina(int limit, int page, int id_empresa) {		
		return equipamentoRepository.listarPorPagina(limit, page, id_empresa);
	}

	@Override
	public EquipamentoResponse buscarPorId(int id) {		
		return equipamentoRepository.buscarPorId(id);
	}

	@Override
	public void atualizar(AtualizarEquipamentoRequest request) {		
		equipamentoRepository.atualizar(request);
	}

	@Override
	public void excluir(int id) {
		equipamentoRepository.excluir(id);
	}

}
