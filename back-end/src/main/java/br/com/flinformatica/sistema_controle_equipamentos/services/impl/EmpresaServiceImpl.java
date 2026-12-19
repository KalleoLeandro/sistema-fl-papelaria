package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.util.Map;
import java.util.Locale;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarEmpresaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.EmpresaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.EmpresaService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmpresaServiceImpl implements EmpresaService {

	private final EmpresaRepository repository;
	private final ClienteRepository clienteRepository;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void cadastrar(CadastrarEmpresaRequest request) {
		request.setNome_fantasia(uppercase(request.getNome_fantasia()));
		request.setRazao_social(uppercase(request.getRazao_social()));
		String documentoNormalizado = normalizarDocumento(request.getCnpj());
		if (clienteRepository.existeDocumentoCadastrado(documentoNormalizado)) {
			throw new DefaultErrorException("CPF ou CNPJ já cadastrado.", HttpStatus.CONFLICT);
		}
		if (!Boolean.TRUE.equals(request.getPossui_contrato())) {
			request.setData_inicio(null);
			request.setData_fim(null);
		}
		repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual());
	}

	private String normalizarDocumento(String documento) {
		if (documento == null) {
			return null;
		}
		String normalizado = documento.replaceAll("\\D", "");
		return normalizado.isBlank() ? null : normalizado;
	}

	private String uppercase(String valor) {
		return valor == null ? null : valor.trim().toUpperCase(Locale.ROOT);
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

	@Override
	public Map<String, Object> listarContratos(int limit, int page, boolean encerrados, boolean ambos, String nome) {
		return repository.listarContratos(limit, page, encerrados, ambos, nome);
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void atualizar(AtualizarEmpresaRequest request) {
		request.setNome_fantasia(uppercase(request.getNome_fantasia()));
		request.setRazao_social(uppercase(request.getRazao_social()));
		if (!Boolean.TRUE.equals(request.getPossui_contrato())) {
			request.setData_inicio(null);
			request.setData_fim(null);
		}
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

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> buscarRelatorioPeriodoClientes(int id, String tipoPessoa, LocalDate dataInicial, LocalDate dataFinal) {
		if (dataInicial == null || dataFinal == null || dataFinal.isBefore(dataInicial)) {
			throw new DefaultErrorException("Informe um periodo de datas valido.", HttpStatus.BAD_REQUEST);
		}
		boolean pessoaFisica = "f".equalsIgnoreCase(tipoPessoa);
		if (pessoaFisica) {
			if (clienteRepository.buscarPorId(id) == null) {
				throw new DefaultErrorException("Cliente nao encontrado.", HttpStatus.NOT_FOUND);
			}
		} else {
			repository.buscarPorId(id);
		}
		return repository.buscarRelatorioPeriodoClientes(id, pessoaFisica, dataInicial, dataFinal);
	}
}

