package br.com.flinformatica.sistema_controle_equipamentos.services;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.util.Map;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;

public interface AvulsoService {
    void concluir(int id, br.com.flinformatica.sistema_controle_equipamentos.models.requests.ConcluirAvulsoRequest request);
    java.util.List<AvulsoResponse> listarQuadro();
    void moverNoQuadro(int id, int status, String motivo);
	
	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	public int cadastrar(CadastrarAvulsoRequest request);
	
	/**
	 * Executa o metodo listarPorPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> listarPorPagina(int limit, int page, PeriodoListagem periodo);
	/**
	 * Executa o metodo listarPorAtributoEPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param pesquisa valor do parametro pesquisa.
	 * @param tipoConsulta valor do parametro tipoConsulta.
	 * @return resultado da operacao.
	 */
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa, String tipoConsulta, PeriodoListagem periodo);
	
	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	public AvulsoResponse buscarPorId(int id);
	
	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	public void atualizar(AtualizarAvulsoRequest request);
	
	/**
	 * Executa o metodo alterarStatus.
	 * @param id valor do parametro id.
	 * @param status valor do parametro status.
	 * @param motivo_cancelamento valor do parametro motivo_cancelamento.
	 */
	public void alterarStatus(int id, int status, String motivo_cancelamento);
	
	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	public void excluir(int id);

}

