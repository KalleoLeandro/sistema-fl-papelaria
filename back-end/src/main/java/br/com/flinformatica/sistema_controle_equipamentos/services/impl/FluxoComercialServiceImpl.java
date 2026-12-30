package br.com.flinformatica.sistema_controle_equipamentos.services.impl;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ContagemDinheiro;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoCaixaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import br.com.flinformatica.sistema_controle_equipamentos.services.AtualizacoesService;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OrigemComercialDTO;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoPdvRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.OrcamentoItemRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoPagamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoDiaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoItemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FluxoComercialRepository;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import br.com.flinformatica.sistema_controle_equipamentos.services.CurrentUserService;
import br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import br.com.flinformatica.sistema_controle_equipamentos.utils.PagamentosUtils;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FluxoComercialServiceImpl implements FluxoComercialService {
 @Override @Transactional(readOnly=true) public VendaResponse buscarVendaPorOs(int id){
  Integer venda=repository.buscarVendaPorOs(id);
  if(venda!=null){
   VendaResponse existente=repository.buscarVendaPorId(venda);
   if(!"RASCUNHO".equals(existente.getStatus()))return existente;
   VendaResponse preparacao=repository.buscarPreparacaoOs(id);
   return preparacao==null?existente:preparacao;
  }
  return repository.buscarPreparacaoOs(id);
 }
 @Override
 @Transactional(isolation = Isolation.READ_COMMITTED)
 public boolean concluirChamadoSemCobranca(int id) {
     validarPerfilOs();
     int estado = repository.bloquearOs(id);
     Integer empresa = repository.empresaDoChamado(id);
     if (empresa == null || estado != 3) {
         throw new DefaultErrorException("A OS precisa ser de um chamado de empresa e estar finalizada.", HttpStatus.CONFLICT);
     }
     repository.bloquearOsParaVenda(id);
     Integer orcamentoId = repository.buscarUltimoIdOrcamentoPorOrigemQualquerStatus("AVULSO", id);
     if (orcamentoId != null) {
         var orcamento = repository.buscarOrcamentoPorId(orcamentoId);
         if ("APROVADO".equals(orcamento.getStatus()) && orcamento.getTotal_geral().signum() > 0
                 && orcamento.getItens().stream().anyMatch(item -> item.getValor_total().signum() > 0)) {
             return false;
         }
     }
     var venda = buscarVendaPorOs(id);
     if (venda != null && (venda.getTotal_geral().signum() != 0 || venda.getId() > 0)) {
         throw new DefaultErrorException("Há uma venda ou cobrança vinculada. Confira os itens da OS antes de concluir.", HttpStatus.CONFLICT);
     }
     if (venda != null) {
         venda.setStatus("FINALIZADA");
         repository.salvarPreparacaoOs(venda);
     }
     repository.concluirOsSemVenda(id, null);
     atualizacoes.ordem(id);
     atualizacoes.empresa(empresa);
     return true;
 }

 private void validarPerfilOs(){
  Authentication auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth==null||auth.getAuthorities().stream().noneMatch(a->java.util.Set.of("ROLE_ADMIN","ROLE_DEV","ROLE_COMERCIAL").contains(a.getAuthority())))throw new DefaultErrorException("Seu perfil nao permite concluir OS.",HttpStatus.FORBIDDEN);
 }
 private Integer prepararVendaOs(Integer id){if(id==null)return null;validarPerfilOs();
  repository.bloquearOsParaVenda(id);return repository.buscarVendaPorOs(id);
 }
 @Override @Transactional(isolation = Isolation.READ_COMMITTED) public VendaResponse salvarRascunhoOs(int os,CriarVendaRequest request){
  validarPerfilOs();repository.bloquearOsParaRascunho(os);
  if(request==null)throw new DefaultErrorException("Informe os dados da venda.",HttpStatus.BAD_REQUEST);
  if(request.getPagamentos()!=null&&!request.getPagamentos().isEmpty())throw new DefaultErrorException("Rascunhos nao recebem pagamentos. Utilize Finalizar venda.",HttpStatus.BAD_REQUEST);
  Integer venda=repository.buscarVendaPorOs(os);
  if(venda!=null&&!"RASCUNHO".equals(repository.buscarVendaPorId(venda).getStatus()))throw new DefaultErrorException("A OS ja possui venda finalizada.",HttpStatus.CONFLICT);
  var preparacao=prepararItensOs(os,request);
  repository.salvarPreparacaoOs(preparacao);
  atualizacoes.ordem(os);
  return preparacao;
 }

 private VendaResponse prepararItensOs(int os,CriarVendaRequest request){
  var itens=itensDaOs(os,request.getItens());
  var desconto=monetary(request.getDesconto_financeiro());
  var acrescimo=monetary(request.getAcrescimo_financeiro());
  if(acrescimo.signum()<0)throw new DefaultErrorException("Acréscimo inválido.",HttpStatus.BAD_REQUEST);
  var subtotal=itens.stream().map(OrcamentoItemResponse::getValor_total).reduce(ZERO,BigDecimal::add);
  if(desconto.signum()<0||desconto.compareTo(subtotal)>0)throw new DefaultErrorException("Desconto invalido.",HttpStatus.BAD_REQUEST);
  var descontoItens=itens.stream().map(OrcamentoItemResponse::getValor_desconto).reduce(ZERO,BigDecimal::add);
  var origem=repository.buscarOrigem("AVULSO",os);
  return VendaResponse.builder().id_ordem_servico(os).origem_tipo("OS").status("RASCUNHO")
      .cliente_nome(origem.getClienteNome()).cliente_documento(origem.getClienteDocumento())
      .subtotal(subtotal).total_desconto(descontoItens.add(desconto)).total_acrescimo(acrescimo)
      .total_geral(subtotal.subtract(desconto).add(acrescimo)).observacoes(blankToNull(request.getObservacoes()))
      .itens(itens).pagamentos(List.of()).build();
 }

 private List<OrcamentoItemResponse> itensDaOs(int os,List<OrcamentoItemRequest> dados){
  var itens=normalizarItens(dados);
  boolean cobertos=repository.servicosCobertosPorContrato(os);
  for(var item:itens){
   if("PRODUTO".equals(item.getTipo_item()))continue;
   if(!"SERVICO".equals(item.getTipo_item())) throw new DefaultErrorException("Informe produto ou serviço na OS.",HttpStatus.BAD_REQUEST);
   if(cobertos && !Boolean.TRUE.equals(item.getDesconto_definido())){
    item.setValor_desconto(item.getValor_unitario().multiply(item.getQuantidade()).setScale(2,RoundingMode.HALF_UP));
    item.setPercentual_desconto(new BigDecimal("100.00"));
    item.setValor_total(ZERO);
   }
  }
  return itens;
 }
 private void validarRecebimentoOs(Integer os,List<PagamentoVendaRequest> pagamentos,BigDecimal total){
  if(os==null)return;
  if(pagamentos==null)throw new DefaultErrorException("Confirme o recebimento da venda para concluir a OS.",HttpStatus.BAD_REQUEST);
  var liquidos=PagamentosUtils.descontarTroco(pagamentos,total);
  if(liquidos.stream().map(p->p.pagamento().getValor_pago()).reduce(ZERO,BigDecimal::add).compareTo(total)!=0)throw new DefaultErrorException("Os pagamentos devem cobrir o total da venda para concluir a OS.",HttpStatus.BAD_REQUEST);
 }


	private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
	private static final BigDecimal ZERO_QUANTIDADE = BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

	private final FluxoComercialRepository repository;
	private final ClienteService clienteService;
	private final CurrentUserService currentUserService;
	private final NotificacaoService notificacaoService;
    private final AtualizacoesService atualizacoes;

	@Override
	@Transactional
	public OrcamentoResponse buscarOrcamentoPorId(int id) {
		return repository.buscarOrcamentoPorId(id);
	}

	@Override
	@Transactional(readOnly = true)
	public OrcamentoResponse buscarOrcamentoPorOrigem(String origemTipo, int origemId) {
		return repository.buscarOrcamentoPorOrigem(origemTipo, origemId);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> listarOrcamentosPorPagina(int limit, int page, String pesquisa, String origemTipo, PeriodoListagem periodo) {
		return repository.listarOrcamentosPorPagina(normalizarLimite(limit), normalizarPagina(page), pesquisa, origemTipo, periodo);
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrcamentoResponse criarOrcamento(CriarOrcamentoRequest request) {
        if (request == null) {
            throw new DefaultErrorException("Informe os dados do orcamento.", HttpStatus.BAD_REQUEST);
        }
        String tipoOrigem = blankToNull(request.getOrigem_tipo());
        OrigemComercialDTO origem;
        String observacoesPadrao;
        if ("AVULSO".equalsIgnoreCase(tipoOrigem)) {
            int os = normalizarOrigemId(request.getOrigem_id());
            int estado = repository.bloquearOs(os);
            Integer existente = repository.buscarUltimoIdOrcamentoPorOrigemQualquerStatus("AVULSO", os);
            if (existente != null) return repository.buscarOrcamentoPorId(existente);
            validarOsParaOrcamento(os, estado);
            origem = repository.buscarOrigem("AVULSO", os);
            observacoesPadrao = "Orcamento criado a partir da OS.";
        } else if ((tipoOrigem == null || "LIVRE".equalsIgnoreCase(tipoOrigem)) && request.getOrigem_id() == null) {
            String clienteNome = blankToNull(request.getCliente_nome());
            origem = OrigemComercialDTO.builder()
                    .origemTipo("LIVRE")
                    .clienteNome(nomeClienteAvulso(clienteNome, request.getCliente_documento()))
                    .clienteDocumento(blankToNull(request.getCliente_documento()))
                    .build();
            observacoesPadrao = "Orcamento criado manualmente.";
        } else {
            throw new DefaultErrorException("Informe uma OS valida ou crie um orcamento sem vinculo.", HttpStatus.CONFLICT);
        }

        String observacoes = blankToNull(request.getObservacoes());
        int idOrcamento = repository.inserirOrcamento(null, origem,
                observacoes != null ? observacoes : observacoesPadrao,
                currentUserService.buscarIdUsuarioAtual());

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orcamentoId", idOrcamento);
		payload.put("codigo", null);
		payload.put("origemTipo", origem.getOrigemTipo());
		payload.put("origemId", origem.getOrigemId() == 0 ? null : origem.getOrigemId());
		payload.put("clienteNome", origem.getClienteNome());
		payload.put("clienteDocumento", origem.getClienteDocumento());
		adicionarUsuarioAoPayload(payload);
		repository.registrarEventoOutbox("ORCAMENTO", idOrcamento, "ORCAMENTO_GERADO", payload);
        if ("AVULSO".equals(origem.getOrigemTipo())) {
            atualizacoes.ordem(origem.getOrigemId());
        }

		return repository.buscarOrcamentoPorId(idOrcamento);
	}

	@Override
	@Transactional
	public OrcamentoResponse criarOrcamentoPdv(CriarOrcamentoPdvRequest request) {
        throw new DefaultErrorException("Novos orcamentos devem ser abertos pela OS.", HttpStatus.CONFLICT);
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrcamentoResponse criarOrcamentoComItens(AtualizarItensOrcamentoRequest request) {
        if (request.getItens() == null || request.getItens().isEmpty() || request.getItens().stream().anyMatch(java.util.Objects::isNull)) {
            throw new DefaultErrorException("Informe os itens do orçamento.", HttpStatus.BAD_REQUEST);
        }
        var novo = new CriarOrcamentoRequest();
        novo.setOrigem_tipo("LIVRE");
        novo.setCliente_nome(request.getCliente_nome());
        novo.setCliente_documento(request.getCliente_documento());
        novo.setObservacoes(request.getObservacoes());
        request.setId_orcamento(criarOrcamento(novo).getId());
        return atualizarItens(request);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrcamentoResponse atualizarItens(AtualizarItensOrcamentoRequest request) {
        OrcamentoResponse orcamento = bloquearOrcamentoParaAlteracao(request.getId_orcamento());
		validarOrcamentoEditavel(orcamento);

		List<OrcamentoItemResponse> itensNormalizados = normalizarItens(request.getItens());
		BigDecimal subtotal = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_total)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoItens = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_desconto)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoFinanceiro = monetary(request.getDesconto_financeiro());
		BigDecimal acrescimoFinanceiro = monetary(request.getAcrescimo_financeiro());
		BigDecimal totalDesconto = descontoItens.add(descontoFinanceiro).setScale(2, RoundingMode.HALF_UP);
		BigDecimal totalAcrescimo = acrescimoFinanceiro.setScale(2, RoundingMode.HALF_UP);
		BigDecimal totalGeral = subtotal.subtract(descontoFinanceiro).add(acrescimoFinanceiro).setScale(2, RoundingMode.HALF_UP);

		if (totalGeral.compareTo(ZERO) < 0) {
			throw new DefaultErrorException("O total do orcamento nao pode ser negativo.", HttpStatus.BAD_REQUEST);
		}

		repository.removerItensOrcamento(request.getId_orcamento());
		for (OrcamentoItemResponse item : itensNormalizados) {
			repository.inserirItemOrcamento(request.getId_orcamento(), item);
		}

		if (blankToNull(orcamento.getCodigo()) == null && !itensNormalizados.isEmpty()) {
			String prefixo = "PDV".equalsIgnoreCase(orcamento.getOrigem_tipo()) ? "PDV" : "ORC";
			repository.atualizarCodigoOrcamento(orcamento.getId(), gerarCodigoSequencial(prefixo, orcamento.getId()));
		}

		String status = resolverStatus(orcamento, request, itensNormalizados);
		String clienteNome = resolverClienteNome(orcamento, request);
		String clienteDocumento = resolverClienteDocumento(orcamento, request);
		repository.atualizarResumoOrcamento(request.getId_orcamento(),
				clienteNome,
				clienteDocumento,
				request.getValidade_em(), descontoFinanceiro, acrescimoFinanceiro, subtotal, totalDesconto,
				totalAcrescimo, totalGeral, status, blankToNull(request.getObservacoes()));
		clienteService.salvarOuAtualizar(montarCliente(clienteNome, clienteDocumento,
				request.getCep(), request.getEndereco(), request.getNumero(), request.getComplemento(), request.getBairro(),
				request.getCidade(), request.getUf(), request.getTelefone(), request.getCelular(), request.getEmail(),
				request.getContato()));

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orcamentoId", request.getId_orcamento());
		payload.put("status", status);
		payload.put("subtotal", subtotal);
		payload.put("totalDesconto", totalDesconto);
		payload.put("totalAcrescimo", totalAcrescimo);
		payload.put("totalGeral", totalGeral);
		payload.put("quantidadeItens", itensNormalizados.size());
		adicionarUsuarioAoPayload(payload);
		repository.registrarEventoOutbox("ORCAMENTO", request.getId_orcamento(), "ORCAMENTO_ATUALIZADO", payload);
		notificacaoService.notificarAlteracao("ORCAMENTO", request.getId_orcamento(), "atualizou");
        sinalizarOrcamentoOs(orcamento);

		return repository.buscarOrcamentoPorId(request.getId_orcamento());
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public VendaResponse aprovarOrcamento(AprovarOrcamentoRequest request) {
        OrcamentoResponse orcamento = bloquearOrcamentoParaAlteracao(request.getId_orcamento());
        if (orcamento.getId_ordem_servico() != null) {
            throw new DefaultErrorException("Registre a decisao no orcamento e abra a venda pela OS.", HttpStatus.CONFLICT);
        }
		if (orcamento.getItens() == null || orcamento.getItens().isEmpty()) {
			throw new DefaultErrorException("O orcamento precisa ter ao menos um item para ser aprovado.",
					HttpStatus.BAD_REQUEST);
		}
		if ("APROVADO".equalsIgnoreCase(orcamento.getStatus())) {
			Integer idVendaExistente = repository.buscarVendaPorOrcamento(orcamento.getId());
			if (idVendaExistente != null) {
				return repository.buscarVendaPorId(idVendaExistente);
			}
			throw new DefaultErrorException("O orcamento ja foi aprovado.", HttpStatus.BAD_REQUEST);
		}
		if ("REJEITADO".equalsIgnoreCase(orcamento.getStatus())) {
			throw new DefaultErrorException("Orcamentos rejeitados nao podem ser aprovados.", HttpStatus.BAD_REQUEST);
		}

		if (repository.buscarVendaPorOrcamento(orcamento.getId()) != null) {
			throw new DefaultErrorException("Ja existe venda gerada para este orcamento.", HttpStatus.BAD_REQUEST);
		}
        if (monetary(orcamento.getTotal_geral()).signum()<=0) {
            throw new DefaultErrorException("O orçamento precisa ter valor positivo para gerar venda.",HttpStatus.BAD_REQUEST);
        }

        var momento = iniciarVendaNoCaixa();
        String codigoVenda = gerarCodigo("VEN", orcamento.getId());
		int idVenda = repository.inserirVenda(codigoVenda, orcamento, normalizarFormaPagamento(request.getForma_pagamento()),
				blankToNull(request.getObservacoes()), currentUserService.buscarIdUsuarioAtual());
		repository.definirDataVenda(idVenda,momento);
        clienteService.salvarOuAtualizar(montarCliente(orcamento.getCliente_nome(), orcamento.getCliente_documento(),
				null, null, null, null, null, null, null, null, null, null, null));
		for (OrcamentoItemResponse item : orcamento.getItens()) {
			repository.inserirItemVenda(idVenda, item);
		}

		repository.aprovarOrcamento(orcamento.getId(), LocalDateTime.now());

		Map<String, Object> payloadOrcamento = new LinkedHashMap<>();
		payloadOrcamento.put("orcamentoId", orcamento.getId());
		payloadOrcamento.put("status", "APROVADO");
		payloadOrcamento.put("vendaId", idVenda);
		payloadOrcamento.put("totalGeral", orcamento.getTotal_geral());
		adicionarUsuarioAoPayload(payloadOrcamento);
		repository.registrarEventoOutbox("ORCAMENTO", orcamento.getId(), "ORCAMENTO_APROVADO", payloadOrcamento);
		notificacaoService.notificarAlteracao("ORCAMENTO", orcamento.getId(), "aprovou");

		Map<String, Object> payloadVenda = new LinkedHashMap<>();
		payloadVenda.put("vendaId", idVenda);
		payloadVenda.put("orcamentoId", orcamento.getId());
		payloadVenda.put("codigo", codigoVenda);
		payloadVenda.put("clienteNome", orcamento.getCliente_nome());
		payloadVenda.put("totalGeral", orcamento.getTotal_geral());
		adicionarUsuarioAoPayload(payloadVenda);
		repository.registrarEventoOutbox("VENDA", idVenda, "VENDA_GERADA", payloadVenda);

		if (request.getPagamentos() != null) {
			for (var pagamento : PagamentosUtils.descontarTroco(request.getPagamentos(), orcamento.getTotal_geral())) {
				registrarPagamento(idVenda, pagamento.pagamento(), pagamento.troco(), momento);
			}
		}

        return repository.buscarVendaPorId(idVenda);
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public VendaResponse criarVenda(CriarVendaRequest request) {
        Integer os=request.getId_ordem_servico();
        String origemSolicitada = blankToNull(request.getOrigem_tipo());
        if (os == null && origemSolicitada != null
                && !"PDV".equalsIgnoreCase(origemSolicitada) && !"LIVRE".equalsIgnoreCase(origemSolicitada)) {
            throw new DefaultErrorException("Informe a OS vinculada a venda.", HttpStatus.BAD_REQUEST);
        }
        Integer existente=prepararVendaOs(os);
        VendaResponse preparacao = null;
        if (os != null) {
            if (existente != null) {
                var venda = repository.buscarVendaPorId(existente);
                if ("FINALIZADA".equals(venda.getStatus())) return venda;
            }
            var anterior = repository.buscarPreparacaoOs(os);
            if (anterior != null && "FINALIZADA".equals(anterior.getStatus())) return anterior;
            preparacao = prepararItensOs(os, request);
            if (preparacao.getTotal_geral().signum() == 0) {
                if (request.getPagamentos()!=null && !request.getPagamentos().isEmpty()) {
                    throw new DefaultErrorException("Uma OS sem valor a cobrar não recebe pagamentos.",HttpStatus.BAD_REQUEST);
                }
                preparacao.setStatus("FINALIZADA");
                repository.salvarPreparacaoOs(preparacao);
                repository.concluirOsSemVenda(os,existente);
                atualizacoes.ordem(os);
                return preparacao;
            }
            repository.salvarPreparacaoOs(preparacao);
        }
        if (existente != null) {
            var previa = repository.buscarVendaPorId(existente);
            if (!"RASCUNHO".equals(previa.getStatus())) return previa;

            var atualizar = new AtualizarVendaRequest();
            org.springframework.beans.BeanUtils.copyProperties(request, atualizar);
            atualizar.setId_venda(existente);
            return atualizarVenda(atualizar, true);
        }
        if(os!=null){var origem=repository.buscarOrigem("AVULSO",os);request.setCliente_nome(origem.getClienteNome());request.setCliente_documento(origem.getClienteDocumento());}
		List<OrcamentoItemResponse> itensNormalizados = preparacao == null ? normalizarItens(request.getItens()) : preparacao.getItens();
		BigDecimal subtotal = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_total)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoItens = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_desconto)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoFinanceiro = monetary(request.getDesconto_financeiro());
		BigDecimal totalDesconto = descontoItens.add(descontoFinanceiro).setScale(2, RoundingMode.HALF_UP);
		BigDecimal totalAcrescimo = os == null ? ZERO : monetary(request.getAcrescimo_financeiro());
        if (totalAcrescimo.signum() < 0) throw new DefaultErrorException("Acréscimo inválido.", HttpStatus.BAD_REQUEST);
        BigDecimal totalGeral = subtotal.subtract(descontoFinanceiro).add(totalAcrescimo).setScale(2, RoundingMode.HALF_UP);
		if (totalGeral.compareTo(ZERO) < 0) {
			throw new DefaultErrorException("O desconto financeiro nao pode deixar o total da venda negativo.", HttpStatus.BAD_REQUEST);
		}
        if (totalGeral.signum()==0) throw new DefaultErrorException("Uma venda no PDV precisa ter valor positivo.",HttpStatus.BAD_REQUEST);
		validarRecebimentoOs(os,request.getPagamentos(),totalGeral);
        String origemTipo = os != null ? "OS" : "PDV";
		String clienteNome = os == null ? nomeClienteAvulso(request.getCliente_nome(), request.getCliente_documento())
                : java.util.Objects.requireNonNullElse(blankToNull(request.getCliente_nome()), "Cliente nao informado");

		var momento = iniciarVendaNoCaixa();
        int idVenda = repository.inserirVendaDireta(
				origemTipo,
				clienteNome,
				blankToNull(request.getCliente_documento()),
				normalizarFormaPagamento(request.getForma_pagamento()),
				subtotal,
				totalDesconto,
				totalAcrescimo,
				totalGeral,
				blankToNull(request.getObservacoes()),
				"FINALIZADA",
				currentUserService.buscarIdUsuarioAtual());
		if(os!=null)repository.vincularVendaOs(idVenda,os);
        repository.definirDataVenda(idVenda,momento);
        if(os==null)clienteService.salvarOuAtualizar(montarCliente(clienteNome, blankToNull(request.getCliente_documento()),
				request.getCep(), request.getEndereco(), request.getNumero(), request.getComplemento(), request.getBairro(),
				request.getCidade(), request.getUf(), request.getTelefone(), request.getCelular(), request.getEmail(),
				request.getContato()));

		for (OrcamentoItemResponse item : itensNormalizados) {
			repository.inserirItemVenda(idVenda, item);
		}

		if (request.getPagamentos() != null) {
			for (var pagamento : PagamentosUtils.descontarTroco(request.getPagamentos(), totalGeral)) {
				registrarPagamento(idVenda, pagamento.pagamento(), pagamento.troco(), momento);
			}
		}

		Map<String, Object> payloadVenda = new LinkedHashMap<>();
		payloadVenda.put("vendaId", idVenda);
		payloadVenda.put("clienteNome", clienteNome);
		payloadVenda.put("origemTipo", origemTipo);
		payloadVenda.put("totalGeral", totalGeral);
		adicionarUsuarioAoPayload(payloadVenda);
		repository.registrarEventoOutbox("VENDA", idVenda, "VENDA_GERADA", payloadVenda);

		if (os != null) {
            repository.ajustarEstoqueOs(idVenda, List.of(), itensNormalizados);
            repository.concluirOsPaga(os);
            atualizacoes.ordem(os);
        }
        return repository.buscarVendaPorId(idVenda);
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrcamentoResponse rejeitarOrcamento(RejeitarOrcamentoRequest request) {
        OrcamentoResponse orcamento = bloquearOrcamentoParaAlteracao(request.getId_orcamento());
		if ("APROVADO".equalsIgnoreCase(orcamento.getStatus())) {
			throw new DefaultErrorException("Orcamentos aprovados nao podem ser rejeitados.", HttpStatus.BAD_REQUEST);
		}
		if ("REJEITADO".equalsIgnoreCase(orcamento.getStatus())) {
			return orcamento;
		}

		if (orcamento.getId_ordem_servico() != null) {
            if (blankToNull(request.getMotivo()) == null) {
                throw new DefaultErrorException("Informe a justificativa para rejeitar o orçamento da OS.", HttpStatus.BAD_REQUEST);
            }
            repository.finalizarOsPorRejeicao(orcamento.getId_ordem_servico(), orcamento.getId(), request.getMotivo().trim());
        }
        String motivoRejeicao = blankToNull(request.getMotivo()) != null
				? request.getMotivo().trim()
				: "Orcamento rejeitado.";
		String observacoesAtualizadas = appendObservacao(orcamento.getObservacoes(), "Orcamento rejeitado. Motivo: " + motivoRejeicao);

		repository.rejeitarOrcamento(orcamento.getId(), observacoesAtualizadas);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orcamentoId", orcamento.getId());
		payload.put("status", "REJEITADO");
		payload.put("motivo", motivoRejeicao);
		payload.put("origemTipo", orcamento.getOrigem_tipo());
		payload.put("origemId", orcamento.getId_chamado() != null
				? orcamento.getId_chamado()
				: orcamento.getId_manutencao() != null
						? orcamento.getId_manutencao()
						: orcamento.getId_ordem_servico());
		adicionarUsuarioAoPayload(payload);
		repository.registrarEventoOutbox("ORCAMENTO", orcamento.getId(), "ORCAMENTO_REJEITADO", payload);
		notificacaoService.notificarAlteracao("ORCAMENTO", orcamento.getId(), "rejeitou");
        sinalizarOrcamentoOs(orcamento);

		return repository.buscarOrcamentoPorId(orcamento.getId());
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrcamentoResponse reabrirOrcamento(ReabrirOrcamentoRequest request) {
        OrcamentoResponse orcamento = bloquearOrcamentoParaAlteracao(request.getId_orcamento());
		if (!"REJEITADO".equalsIgnoreCase(orcamento.getStatus()) && !"APROVADO".equalsIgnoreCase(orcamento.getStatus())) {
			return orcamento;
		}
		if ("PDV".equalsIgnoreCase(orcamento.getOrigem_tipo())) {
			throw new DefaultErrorException("Orcamentos de PDV nao podem ser reabertos por este fluxo.",
					HttpStatus.BAD_REQUEST);
		}

		return registrarReabertura(orcamento);
    }

    @Override
    @Transactional
    public void retomarOrcamentoOs(int os, boolean aprovar) {
        Integer id = repository.buscarUltimoIdOrcamentoPorOrigemQualquerStatus("AVULSO", os);
        if (id == null) return;
        var orcamento = bloquearOrcamentoParaAlteracao(id);
        if (!"REABERTO".equals(orcamento.getStatus())) {
            registrarReabertura(orcamento);
        }
        if (aprovar) aprovarOrcamentoOs(id);
    }

    private OrcamentoResponse registrarReabertura(OrcamentoResponse orcamento) {
        String statusReaberto = "REABERTO";
		String observacoesAtualizadas = appendObservacao(orcamento.getObservacoes(), "Orcamento reaberto.");
		repository.reabrirOrcamento(orcamento.getId(), statusReaberto, observacoesAtualizadas);

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orcamentoId", orcamento.getId());
		payload.put("status", statusReaberto);
		payload.put("origemTipo", orcamento.getOrigem_tipo());
		payload.put("origemId", orcamento.getId_chamado() != null
				? orcamento.getId_chamado()
				: orcamento.getId_manutencao() != null
						? orcamento.getId_manutencao()
						: orcamento.getId_ordem_servico());
		adicionarUsuarioAoPayload(payload);
		repository.registrarEventoOutbox("ORCAMENTO", orcamento.getId(), "ORCAMENTO_REABERTO", payload);
		notificacaoService.notificarAlteracao("ORCAMENTO", orcamento.getId(), "reabriu");
        sinalizarOrcamentoOs(orcamento);

		return repository.buscarOrcamentoPorId(orcamento.getId());
	}

    private void sinalizarOrcamentoOs(OrcamentoResponse orcamento) {
        if (orcamento.getId_ordem_servico() != null) atualizacoes.ordem(orcamento.getId_ordem_servico());
    }

    private void validarOsParaOrcamento(int os, int estado) {
        if (estado == 4 || estado == 6 || repository.possuiVendaFinalizada(os)) {
            throw new DefaultErrorException("A OS esta cancelada, concluida ou possui venda finalizada.", HttpStatus.CONFLICT);
        }
    }

    private OrcamentoResponse bloquearOrcamentoParaAlteracao(int id) {
        OrcamentoResponse orcamento = repository.buscarOrcamentoPorId(id);
        if (orcamento.getId_ordem_servico() != null) {
            int os = orcamento.getId_ordem_servico();
            validarOsParaOrcamento(os, repository.bloquearOs(os));
        } else if (orcamento.getId_chamado() != null) {
            throw new DefaultErrorException("O orcamento de atendimento deve ser vinculado a uma OS.", HttpStatus.CONFLICT);
        }
        repository.bloquearOrcamento(id);
        return repository.buscarOrcamentoPorId(id);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrcamentoResponse aprovarOrcamentoOs(int id) {
        var orcamento = bloquearOrcamentoParaAlteracao(id);
        if (orcamento.getId_ordem_servico() == null) {
            throw new DefaultErrorException("Este orcamento nao pertence a uma OS.", HttpStatus.CONFLICT);
        }
        validarOrcamentoEditavel(orcamento);
        if (orcamento.getItens().isEmpty()) {
            throw new DefaultErrorException("Adicione itens antes de aprovar o orcamento.", HttpStatus.BAD_REQUEST);
        }
        repository.aprovarOrcamento(id, LocalDateTime.now());
        repository.registrarEventoOutbox("ORCAMENTO", id, "ORCAMENTO_APROVADO",
                Map.of("orcamentoId", id, "status", "APROVADO", "origemTipo", "AVULSO", "origemId", orcamento.getId_ordem_servico()));
        notificacaoService.notificarAlteracao("ORCAMENTO", id, "aprovou");
        sinalizarOrcamentoOs(orcamento);
        return repository.buscarOrcamentoPorId(id);
    }

	@Override
	@Transactional(readOnly = true)
	public VendaResponse buscarVendaPorId(int id) {
		return repository.buscarVendaPorId(id);
	}

	@Override
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public VendaResponse atualizarVenda(AtualizarVendaRequest request) {
        return atualizarVenda(request, false);
    }

    private VendaResponse atualizarVenda(AtualizarVendaRequest request, boolean finalizarRascunho) {
        VendaResponse referencia = repository.buscarVendaPorId(request.getId_venda());
        prepararVendaOs(referencia.getId_ordem_servico());
        repository.bloquearVenda(referencia.getId());
        VendaResponse venda = repository.buscarVendaPorId(referencia.getId());
		if ("CANCELADA".equals(venda.getStatus())) {
            throw new DefaultErrorException("A venda foi cancelada junto com a OS.", HttpStatus.CONFLICT);
        }
        if ("RASCUNHO".equals(venda.getStatus()) && !finalizarRascunho) {
            throw new DefaultErrorException("Finalize o rascunho pela venda vinculada na OS.", HttpStatus.CONFLICT);
        }
        var momento = iniciarVendaNoCaixa();
        if (!finalizarRascunho && venda.getData_venda()!=null && !momento.toLocalDate().equals(venda.getData_venda().toLocalDate())) {
            throw new DefaultErrorException("A venda pertence ao caixa de outro dia.", HttpStatus.CONFLICT);
        }
        boolean possuiPagamentosRegistrados = repository.existePagamentoVenda(venda.getId());

		List<OrcamentoItemResponse> itensNormalizados = venda.getId_ordem_servico() == null
                ? normalizarItens(request.getItens()) : itensDaOs(venda.getId_ordem_servico(),request.getItens());
		BigDecimal subtotal = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_total)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoItens = itensNormalizados.stream()
				.map(OrcamentoItemResponse::getValor_desconto)
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal descontoFinanceiro = monetary(request.getDesconto_financeiro());
		BigDecimal totalDesconto = descontoItens.add(descontoFinanceiro).setScale(2, RoundingMode.HALF_UP);
		BigDecimal totalAcrescimo = venda.getId_ordem_servico() == null ? ZERO : monetary(request.getAcrescimo_financeiro());
        if (totalAcrescimo.signum() < 0) throw new DefaultErrorException("Acréscimo inválido.", HttpStatus.BAD_REQUEST);
        BigDecimal totalGeral = subtotal.subtract(descontoFinanceiro).add(totalAcrescimo).setScale(2, RoundingMode.HALF_UP);
		if (totalGeral.compareTo(ZERO) < 0) {
			throw new DefaultErrorException("O desconto financeiro nao pode deixar o total da venda negativo.", HttpStatus.BAD_REQUEST);
		}
        if (totalGeral.signum()==0) throw new DefaultErrorException("Cancele a venda existente antes de registrar uma OS sem cobrança.",HttpStatus.BAD_REQUEST);
		validarRecebimentoOs(venda.getId_ordem_servico(),request.getPagamentos(),totalGeral);
        if (possuiPagamentosRegistrados) {
			if (request.getPagamentos() == null || request.getPagamentos().isEmpty()) {
				throw new DefaultErrorException(
						"Informe os pagamentos atualizados para editar uma venda que ja possui recebimentos.",
						HttpStatus.BAD_REQUEST);
			}

			BigDecimal totalPagoInformado = PagamentosUtils.descontarTroco(request.getPagamentos(), totalGeral).stream()
					.map(item -> item.pagamento().getValor_pago())
					.map(this::monetary)
					.reduce(ZERO, BigDecimal::add)
					.setScale(2, RoundingMode.HALF_UP);
			if (totalPagoInformado.compareTo(totalGeral) != 0) {
				throw new DefaultErrorException(
						"O total pago informado deve ser igual ao total atualizado da venda.",
						HttpStatus.BAD_REQUEST);
			}
		}

		if(venda.getId_ordem_servico()!=null)repository.ajustarEstoqueOs(venda.getId(),venda.getItens(),itensNormalizados);
        repository.removerItensVenda(venda.getId());
		for (OrcamentoItemResponse item : itensNormalizados) {
			repository.inserirItemVenda(venda.getId(), item);
		}

		String clienteNome = blankToNull(request.getCliente_nome()) != null ? request.getCliente_nome().trim() : venda.getCliente_nome();
		String clienteDocumento = blankToNull(request.getCliente_documento());
		repository.atualizarVenda(venda.getId(),
				clienteNome,
				clienteDocumento,
				normalizarFormaPagamento(request.getForma_pagamento()),
				subtotal,
				totalDesconto,
				totalAcrescimo,
				totalGeral,
				blankToNull(request.getObservacoes()));
		if(venda.getId_ordem_servico()==null)clienteService.salvarOuAtualizar(montarCliente(clienteNome, clienteDocumento,
				request.getCep(), request.getEndereco(), request.getNumero(), request.getComplemento(), request.getBairro(),
				request.getCidade(), request.getUf(), request.getTelefone(), request.getCelular(), request.getEmail(),
				request.getContato()));

		repository.removerPagamentosVenda(venda.getId());
		if (request.getPagamentos() != null) {
			for (var pagamento : PagamentosUtils.descontarTroco(request.getPagamentos(), totalGeral)) {
				registrarPagamento(venda.getId(), pagamento.pagamento(), pagamento.troco(), momento);
			}
		}

		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("vendaId", venda.getId());
		payload.put("clienteNome", clienteNome);
		payload.put("formaPagamento", normalizarFormaPagamento(request.getForma_pagamento()));
		payload.put("totalGeral", totalGeral);
		payload.put("quantidadeItens", itensNormalizados.size());
		adicionarUsuarioAoPayload(payload);
		if ("RASCUNHO".equals(venda.getStatus())) {
            repository.finalizarRascunho(venda.getId());
            repository.definirDataVenda(venda.getId(),momento);
        }
        repository.registrarEventoOutbox("VENDA", venda.getId(), "RASCUNHO".equals(venda.getStatus())?"VENDA_GERADA":"VENDA_ATUALIZADA", payload);
		notificacaoService.notificarAlteracao("VENDA", venda.getId(), "atualizou");

		if (venda.getId_ordem_servico() != null) {
            repository.concluirOsPaga(venda.getId_ordem_servico());
            atualizacoes.ordem(venda.getId_ordem_servico());
        }
        return repository.buscarVendaPorId(venda.getId());
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, Object> listarVendasPorPagina(int limit, int page, String pesquisa, PeriodoListagem periodo) {
		return repository.listarVendasPorPagina(normalizarLimite(limit), normalizarPagina(page), pesquisa, periodo);
	}

	@Override
	@Transactional(readOnly = true)
	public CaixaResumoDiaResponse buscarResumoCaixaDia() {
		LocalDate hoje = agoraCaixa().toLocalDate();
		return CaixaResumoDiaResponse.builder()
				.data_referencia(hoje)
                .fechado(repository.caixaFechado(hoje))
                .pendentes(repository.caixasPendentes(hoje))
				.resumo(repository.listarResumoCaixaDia(hoje))
				.fechamentos(repository.listarFechamentosCaixa())
				.build();
	}

	@Override
	@Transactional(readOnly=true)
    public List<CaixaResumoPagamentoResponse> conferirPendente(LocalDate dia) {
        if (!dia.isBefore(agoraCaixa().toLocalDate()) || repository.caixaFechado(dia))
            throw new DefaultErrorException("Este caixa não está pendente.",HttpStatus.CONFLICT);
        return repository.listarResumoCaixaDia(dia);
    }

    @Override
    @Transactional(readOnly = true)
    public HistoricoCaixaResponse historicoCaixa(LocalDate dia) {
        return repository.historicoCaixa(dia);
    }

    @Override
    public List<ContagemDinheiro> contagem() {
        return repository.contagem();
    }

    @Override
    @Transactional
    public void salvarContagem(List<ContagemDinheiro> itens) {
        var atuais = repository.contagem();
        if (itens == null || itens.size() != atuais.size() || itens.stream().anyMatch(i ->
                i == null || i.quantidade() == null || i.quantidade() < 0 || i.quantidade() > 999999999)
                || atuais.stream().anyMatch(a -> itens.stream().noneMatch(i ->
                    a.tipo().equals(i.tipo()) && a.centavos() == i.centavos()))) {
            throw new DefaultErrorException("Contagem inválida ou incompleta.", HttpStatus.BAD_REQUEST);
        }
        repository.salvarContagem(itens);
    }

    private LocalDateTime agoraCaixa() {
        return LocalDateTime.now(java.time.ZoneId.of("America/Sao_Paulo"));
    }

    private LocalDateTime iniciarVendaNoCaixa() {
        var agora = agoraCaixa();
        if (repository.bloquearCaixa(agora.toLocalDate(),currentUserService.buscarIdUsuarioAtual(),agora))
            throw new DefaultErrorException("Caixa fechado. Reabra o caixa de hoje para realizar vendas.",HttpStatus.CONFLICT);
        validarPendenciasCaixa(agora.toLocalDate());
        return agora;
    }

    @Override
    @Transactional(readOnly = true)
    public void validarPendenciasCaixa() {
        validarPendenciasCaixa(agoraCaixa().toLocalDate());
    }

    private void validarPendenciasCaixa(LocalDate hoje) {
        var pendentes = repository.caixasPendentes(hoje);
        if (!pendentes.isEmpty()) {
            var dia = pendentes.get(0).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            throw new DefaultErrorException("Caixa pendente. Finalize o caixa de " + dia
                    + " antes de realizar uma nova venda.", HttpStatus.CONFLICT);
        }
    }

    @Override
    @Transactional
    public void reabrirCaixa(LocalDate dia) {
        var agora = agoraCaixa();
        if (!agora.toLocalDate().equals(dia))
            throw new DefaultErrorException("Somente o caixa de hoje pode ser reaberto.",HttpStatus.CONFLICT);
        if (!repository.reabrirCaixa(dia,currentUserService.buscarIdUsuarioAtual(),agora))
            throw new DefaultErrorException("O caixa já está aberto.",HttpStatus.CONFLICT);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CaixaFechamentoResponse fecharCaixa(FecharCaixaRequest request) {
		FecharCaixaRequest requestNormalizado = request == null ? new FecharCaixaRequest() : request;
		var agora = agoraCaixa();
        LocalDate dataReferencia = requestNormalizado.getData_referencia() == null
                ? agora.toLocalDate() : requestNormalizado.getData_referencia();
        if (dataReferencia.isAfter(agora.toLocalDate()))
            throw new DefaultErrorException("Não é possível fechar um caixa futuro.",HttpStatus.BAD_REQUEST);
        repository.bloquearCaixa(dataReferencia,currentUserService.buscarIdUsuarioAtual(),agora);
		List<CaixaResumoPagamentoResponse> resumo = repository.listarResumoCaixaDia(dataReferencia);
		BigDecimal valorEsperado = resumo.stream()
				.map(item -> monetary(item.getValor_recebido()))
				.reduce(ZERO, BigDecimal::add)
				.setScale(2, RoundingMode.HALF_UP);
		BigDecimal valorInformado = requestNormalizado.getValor_informado() == null
				? valorEsperado
				: monetary(requestNormalizado.getValor_informado());
		if (valorInformado.compareTo(ZERO) < 0) {
			throw new DefaultErrorException("Valor conferido nao pode ser negativo.", HttpStatus.BAD_REQUEST);
		}
		BigDecimal valorQuebra = valorInformado.subtract(valorEsperado).setScale(2, RoundingMode.HALF_UP);

		CaixaFechamentoResponse fechamento = repository.salvarFechamentoCaixa(dataReferencia, valorEsperado,
				valorInformado, valorQuebra, blankToNull(requestNormalizado.getObservacoes()),
				currentUserService.buscarIdUsuarioAtual());
		repository.substituirItensFechamentoCaixa(fechamento.getId(), resumo);
		fechamento.setItens(repository.listarItensFechamentoCaixa(fechamento.getId()));
		return fechamento;
	}

	private void registrarPagamento(int idVenda, PagamentoVendaRequest pagamentoRequest, BigDecimal troco, LocalDateTime momento) {
		BigDecimal valorPago = monetary(pagamentoRequest.getValor_pago());
		if (valorPago.signum() < 0 || (valorPago.signum() == 0 && troco.signum() == 0)) {
			throw new DefaultErrorException("Pagamento deve ser maior que zero.", HttpStatus.BAD_REQUEST);
		}
		LocalDateTime dataPagamento = pagamentoRequest.getData_pagamento() != null ? pagamentoRequest.getData_pagamento() : momento;
        if (!dataPagamento.toLocalDate().equals(momento.toLocalDate())) {
            throw new DefaultErrorException("O pagamento deve pertencer ao caixa de hoje.", HttpStatus.CONFLICT);
        }

		String codigoPagamento = gerarCodigo("PAG", idVenda);
		int idPagamento = repository.inserirPagamento(idVenda, codigoPagamento, dataPagamento,
				normalizarFormaPagamento(pagamentoRequest.getForma_pagamento()), valorPago, blankToNull(pagamentoRequest.getObservacoes()));

		if (troco.signum() > 0) repository.registrarTrocoPagamento(idPagamento, troco);

		Map<String, Object> payloadPagamento = new LinkedHashMap<>();
		payloadPagamento.put("vendaId", idVenda);
		payloadPagamento.put("pagamentoId", idPagamento);
		payloadPagamento.put("valorPago", valorPago);
		payloadPagamento.put("troco", troco);
		payloadPagamento.put("valorEntregue", valorPago.add(troco));
		adicionarUsuarioAoPayload(payloadPagamento);
		repository.registrarEventoOutbox("PAGAMENTO", idPagamento, "PAGAMENTO_REGISTRADO", payloadPagamento);
	}

	private void validarOrcamentoEditavel(OrcamentoResponse orcamento) {
		if ("APROVADO".equalsIgnoreCase(orcamento.getStatus())) {
			throw new DefaultErrorException("Orcamentos aprovados nao podem ser alterados.", HttpStatus.BAD_REQUEST);
		}
		if ("REJEITADO".equalsIgnoreCase(orcamento.getStatus())) {
			throw new DefaultErrorException("Orcamentos rejeitados nao podem ser alterados.", HttpStatus.BAD_REQUEST);
		}
	}

	private ClienteResponse montarCliente(String nome, String documento, String cep, String endereco, Integer numero,
			String complemento, String bairro, String cidade, String uf, String telefone, String celular,
			String email, String contato) {
		return ClienteResponse.builder()
				.nome(nome)
				.documento(documento)
				.cep(blankToNull(cep))
				.endereco(blankToNull(endereco))
				.numero(numero)
				.complemento(blankToNull(complemento))
				.bairro(blankToNull(bairro))
				.cidade(blankToNull(cidade))
				.uf(blankToNull(uf))
				.telefone(blankToNull(telefone))
				.celular(blankToNull(celular))
				.email(blankToNull(email))
				.contato(blankToNull(contato))
				.build();
	}

	private List<OrcamentoItemResponse> normalizarItens(List<OrcamentoItemRequest> itens) {
		List<OrcamentoItemResponse> resultado = new ArrayList<>();
		if (itens == null) {
			return resultado;
		}

		for (int index = 0; index < itens.size(); index++) {
			OrcamentoItemRequest item = itens.get(index);
			if (item == null) {
				continue;
			}
			if (blankToNull(item.getDescricao()) == null) {
				throw new DefaultErrorException("Descricao do item e obrigatoria.", HttpStatus.BAD_REQUEST);
			}
			String tipoItem = blankToNull(item.getTipo_item());
			if (tipoItem == null) {
				throw new DefaultErrorException("Tipo do item e obrigatorio.", HttpStatus.BAD_REQUEST);
			}

			BigDecimal quantidade = quantity(item.getQuantidade());
			if (quantidade.compareTo(ZERO_QUANTIDADE) <= 0) {
				throw new DefaultErrorException("Quantidade do item deve ser maior que zero.", HttpStatus.BAD_REQUEST);
			}
			BigDecimal valorUnitario = monetary(item.getValor_unitario());
			if (valorUnitario.compareTo(ZERO) < 0) {
				throw new DefaultErrorException("Valor unitario invalido.", HttpStatus.BAD_REQUEST);
			}
			BigDecimal percentualDesconto = percentage(item.getPercentual_desconto());
			BigDecimal valorBruto = quantidade.multiply(valorUnitario).setScale(2, RoundingMode.HALF_UP);
			BigDecimal valorDesconto = monetary(item.getValor_desconto());
			if (percentualDesconto.compareTo(ZERO) > 0 && valorDesconto.compareTo(ZERO) == 0) {
				valorDesconto = valorBruto.multiply(percentualDesconto)
						.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
			}
			if (valorDesconto.signum()<0 || valorDesconto.compareTo(valorBruto) > 0) {
				throw new DefaultErrorException("Desconto do item nao pode exceder o valor bruto.", HttpStatus.BAD_REQUEST);
			}
			BigDecimal valorTotal = valorBruto.subtract(valorDesconto).setScale(2, RoundingMode.HALF_UP);
			resultado.add(OrcamentoItemResponse.builder()
					.tipo_item(tipoItem.toUpperCase())
					.id_produto(item.getId_produto())
					.codigo_servico(item.getCodigo_servico())
					.descricao(item.getDescricao().trim())
					.quantidade(quantidade)
					.valor_unitario(valorUnitario)
					.percentual_desconto(percentualDesconto)
					.valor_desconto(valorDesconto)
					.desconto_definido(item.getDesconto_definido())
					.valor_total(valorTotal)
					.ordem(item.getOrdem() == null || item.getOrdem() < 1 ? index + 1 : item.getOrdem())
					.build());
		}
		return resultado;
	}

	private String gerarCodigo(String prefixo, long referencia) {
		return prefixo + "-" + referencia;
	}

	private String gerarCodigoSequencial(String prefixo, long sequencial) {
		return "%s-%06d".formatted(prefixo, sequencial);
	}

	private BigDecimal monetary(BigDecimal value) {
		return value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
	}

	private BigDecimal quantity(BigDecimal value) {
		return value == null ? ZERO_QUANTIDADE : value.setScale(3, RoundingMode.HALF_UP);
	}

	private BigDecimal percentage(BigDecimal value) {
		BigDecimal percentual = value == null ? ZERO : value.setScale(2, RoundingMode.HALF_UP);
		if (percentual.compareTo(BigDecimal.valueOf(100)) > 0 || percentual.compareTo(ZERO) < 0) {
			throw new DefaultErrorException("Percentual de desconto invalido.", HttpStatus.BAD_REQUEST);
		}
		return percentual;
	}

	private String blankToNull(String value) {
		return value == null || value.trim().isEmpty() ? null : value.trim();
	}

	private String normalizarFormaPagamento(String value) {
		String forma = blankToNull(value);
		return "CARTAO".equalsIgnoreCase(forma) ? "CARTAO_CREDITO" : forma;
	}

	private int normalizarOrigemId(Integer origemId) {
		if (origemId == null || origemId <= 0) {
			throw new DefaultErrorException("Informe a origem do orcamento.", HttpStatus.BAD_REQUEST);
		}
		return origemId;
	}

	private String nomeClienteAvulso(String nome, String documento) {
        String informado = blankToNull(nome);
        if (blankToNull(documento) != null) return informado != null ? informado : "Cliente nao informado";
        if (informado != null && !"Consumidor final".equalsIgnoreCase(informado)) return informado;
        var padrao = clienteService.buscarPorId(6);
        if (padrao != null && "Consumidor final".equalsIgnoreCase(padrao.getNome()) && blankToNull(padrao.getDocumento()) == null)
            return padrao.getNome();
        return "Consumidor final";
    }

    private String resolverClienteNome(OrcamentoResponse orcamento, AtualizarItensOrcamentoRequest request) {
		if ("LIVRE".equalsIgnoreCase(orcamento.getOrigem_tipo()) || "PDV".equalsIgnoreCase(orcamento.getOrigem_tipo())) {
			String clienteNome = blankToNull(request.getCliente_nome());
			return nomeClienteAvulso(clienteNome, request.getCliente_documento());
		}
		return orcamento.getCliente_nome();
	}

	private String resolverClienteDocumento(OrcamentoResponse orcamento, AtualizarItensOrcamentoRequest request) {
		if ("LIVRE".equalsIgnoreCase(orcamento.getOrigem_tipo()) || "PDV".equalsIgnoreCase(orcamento.getOrigem_tipo())) {
			return blankToNull(request.getCliente_documento());
		}
		return orcamento.getCliente_documento();
	}

	private String resolverStatus(OrcamentoResponse orcamento, AtualizarItensOrcamentoRequest request,
			List<OrcamentoItemResponse> itensNormalizados) {
		return "REABERTO".equalsIgnoreCase(orcamento.getStatus()) ? "REABERTO" : "ABERTO";
	}

	private String appendObservacao(String atual, String novaLinha) {
		String conteudo = blankToNull(novaLinha);
		if (conteudo == null) {
			return atual;
		}
		String base = blankToNull(atual);
		if (base == null) {
			return conteudo;
		}
		return base + System.lineSeparator() + System.lineSeparator() + conteudo;
	}

	private void adicionarUsuarioAoPayload(Map<String, Object> payload) {
		String usuarioChave = usuarioChaveAtual();
		if (usuarioChave != null) {
			payload.put("usuarioChave", usuarioChave);
		}
	}

	private String usuarioChaveAtual() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getPrincipal() == null) {
			return null;
		}

		Object principal = authentication.getPrincipal();
		if (principal instanceof String usuario && !usuario.isBlank() && !"anonymousUser".equalsIgnoreCase(usuario)) {
			return usuario;
		}

		return null;
	}

	private int normalizarLimite(int limit) {
		if (limit <= 0) {
			return 10;
		}
		return Math.min(limit, 100);
	}

	private int normalizarPagina(int page) {
		return Math.max(1, page);
	}
}

