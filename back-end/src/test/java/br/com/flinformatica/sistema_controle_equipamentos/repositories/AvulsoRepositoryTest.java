package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.KeyHolder;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AtualizarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.AvulsoResponse;

@ExtendWith(MockitoExtension.class)
class AvulsoRepositoryTest {

	@Mock
	private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private AvulsoRepository repository;

    @Test
    void devePersistirExecutorEmJsonCompativelComPesquisa() {
        repository.atribuirExecutor(15, 9, "Ana \"Silva\"");
        var params = org.mockito.ArgumentCaptor.forClass(MapSqlParameterSource.class);
        verify(namedParameterJdbcTemplate).update(eq("UPDATE ordens_servico SET executores = :executores WHERE id = :id"), params.capture());
        assertEquals(15, params.getValue().getValue("id"));
        assertEquals("[{\"id\":9,\"nome\":\"Ana \\\"Silva\\\"\",\"principal\":true}]", params.getValue().getValue("executores"));
    }

	@BeforeEach
	void setUp() {
		repository = new AvulsoRepository(namedParameterJdbcTemplate);
	}

	@Test
	void deveCadastrarAvulsoERetornarIdGerado() {
		CadastrarAvulsoRequest request = criarCadastroRequest();

		doAnswer(invocation -> {
			KeyHolder keyHolder = invocation.getArgument(2);
			keyHolder.getKeyList().add(Map.of("id", 5));
			return 1;
		}).when(namedParameterJdbcTemplate).update(anyString(), any(MapSqlParameterSource.class), any(KeyHolder.class),
				any(String[].class));

		int id = repository.cadastrar(request, 3);

		assertEquals(5, id);
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarAvulsosPorPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<AvulsoResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockAvulsoResumoResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(eq("SELECT COUNT(id) FROM ordens_servico WHERE 1=1"), any(MapSqlParameterSource.class),
				eq(Integer.class))).thenReturn(4);

		Map<String, Object> result = repository.listarPorPagina(10, 1, null);

