package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;

public interface ClienteService {

	ClienteResponse buscarPorDocumento(String documento);

	List<ClienteResponse> buscarPorNomeOuDocumento(String termo);

	void salvarOuAtualizar(ClienteResponse cliente);
}
