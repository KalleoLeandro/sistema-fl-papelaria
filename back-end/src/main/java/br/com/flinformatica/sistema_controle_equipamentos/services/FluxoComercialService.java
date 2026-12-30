package br.com.flinformatica.sistema_controle_equipamentos.services;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ContagemDinheiro;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.HistoricoCaixaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoPdvRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaFechamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoDiaResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import java.util.Map;
import java.util.List;
import java.time.LocalDate;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.CaixaResumoPagamentoResponse;

public interface FluxoComercialService {
 VendaResponse salvarRascunhoOs(int id,CriarVendaRequest request);
 void retomarOrcamentoOs(int os, boolean aprovar);
 OrcamentoResponse aprovarOrcamentoOs(int id);
 VendaResponse buscarVendaPorOs(int id);
 boolean concluirChamadoSemCobranca(int id);

	OrcamentoResponse buscarOrcamentoPorId(int id);

	OrcamentoResponse buscarOrcamentoPorOrigem(String origemTipo, int origemId);

	Map<String, Object> listarOrcamentosPorPagina(int limit, int page, String pesquisa, String origemTipo, PeriodoListagem periodo);

	OrcamentoResponse criarOrcamento(CriarOrcamentoRequest request);

    OrcamentoResponse criarOrcamentoComItens(AtualizarItensOrcamentoRequest request);

	OrcamentoResponse criarOrcamentoPdv(CriarOrcamentoPdvRequest request);

	OrcamentoResponse atualizarItens(AtualizarItensOrcamentoRequest request);

	OrcamentoResponse rejeitarOrcamento(RejeitarOrcamentoRequest request);

	OrcamentoResponse reabrirOrcamento(ReabrirOrcamentoRequest request);

	VendaResponse aprovarOrcamento(AprovarOrcamentoRequest request);

	VendaResponse criarVenda(CriarVendaRequest request);

	VendaResponse buscarVendaPorId(int id);

	VendaResponse atualizarVenda(AtualizarVendaRequest request);

	Map<String, Object> listarVendasPorPagina(int limit, int page, String pesquisa, PeriodoListagem periodo);

	List<ContagemDinheiro> contagem();
    void salvarContagem(List<ContagemDinheiro> itens);

    HistoricoCaixaResponse historicoCaixa(LocalDate dia);

    CaixaResumoDiaResponse buscarResumoCaixaDia();
    void validarPendenciasCaixa();
    List<CaixaResumoPagamentoResponse> conferirPendente(LocalDate dia);
    void reabrirCaixa(LocalDate dia);

	CaixaFechamentoResponse fecharCaixa(FecharCaixaRequest request);
}

