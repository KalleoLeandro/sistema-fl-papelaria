package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AvulsoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.EmpresaRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AvulsoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AvulsoServiceImpl implements AvulsoService {

	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
	private final AvulsoRepository repository;
	private final CurrentUserService currentUserService;
	private final ClienteService clienteService;
	private final EmpresaRepository empresaRepository;
	private final NotificacaoService notificacaoService;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public int cadastrar(CadastrarAvulsoRequest request) {
		request.setForma_pagamento(normalizarFormaPagamento(request.getForma_pagamento()));
		request.setObservacoes(montarHistoricoObservacoes(null, request.getObservacoes(), null,
				request.getStatus_atendimento(), null));
		ReferenciasCliente referencias = salvarCliente(request);
		int id = repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual(),
				referencias.idCliente(), referencias.idEmpresa());
		sincronizarPagamentosAvulso(id, request.getForma_pagamento(), request.getPagamentos(), BigDecimal.valueOf(request.getTotal()));
		return id;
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
	 * Executa o metodo listarPorAtributoEPagina.
	 * @param limit valor do parametro limit.
	 * @param page valor do parametro page.
	 * @param pesquisa valor do parametro pesquisa.
	 * @param tipoConsulta valor do parametro tipoConsulta.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa, String tipoConsulta) {
		return repository.listarPorAtributoEPagina(limit, page, pesquisa, tipoConsulta);
	}

	/**
	 * Executa o metodo buscarPorId.
	 * @param id valor do parametro id.
	 * @return resultado da operacao.
	 */
	@Override
	@Transactional
	public AvulsoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void atualizar(AtualizarAvulsoRequest request) {
		request.setForma_pagamento(normalizarFormaPagamento(request.getForma_pagamento()));
		AvulsoResponse atual = repository.buscarPorId(request.getId());
		boolean dataAlterada = houveAlteracaoData(atual.getData_inicio(), request.getData_inicio())
				|| houveAlteracaoData(atual.getData_fim(), request.getData_fim());
		if (dataAlterada && isBlank(request.getJustificativa_alteracao_data())) {
			throw new DefaultErrorException("Informe a justificativa da alteracao de horario.", HttpStatus.BAD_REQUEST);
		}
		request.setObservacoes(montarHistoricoObservacoes(atual.getObservacoes(), request.getObservacoes(),
				dataAlterada ? request.getJustificativa_alteracao_data() : null, null, null));
		CadastrarAvulsoRequest dadosCliente = new CadastrarAvulsoRequest();
		BeanUtils.copyProperties(request, dadosCliente);
		ReferenciasCliente referencias = salvarCliente(dadosCliente);
		repository.atualizar(request, referencias.idCliente(), referencias.idEmpresa());
		sincronizarPagamentosAvulso(request.getId(), request.getForma_pagamento(), request.getPagamentos(), BigDecimal.valueOf(request.getTotal()));
		notificacaoService.notificarAlteracao("AVULSO", request.getId(), "atualizou");
	}

	private ReferenciasCliente salvarCliente(CadastrarAvulsoRequest request) {
		if ("j".equalsIgnoreCase(request.getTipo_pessoa())) {
			int idEmpresa = empresaRepository.salvarOuAtualizarClienteAvulso(
					request, currentUserService.buscarIdUsuarioAtual());
			return new ReferenciasCliente(null, idEmpresa);
		}
		ClienteResponse salvo = clienteService.buscarPorDocumento(request.getCpf_cnpj());
		if (salvo != null) {
			return new ReferenciasCliente(salvo.getId(), null);
		}
		ClienteResponse cliente = ClienteResponse.builder()
				.nome(request.getNome_cliente()).documento(request.getCpf_cnpj())
				.cep(request.getCep()).endereco(request.getEndereco()).numero(request.getNumero())
				.complemento(request.getComplemento()).bairro(request.getBairro())
				.cidade(request.getCidade()).uf(request.getUf()).telefone(request.getTelefone())
				.celular(request.getCelular()).email(request.getEmail()).contato(request.getContato()).build();
		clienteService.salvarOuAtualizar(cliente);
		salvo = clienteService.buscarPorDocumento(request.getCpf_cnpj());
		if (salvo == null) {
			throw new DefaultErrorException("Erro ao vincular o cliente à ordem de serviço.", HttpStatus.INTERNAL_SERVER_ERROR);
		}
		return new ReferenciasCliente(salvo.getId(), null);
	}

	private record ReferenciasCliente(Integer idCliente, Integer idEmpresa) {}

	private boolean houveAlteracaoData(LocalDateTime atual, LocalDateTime novaData) {
		if (atual == null && novaData == null) {
			return false;
		}
		if (atual == null || novaData == null) {
			return true;
		}
		return !atual.equals(novaData);
	}

	private String montarHistoricoObservacoes(String historicoAtual, String novaObservacao, String justificativaAlteracaoData,
			Integer statusAbertura, Integer novoStatus) {
		StringBuilder builder = new StringBuilder();
		appendBloco(builder, historicoAtual);
		if (statusAbertura != null) {
			appendBloco(builder, String.format("[%s] Registro aberto com status: %s",
					LocalDateTime.now().format(DATE_TIME_FORMATTER), descricaoStatus(statusAbertura)));
		}
		if (novoStatus != null) {
			appendBloco(builder, String.format("[%s] Status atualizado para: %s",
					LocalDateTime.now().format(DATE_TIME_FORMATTER), descricaoStatus(novoStatus)));
		}
		if (!isBlank(justificativaAlteracaoData)) {
			appendBloco(builder, String.format("[%s] Justificativa de alteracao de horario: %s",
					LocalDateTime.now().format(DATE_TIME_FORMATTER), justificativaAlteracaoData.trim()));
		}
		if (!isBlank(novaObservacao)) {
			appendBloco(builder, String.format("[%s] Observacao: %s",
					LocalDateTime.now().format(DATE_TIME_FORMATTER), novaObservacao.trim()));
		}
		return builder.toString();
	}

	private void appendBloco(StringBuilder builder, String conteudo) {
		if (isBlank(conteudo)) {
			return;
		}
		if (!builder.isEmpty()) {
			builder.append(System.lineSeparator()).append(System.lineSeparator());
		}
		builder.append(conteudo.trim());
	}

	private boolean isBlank(String valor) {
		return valor == null || valor.trim().isEmpty();
	}

	private void sincronizarPagamentosAvulso(int idAvulso, String formaPagamento, List<PagamentoVendaRequest> pagamentosRequest,
			BigDecimal totalAvulso) {
		repository.removerPagamentosAvulso(idAvulso);

		BigDecimal total = monetary(totalAvulso);
		if (total.compareTo(ZERO) <= 0) {
			return;
		}

		String formaNormalizada = normalizarFormaPagamento(formaPagamento);
		if (formaNormalizada == null) {
			return;
		}

		if (!"MULTIPLO".equalsIgnoreCase(formaNormalizada)) {
			repository.inserirPagamentoAvulso(idAvulso, null, LocalDateTime.now(), formaNormalizada, total, null);
			return;
		}

		BigDecimal saldoRestante = total;
		if (pagamentosRequest == null) {
			return;
		}

		for (PagamentoVendaRequest pagamento : pagamentosRequest) {
			if (pagamento == null) {
				continue;
			}

			String formaItem = normalizarFormaPagamento(pagamento.getForma_pagamento());
			BigDecimal valorInformado = monetary(pagamento.getValor_pago());
			if (formaItem == null || valorInformado.compareTo(ZERO) <= 0 || saldoRestante.compareTo(ZERO) <= 0) {
				continue;
			}

			BigDecimal valorAplicado = valorInformado.min(saldoRestante).setScale(2, RoundingMode.HALF_UP);
			repository.inserirPagamentoAvulso(
					idAvulso,
					null,
					pagamento.getData_pagamento() != null ? pagamento.getData_pagamento() : LocalDateTime.now(),
					formaItem,
					valorAplicado,
					blankToNull(pagamento.getObservacoes()));
			saldoRestante = saldoRestante.subtract(valorAplicado).setScale(2, RoundingMode.HALF_UP);
		}
	}

	private BigDecimal monetary(BigDecimal value) {
		return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
	}

	private String blankToNull(String value) {
		return value == null || value.trim().isEmpty() ? null : value.trim();
	}

	private String normalizarFormaPagamento(String value) {
		String forma = blankToNull(value);
		return "CARTAO".equalsIgnoreCase(forma) ? "CARTAO_CREDITO" : forma;
	}

	private String descricaoStatus(int status) {
		return switch (status) {
		case 1 -> "AGUARDANDO ATENDIMENTO";
		case 2 -> "EM ATENDIMENTO";
		case 3 -> "FINALIZADO";
		case 4 -> "CANCELADO";
		case 5 -> "AGENDADO";
		case 6 -> "CONCLUÍDO";
		default -> "DESCONHECIDO";
		};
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
		if (status < 1 || status > 6) {
			throw new DefaultErrorException("Status invalido", HttpStatus.BAD_REQUEST);
		}
		AvulsoResponse atual = repository.buscarPorId(id);
		String observacoes = montarHistoricoObservacoes(atual.getObservacoes(), null, null, null, status);
		repository.alterarStatus(id, status, motivo_cancelamento, observacoes);
		notificacaoService.notificarAlteracao("AVULSO", id, "alterou o status de");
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


