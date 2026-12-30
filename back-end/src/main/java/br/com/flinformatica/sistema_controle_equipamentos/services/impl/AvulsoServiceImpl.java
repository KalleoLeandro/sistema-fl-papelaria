package br.com.flinformatica.sistema_controle_equipamentos.services.impl;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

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
import br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService;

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
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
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
    private final AtualizacoesService atualizacoes;
    private final FluxoComercialService comercial;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public int cadastrar(CadastrarAvulsoRequest request) {
        request.setTotal(0);
        request.setValor_deslocamento(0);
        request.setPrioridade(prioridade(request.getPrioridade()));
        request.setExecutores(ExecutoresUtils.cadastrar(request.getExecutores()));
        if (request.getStatus_atendimento() == 3) {
            var fim = request.getData_fim() != null ? request.getData_fim() : LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"));
            if (request.getData_inicio() != null && request.getData_inicio().isAfter(fim))
                throw new DefaultErrorException("O fim não pode ser anterior ao início.", HttpStatus.BAD_REQUEST);
        }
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
	public Map<String, Object> listarPorPagina(int limit, int page, PeriodoListagem periodo) {
		return repository.listarPorPagina(limit, page, periodo);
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
	public Map<String, Object> listarPorAtributoEPagina(int limit, int page, String pesquisa, String tipoConsulta, PeriodoListagem periodo) {
		return repository.listarPorAtributoEPagina(limit, page, pesquisa, tipoConsulta, periodo);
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
        request.setPrioridade(prioridade(request.getPrioridade()==null?atual.getPrioridade():request.getPrioridade()));
        if(atual.getId_chamado()!=null && request.getData_inicio()==null)throw new DefaultErrorException("Informe a data de inicio da OS vinculada ao chamado.",HttpStatus.BAD_REQUEST);
        request.setExecutores(ExecutoresUtils.atualizar(atual.getExecutores(), request.getExecutores()));
        request.setTotal(atual.getTotal());
        request.setValor_deslocamento(atual.getValor_deslocamento());

		request.setData_inicio(preservarSegundos(atual.getData_inicio(), request.getData_inicio()));
		request.setData_fim(preservarSegundos(atual.getData_fim(), request.getData_fim()));
		boolean dataAlterada = !java.util.Objects.equals(atual.getData_inicio(), request.getData_inicio())
				|| !java.util.Objects.equals(atual.getData_fim(), request.getData_fim());
		if (dataAlterada && isBlank(request.getJustificativa_alteracao_data())) {
			throw new DefaultErrorException("Informe a justificativa da alteração de horário.", HttpStatus.BAD_REQUEST);
		}
		request.setObservacoes(montarHistoricoObservacoes(atual.getObservacoes(), request.getObservacoes(),
				dataAlterada ? request.getJustificativa_alteracao_data() : null, null, null));
		CadastrarAvulsoRequest dadosCliente = new CadastrarAvulsoRequest();
		BeanUtils.copyProperties(request, dadosCliente);
		ReferenciasCliente referencias = salvarCliente(dadosCliente);
        if(atual.getId_chamado()!=null && !java.util.Objects.equals(atual.getId_empresa(),referencias.idEmpresa()))throw new DefaultErrorException("A empresa da OS deve permanecer vinculada ao chamado de origem.",HttpStatus.CONFLICT);
		repository.atualizar(request, referencias.idCliente(), referencias.idEmpresa());
		notificacaoService.notificarAlteracao("AVULSO", request.getId(), "atualizou");
        sinalizarChamado(atual);
	}

	private ReferenciasCliente salvarCliente(CadastrarAvulsoRequest request) {
        Integer codigo = request.getCodigo_cliente();
        if (codigo != null) {
            if ("j".equalsIgnoreCase(request.getTipo_pessoa()) && empresaRepository.existePorCodigo(codigo))
                return new ReferenciasCliente(null, codigo);
            if ("f".equalsIgnoreCase(request.getTipo_pessoa()) && clienteService.buscarPorId(codigo) != null)
                return new ReferenciasCliente(codigo, null);
            throw new DefaultErrorException("Cliente não encontrado. Selecione novamente.", HttpStatus.BAD_REQUEST);
        }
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
        validarMotivoCancelamento(status, motivo);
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

	private LocalDateTime preservarSegundos(LocalDateTime atual, LocalDateTime enviada) {
		// O formulário de edição envia apenas dd/MM/yyyy HH:mm.
		if (atual != null && atual.withSecond(0).withNano(0).equals(enviada)) {
			return atual;
		}
		return enviada;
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
        throw new DefaultErrorException("Conclua a OS pela venda vinculada. Os pagamentos sao registrados na venda.",HttpStatus.CONFLICT);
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

    private void sinalizarChamado(AvulsoResponse os) {
        if (os.getId_chamado() != null && os.getId_empresa() != null) {
            atualizacoes.empresa(os.getId_empresa());
        }
    }

    private void validarMotivoCancelamento(int status, String motivo) {
        if (status == 4 && isBlank(motivo)) {
            throw new DefaultErrorException("Informe o motivo do cancelamento.", HttpStatus.BAD_REQUEST);
        }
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
        validarMotivoCancelamento(status, motivo_cancelamento);
		repository.bloquear(id);
		AvulsoResponse atual = repository.buscarPorId(id);
        int anterior = atual.getStatus_atendimento();
        if (status == anterior) return;
        boolean retomada = anterior == 4 && (status == 1 || status == 5 || status == 3);

        if (status == 4) {
            if (anterior == 6 || repository.possuiVendaFinalizada(id) || repository.possuiRecebimentoHistorico(id)) {
                validarPermissaoStatus(6);
                repository.estornarVendasDaOs(id, motivo_cancelamento);
                repository.registrarEstornoDaOs(id);
            }
            repository.cancelarRascunhoDaOs(id, motivo_cancelamento);
        } else {
            if (anterior == 6 || repository.possuiVendaFinalizada(id) ||
                    (anterior == 4 && (repository.possuiVendaVinculada(id) || repository.possuiRecebimentoHistorico(id)))) {
                throw new DefaultErrorException("A OS possui historico financeiro e nao pode voltar ao atendimento.", HttpStatus.CONFLICT);
            }
            if (!retomada && repository.possuiOrcamentoPendente(id)) {
                throw new DefaultErrorException("Aprove ou reprove o orcamento da OS antes de avancar.", HttpStatus.CONFLICT);
            }
        }
        String observacoes = montarHistoricoObservacoes(atual.getObservacoes(), null, null, null, status);
		repository.alterarStatus(id, status, motivo_cancelamento, observacoes);
        if (retomada) comercial.retomarOrcamentoOs(id, status == 3);
		notificacaoService.notificarAlteracao("AVULSO", id, "alterou o status de");
        sinalizarChamado(atual);
	}

	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	@Override
	@Transactional
	public void excluir(int id) {
		repository.bloquear(id);
		var atual=repository.buscarPorId(id);
        if(atual!=null&&atual.getId_chamado()!=null)throw new DefaultErrorException("OS de chamado nao pode ser excluida. Utilize Cancelado.",HttpStatus.CONFLICT);
        if(repository.possuiVendaVinculada(id))throw new DefaultErrorException("A OS possui venda vinculada. Utilize Cancelado para preservar o historico.",HttpStatus.CONFLICT);
        if (repository.possuiOrcamento(id)) throw new DefaultErrorException("A OS possui orcamento. Utilize Cancelado para preservar o historico.", HttpStatus.CONFLICT);
        repository.excluir(id);
	}
 private String prioridade(String valor){String p=valor==null||valor.isBlank()?"MEDIA":valor.trim().toUpperCase(java.util.Locale.ROOT);if(!java.util.Set.of("BAIXA","MEDIA","ALTA").contains(p))throw new DefaultErrorException("Prioridade invalida.",HttpStatus.BAD_REQUEST);return p;}
}


