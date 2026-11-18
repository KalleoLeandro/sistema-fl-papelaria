package br.com.flinformatica.sistema_controle_equipamentos.services.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import br.com.flinformatica.sistema_controle_equipamentos.utils.ExecutoresUtils;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAtendimentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AtendimentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.AtendimentoRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtendimentoService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AtendimentoServiceImpl implements AtendimentoService {

	private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
	private final AtendimentoRepository repository;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;

	/**
	 * Executa o metodo cadastrar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public int cadastrar(CadastrarAtendimentoRequest request) {
        throw new DefaultErrorException("A abertura de chamados agora e feita pelo portal do cliente.",HttpStatus.FORBIDDEN);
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
	public AtendimentoResponse buscarPorId(int id) {
		return repository.buscarPorId(id);
	}

	/**
	 * Executa o metodo atualizar.
	 * @param request valor do parametro request.
	 */
	@Override
	@Transactional
	public void atualizar(AtualizarAtendimentoRequest request) {
		repository.bloquear(request.getId());
		AtendimentoResponse atual = repository.buscarPorId(request.getId());
        if(atual.getId_os()!=null)throw new DefaultErrorException("Altere o atendimento pela OS vinculada.",HttpStatus.CONFLICT);
        request.setExecutores(ExecutoresUtils.atualizar(atual.getExecutores(), request.getExecutores()));
		boolean dataAlterada = houveAlteracaoData(atual.getData_inicio(), request.getData_inicio())
				|| houveAlteracaoData(atual.getData_fim(), request.getData_fim());
		if (dataAlterada && isBlank(request.getJustificativa_alteracao_data())) {
			throw new DefaultErrorException("Informe a justificativa da alteracao de horario.", HttpStatus.BAD_REQUEST);
		}
		request.setObservacoes(montarHistoricoObservacoes(atual.getObservacoes(), request.getObservacoes(),
				dataAlterada ? request.getJustificativa_alteracao_data() : null, false, null));
		request.setValor_servico(atual.getValor_servico());
        repository.atualizar(request);
		notificacaoService.notificarAlteracao("ATENDIMENTO", request.getId(), "atualizou");
	}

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
			boolean registrarAbertura, Integer novoStatus) {
		StringBuilder builder = new StringBuilder();
		appendBloco(builder, historicoAtual);
		if (registrarAbertura) {
			appendBloco(builder, String.format("[%s] Registro aberto com status: %s",
					LocalDateTime.now().format(DATE_TIME_FORMATTER), descricaoStatus(1)));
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
		AtendimentoResponse atual = repository.buscarPorId(id);
        if(atual.getId_os()!=null)throw new DefaultErrorException("Altere o status pela OS vinculada.",HttpStatus.CONFLICT);
		String observacoes = montarHistoricoObservacoes(atual.getObservacoes(), null, null, false, status);
		repository.alterarStatus(id, status, motivo_cancelamento, observacoes);
		notificacaoService.notificarAlteracao("ATENDIMENTO", id, "alterou o status de");
	}

	/**
	 * Executa o metodo excluir.
	 * @param id valor do parametro id.
	 */
	@Override
	@Transactional
	public void excluir(int id) {
		var atual=repository.buscarPorId(id);
        if(atual!=null&&atual.getId_os()!=null)throw new DefaultErrorException("Chamados vinculados nao podem ser excluidos. Cancele a OS.",HttpStatus.CONFLICT);
        repository.excluir(id);
	}
}


