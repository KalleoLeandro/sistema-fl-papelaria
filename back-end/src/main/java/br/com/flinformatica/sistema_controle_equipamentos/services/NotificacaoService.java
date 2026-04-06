package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.util.List;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.NotificacaoResponse;

public interface NotificacaoService {

	void notificarAlteracao(String tipoRegistro, long registroId, String acao);

	List<NotificacaoResponse> listarMinhas(int limite);

	long contarNaoLidas();

	void marcarComoLida(String id);

	void marcarTodasComoLidas();
}
