package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarManutencaoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ManutencaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ManutencaoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ManutencaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ManutencaoServiceImpl implements ManutencaoService {

	private final ManutencaoRepository repository;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void cadastrar(CadastrarManutencaoRequest request) {
		repository.cadastrar(request);
	}

	/**
	 * Executa o metodo listarPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page, int id) {
		return repository.listarPorPagina(limit, page, id);
	}

	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public ManutencaoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void atualizar(AtualizarManutencaoRequest request) {
		repository.atualizar(request);
	}

	/**
	 * Executa o metodo alterarStatus.
	 * @param id valor do parametro id.
	 * @param status valor do parametro status.
	 * @param motivo_cancelamento valor do parametro motivo_cancelamento.
	 */
	@Override
	@Transactional
	public void alterarStatus(int id, int status, String motivo_cancelamento) {
		if (status > 4) {
			throw new DefaultErrorException("Status invalido", HttpStatus.BAD_REQUEST);
		}
		repository.alterarStatus(id, status, motivo_cancelamento);
	}

	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	@Override
	@Transactional
	public void excluir(int id) {
		repository.excluir(id);
	}
}
