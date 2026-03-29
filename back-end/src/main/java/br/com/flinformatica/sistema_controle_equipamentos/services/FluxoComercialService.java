package br.com.flinformatica.sistema_controle_equipamentos.services;

import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarItensOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AprovarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarOrcamentoPdvRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.ReabrirOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;
import java.util.Map;

public interface FluxoComercialService {

	void gerarOrcamentoParaOrigem(String origemTipo, int origemId);

	OrcamentoResponse buscarOrcamentoPorId(int id);

	OrcamentoResponse buscarOrcamentoPorOrigem(String origemTipo, int origemId);

	Map<String, Object> listarOrcamentosPorPagina(int limit, int page, String pesquisa, String origemTipo);

	OrcamentoResponse criarOrcamentoPdv(CriarOrcamentoPdvRequest request);

	OrcamentoResponse atualizarItens(AtualizarItensOrcamentoRequest request);

	OrcamentoResponse rejeitarOrcamento(RejeitarOrcamentoRequest request);

	OrcamentoResponse reabrirOrcamento(ReabrirOrcamentoRequest request);

	VendaResponse aprovarOrcamento(AprovarOrcamentoRequest request);

	VendaResponse buscarVendaPorId(int id);

	Map<String, Object> listarVendasPorPagina(int limit, int page, String pesquisa);
}

