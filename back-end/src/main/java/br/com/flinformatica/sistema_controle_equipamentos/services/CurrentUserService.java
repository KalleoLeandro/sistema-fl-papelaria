package br.com.flinformatica.sistema_controle_equipamentos.services;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ExecutorResponse;

public interface CurrentUserService {

	ExecutorResponse buscarUsuarioAtual();

	Integer buscarIdUsuarioAtual();
}
