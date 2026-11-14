package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;

public interface ClienteService {

	ClienteResponse buscarPorDocumento(String documento);
	ClienteResponse buscarPorDocumento(String documento, String tipoPessoa);
	ClienteResponse buscarPorId(int id);

	List<ClienteResponse> buscarPorNomeOuDocumento(String termo);
	List<ClienteResponse> buscarPorNomeOuDocumento(String termo, String tipoPessoa);

	void cadastrar(ClienteResponse cliente);
	void salvarOuAtualizar(ClienteResponse cliente);
	void atualizar(ClienteResponse cliente);
}