		assertEquals(4, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveListarAvulsosPorAtributoEPagina() throws Exception {
		doAnswer(invocation -> {
			RowMapper<AvulsoResponse> rowMapper = invocation.getArgument(2);
			return List.of(rowMapper.mapRow(mockAvulsoResumoResultSet(), 1));
		}).when(namedParameterJdbcTemplate).query(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class));

		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), eq(Integer.class)))
				.thenReturn(1);

		Map<String, Object> result = repository.listarPorAtributoEPagina(10, 1, "Maria.*", "executor_externo", null);

		assertEquals(1, result.get("total"));
		assertEquals(1, ((List<?>) result.get("lista")).size());
	}

    @SuppressWarnings("unchecked")
    @Test
    void naoUsaDescricaoComoTituloNosDetalhes() throws Exception {
        ResultSet rs = mockAvulsoDetalheResultSet();
        when(rs.getString("titulo_chamado")).thenReturn(null);
        doAnswer(invocation -> {
            RowMapper<AvulsoResponse> mapper = invocation.getArgument(2);
            return mapper.mapRow(rs, 1);
        }).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
                any(RowMapper.class));
        AvulsoResponse os = repository.buscarPorId(1);
        assertEquals(null, os.getTitulo_chamado());
        assertEquals("Atendimento avulso", os.getDescricao());
        verify(rs, never()).getString("descricao_para_titulo");
    }

	@SuppressWarnings("unchecked")
	@Test
	void deveBuscarAvulsoPorIdComSucesso() throws Exception {
		doAnswer(invocation -> {
			RowMapper<AvulsoResponse> rowMapper = invocation.getArgument(2);
			return rowMapper.mapRow(mockAvulsoDetalheResultSet(), 1);
		}).when(namedParameterJdbcTemplate).queryForObject(anyString(), any(MapSqlParameterSource.class),
				any(RowMapper.class));

		AvulsoResponse result = repository.buscarPorId(1);

		assertNotNull(result);
		assertEquals(1, result.getId());
		assertEquals("Cliente Teste", result.getNome_cliente());
		assertEquals("REVISÃO DE REDE", result.getTitulo_chamado());
		assertEquals(180.0, result.getTotal());
        assertEquals("Laudo", result.getLaudo_tecnico());
        assertEquals("Solução", result.getSolucao_problema());
        assertEquals("Nota", result.getObservacoes_cliente());
        assertEquals("Criado", result.getObservacoes());
	}

	@Test
	void deveAtualizarAlterarStatusEExcluirAvulso() {
		AtualizarAvulsoRequest request = criarAtualizacaoRequest();

		repository.atualizar(request);
		repository.alterarStatus(1, 4, "cancelado", "Status atualizado");
		repository.excluir(1);

		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE ordens_servico set id_cliente = :id_cliente, id_empresa = :id_empresa, data_inicio = :data_inicio, data_fim = :data_fim,"
						+ " tipo_atendimento = :tipo_atendimento, executores = :executores, descricao = :descricao, laudo_tecnico = :laudo_tecnico, solucao_problema = :solucao_problema, observacoes_cliente = :observacoes_cliente, observacoes = :observacoes,"
						+ " deslocamento = :deslocamento, valor_deslocamento = :valor_deslocamento, total = :total,prioridade=COALESCE(:prioridade,prioridade) WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq(
				"UPDATE ordens_servico set status_alterado_em = CASE WHEN status_atendimento <> :status_atendimento THEN :agora ELSE status_alterado_em END, status_atendimento = :status_atendimento,  motivo_cancelamento = :motivo_cancelamento, observacoes = :observacoes WHERE id = :id"),
				any(MapSqlParameterSource.class));
		verify(namedParameterJdbcTemplate).update(eq("DELETE FROM ordens_servico WHERE id = :id"),
				any(MapSqlParameterSource.class));
	}

	@SuppressWarnings("unchecked")
	@Test
	void deveLancarNoContentQuandoAvulsoNaoEncontrado() {
		when(namedParameterJdbcTemplate.queryForObject(anyString(), any(MapSqlParameterSource.class), any(RowMapper.class)))
				.thenThrow(EmptyResultDataAccessException.class);

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.buscarPorId(90));

		assertEquals("Nenhum histórico encontrado.", ex.getMessage());
		assertEquals(HttpStatus.NO_CONTENT, ex.getStatus());
	}

	@Test
	void deveLancarErroQuandoExcluirFalhar() {
		doThrow(new DataAccessException("falha") {
			private static final long serialVersionUID = 1L;
		}).when(namedParameterJdbcTemplate).update(eq("DELETE FROM ordens_servico WHERE id = :id"),
				any(MapSqlParameterSource.class));

		DefaultErrorException ex = assertThrows(DefaultErrorException.class, () -> repository.excluir(2));

		assertEquals("Erro ao excluir o dado na base", ex.getMessage());
		assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatus());
	}

	private CadastrarAvulsoRequest criarCadastroRequest() {
		return new CadastrarAvulsoRequest("Cliente Teste", LocalDateTime.of(2026, 3, 21, 9, 0),
				LocalDateTime.of(2026, 3, 21, 11, 0), "FISICA", "123", "ISENTO", "Cliente Teste LTDA",
				"REMOTO", "Maria", "Atendimento avulso", "01001000", "Rua A", 10, "Casa", "Centro",
				"Sao Paulo", "SP", "1111-1111", "99999-9999", "cliente@teste.com", "Maria", "PIX", 1, 30.0, 180.0, "Criado", null);
	}

	private AtualizarAvulsoRequest criarAtualizacaoRequest() {
		return new AtualizarAvulsoRequest(1, "Cliente Teste", LocalDateTime.of(2026, 3, 21, 9, 0),
				LocalDateTime.of(2026, 3, 21, 11, 0), "FISICA", "123", "ISENTO", "Cliente Teste LTDA",
				"REMOTO", "Maria", "Atendimento avulso", "01001000", "Rua A", 10, "Casa", "Centro",
				"Sao Paulo", "SP", "1111-1111", "99999-9999", "cliente@teste.com", "Maria", "PIX", 1, 30.0, 180.0, "Atualizado", null, null, "MEDIA", "Laudo", "Solução", "Nota", null);
	}

	private ResultSet mockAvulsoResumoResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getInt("id")).thenReturn(1);
        when(rs.getString("prioridade")).thenReturn("MEDIA");
		when(rs.getString("nome_cliente")).thenReturn("Cliente Teste");
		when(rs.getString("cpf_cnpj")).thenReturn("123");
		when(rs.getString("forma_pagamento")).thenReturn("PIX");
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 9, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 11, 0)));
		when(rs.getString("executores")).thenReturn("Maria");
		when(rs.getInt("status_atendimento")).thenReturn(2);
		return rs;
	}

	private ResultSet mockAvulsoDetalheResultSet() throws Exception {
		ResultSet rs = mock(ResultSet.class);
		when(rs.getString("titulo_chamado")).thenReturn("REVISÃO DE REDE");
		when(rs.getInt("id")).thenReturn(1);
        when(rs.getString("prioridade")).thenReturn("MEDIA");
		when(rs.getString("nome_cliente")).thenReturn("Cliente Teste");
		when(rs.getString("cpf_cnpj")).thenReturn("123");
		when(rs.getString("forma_pagamento")).thenReturn("PIX");
		when(rs.getString("ie")).thenReturn("ISENTO");
		when(rs.getString("razao_social")).thenReturn("Cliente Teste LTDA");
		when(rs.getTimestamp("data_inicio")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 9, 0)));
		when(rs.getTimestamp("data_fim")).thenReturn(Timestamp.valueOf(LocalDateTime.of(2026, 3, 21, 11, 0)));
		when(rs.getString("tipo_pessoa")).thenReturn("FISICA");
		when(rs.getString("tipo_atendimento")).thenReturn("REMOTO");
		when(rs.getString("executores")).thenReturn("Maria");
		when(rs.getString("cep")).thenReturn("01001000");
		when(rs.getString("endereco")).thenReturn("Rua A");
		when(rs.getInt("numero")).thenReturn(10);
		when(rs.getString("complemento")).thenReturn("Casa");
		when(rs.getString("bairro")).thenReturn("Centro");
		when(rs.getString("cidade")).thenReturn("Sao Paulo");
		when(rs.getString("uf")).thenReturn("SP");
		when(rs.getString("telefone")).thenReturn("1111-1111");
		when(rs.getString("celular")).thenReturn("99999-9999");
		when(rs.getString("email")).thenReturn("cliente@teste.com");
		when(rs.getString("contato")).thenReturn("Maria");
		when(rs.getInt("status_atendimento")).thenReturn(2);
		when(rs.getString("motivo_cancelamento")).thenReturn(null);
		when(rs.getString("descricao")).thenReturn("Atendimento avulso");
        when(rs.getString("laudo_tecnico")).thenReturn("Laudo");
        when(rs.getString("solucao_problema")).thenReturn("Solução");
        when(rs.getString("observacoes_cliente")).thenReturn("Nota");
		when(rs.getString("observacoes")).thenReturn("Criado");
		when(rs.getInt("deslocamento")).thenReturn(1);
		when(rs.getDouble("valor_deslocamento")).thenReturn(30.0);
		when(rs.getDouble("total")).thenReturn(180.0);
		return rs;
	}
}
