package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import br.com.flinformatica.sistema_controle_equipamentos.utils.ExecutoresUtils;

import org.springframework.http.HttpStatus;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.utils.PagamentosUtils;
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
        request.setExecutores(ExecutoresUtils.cadastrar(request.getExecutores()));
        validarPermissaoStatus(request.getStatus_atendimento());
        if (request.getStatus_atendimento() == 6) throw new DefaultErrorException("A OS precisa passar por Finalizado antes de Concluido.", HttpStatus.BAD_REQUEST);
        exigirRecebimentoParaConcluir(request.getStatus_atendimento());
        if (isBlank(request.getExecutores())) request.setExecutores("[]");
		request.setForma_pagamento(null);
		request.setObservacoes(montarHistoricoObservacoes(null, request.getObservacoes(), null,
				request.getStatus_atendimento(), null));
		ReferenciasCliente referencias = salvarCliente(request);
		int id = repository.cadastrar(request, currentUserService.buscarIdUsuarioAtual(),
				referencias.idCliente(), referencias.idEmpresa());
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
        repository.bloquear(request.getId());
        AvulsoResponse atual = repository.buscarPorId(request.getId());
        request.setExecutores(ExecutoresUtils.atualizar(atual.getExecutores(), request.getExecutores()));
        if ((atual.getStatus_atendimento() == 6 || (atual.getPagamentos() != null && !atual.getPagamentos().isEmpty()))
                && monetary(BigDecimal.valueOf(atual.getTotal())).compareTo(monetary(BigDecimal.valueOf(request.getTotal()))) != 0) {
            throw new DefaultErrorException("Uma OS com recebimento registrado nao pode ter o total alterado pelo cadastro.", HttpStatus.CONFLICT);
        }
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

	@Override
    @Transactional(readOnly = true)
    public List<AvulsoResponse> listarQuadro() {
        return repository.listarQuadro();
    }
    @Override
    @Transactional
    public void moverNoQuadro(int id, int status, String motivo) {
        validarPermissaoStatus(status);
        exigirRecebimentoParaConcluir(status);
        if (status == 4 && isBlank(motivo)) {
            throw new DefaultErrorException("Informe o motivo do cancelamento.", HttpStatus.BAD_REQUEST);
        }
        repository.bloquear(id);
        AvulsoResponse atual = repository.buscarPorId(id);
        if (atual.getStatus_atendimento() == status) return;
        alterarStatus(id, status, motivo);
        if (status == 2) {
            var usuario = currentUserService.buscarUsuarioAtual();
            repository.atribuirExecutor(id, usuario.getId(), usuario.getNome());
        }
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

    private void exigirRecebimentoParaConcluir(int status) {
        if (status == 6) throw new DefaultErrorException("Para concluir, finalize a OS e confirme o pagamento.", HttpStatus.BAD_REQUEST);
    }

    @Override
    @Transactional
    public void concluir(int id, br.com.flinformatica.sistema_controle_equipamentos.models.requests.ConcluirAvulsoRequest request) {
        validarPermissaoStatus(6);
        repository.bloquear(id);
        AvulsoResponse atual = repository.buscarPorId(id);
        if (atual.getStatus_atendimento() != 3) {
            throw new DefaultErrorException("A OS precisa estar em Finalizado antes de concluir.", HttpStatus.CONFLICT);
        }
        BigDecimal total = monetary(BigDecimal.valueOf(atual.getTotal()));
        if (total.signum() < 0 || request.getTotal_esperado() == null || total.compareTo(request.getTotal_esperado()) != 0) {
            throw new DefaultErrorException("O total da OS mudou. Atualize o quadro e confira o recebimento.", HttpStatus.CONFLICT);
        }
        BigDecimal desconto = request.getDesconto();
        if (desconto == null || desconto.signum() < 0 || desconto.compareTo(total) > 0) {
            throw new DefaultErrorException("O desconto deve estar entre zero e o total da OS.", HttpStatus.BAD_REQUEST);
        }
        desconto = monetary(desconto);
        total = total.subtract(desconto);
        if (request.getPagamentos() == null || request.getPagamentos().size() > 20) {
            throw new DefaultErrorException("Informe os pagamentos.", HttpStatus.BAD_REQUEST);
        }
        var formas = java.util.Set.of("PIX", "BOLETO", "CARTAO_CREDITO", "CARTAO_DEBITO", "DINHEIRO");
        BigDecimal entregue = ZERO;
        for (var pagamento : request.getPagamentos()) {
            if (pagamento == null || pagamento.getValor_pago() == null || pagamento.getValor_pago().signum() < 0) {
                throw new DefaultErrorException("Pagamento invalido.", HttpStatus.BAD_REQUEST);
            }
            String forma = normalizarFormaPagamento(pagamento.getForma_pagamento());
            forma = forma == null ? "" : forma.toUpperCase(java.util.Locale.ROOT);
            if (!formas.contains(forma)) throw new DefaultErrorException("Forma de pagamento invalida.", HttpStatus.BAD_REQUEST);
            pagamento.setForma_pagamento(forma);
            entregue = entregue.add(monetary(pagamento.getValor_pago()));
        }
        if (entregue.compareTo(total) < 0) throw new DefaultErrorException("Os pagamentos nao cobrem o total da OS.", HttpStatus.BAD_REQUEST);
        var pagamentos = PagamentosUtils.descontarTroco(request.getPagamentos(), total);
        repository.removerPagamentosAvulso(id);
        var agora = LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"));
        for (var item : pagamentos) {
            var pagamento = item.pagamento();
            if (pagamento.getValor_pago().signum() == 0 && item.troco().signum() == 0) continue;
            int idPagamento = repository.inserirPagamentoAvulso(id, null,
                pagamento.getData_pagamento() == null ? agora : pagamento.getData_pagamento(),
                pagamento.getForma_pagamento(), pagamento.getValor_pago(), blankToNull(pagamento.getObservacoes()));
            if (item.troco().signum() > 0) repository.registrarTrocoPagamento(idPagamento, item.troco());
        }
        var formasUsadas = request.getPagamentos().stream().filter(p -> p.getValor_pago().signum() > 0)
            .map(PagamentoVendaRequest::getForma_pagamento).distinct().toList();
        repository.salvarDadosRecebimento(id, desconto, blankToNull(request.getObservacoes()));
        repository.salvarFormaPagamento(id, formasUsadas.size() > 1 ? "MULTIPLO" : formasUsadas.isEmpty() ? null : formasUsadas.get(0));
        repository.alterarStatus(id, 6, "", montarHistoricoObservacoes(atual.getObservacoes(), null, null, null, 6));
        notificacaoService.notificarAlteracao("AVULSO", id, "concluiu");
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

    private void validarPermissaoStatus(int status) {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (status == 6 && authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_USER".equals(authority.getAuthority()))) {
            throw new DefaultErrorException("Seu perfil nao permite concluir ordens de servico. Utilize Finalizado ou Cancelado.", HttpStatus.FORBIDDEN);
        }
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
        validarPermissaoStatus(status);
        exigirRecebimentoParaConcluir(status);
		if (status < 1 || status > 6) {
			throw new DefaultErrorException("Status invalido", HttpStatus.BAD_REQUEST);
		}
		repository.bloquear(id);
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


