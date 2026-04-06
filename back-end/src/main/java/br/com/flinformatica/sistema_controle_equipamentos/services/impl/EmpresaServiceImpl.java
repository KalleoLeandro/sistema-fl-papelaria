package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmpresaServiceImpl implements EmpresaService {

	private final EmpresaRepository repository;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void cadastrar(CadastrarEmpresaRequest request) {
		repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual());
	}

	/**
	 * Executa o metodo listarPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public Map<String, Object> listarPorPagina(int limit, int page) {
		return repository.listarPorPagina(limit, page);
	}

	/**
	 * Executa o metodo listarPorPaginaENome.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param nome valor do parametro nome.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public Map<String, Object> listarPorPaginaENome(int limit, int page, String nome) {
		return repository.listarPorPaginaENome(limit, page, nome);
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void atualizar(AtualizarEmpresaRequest request) {
		repository.atualizar(request);
		notificacaoService.notificarAlteracao("EMPRESA", request.getId(), "atualizou");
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

	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public EmpresaResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	/**
	 * Executa o metodo salvarInfraestrutura.
	 * @param texto valor do parametro texto.
	 * @param id valor do parametro id.
	 */
	@Override
	@Transactional
	public void salvarInfraestrutura(String texto, int id) {
		repository.salvarInfraEstrutura(texto, id);
		notificacaoService.notificarAlteracao("EMPRESA", id, "atualizou a infraestrutura de");
	}
}

