package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CriarVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.OrcamentoItemRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PagamentoVendaRequest;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.services.impl.FluxoComercialServiceImpl;

@EnabledIfEnvironmentVariable(named = "OS_TEST_MYSQL_URL", matches = ".+")
class VendaIdempotenciaMySqlIntegrationTest {
    @Test
    void gravaUmaVendaEPagamentoQuandoDuasRequisicoesUsamAMesmaChave() throws Exception {
        String url = System.getenv("OS_TEST_MYSQL_URL");
        var origem = new DriverManagerDataSource(url, "root", "root");
        String real;
        try (var conexao = origem.getConnection()) {
            real = conexao.getCatalog();
        }
        var admin = new JdbcTemplate(origem);
        String banco = "venda_idemp_test_" + UUID.randomUUID().toString().replace("-", "");
        admin.execute("CREATE DATABASE " + banco);
        try {
            for (String tabela : List.of("vendas", "venda_operacoes", "venda_itens", "pagamentos",
                    "outbox_eventos", "produtos", "orcamentos", "compras", "compra_itens")) {
                admin.execute("CREATE TABLE " + banco + "." + tabela + " LIKE " + real + "." + tabela);
            }
            var fonte = new DriverManagerDataSource(url, "root", "root");
            fonte.setCatalog(banco);
            var jdbc = new JdbcTemplate(fonte);
            var tx = new TransactionTemplate(new DataSourceTransactionManager(fonte));
            tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);

            var mapper = new ObjectMapper().findAndRegisterModules();
            var repositorio = new FluxoComercialRepository(new NamedParameterJdbcTemplate(jdbc), mapper);
            var usuario = mock(CurrentUserService.class);
            when(usuario.buscarIdUsuarioAtual()).thenReturn(1);
            var comercial = new FluxoComercialServiceImpl(repositorio, mock(ClienteService.class), usuario,
                    mock(NotificacaoService.class), mock(AtualizacoesService.class));
            var operacoes = new VendaOperacaoService(jdbc, mapper, usuario, comercial);
            String chave = UUID.randomUUID().toString();
            var gravacoes = new AtomicInteger();
            var vendaGravada = new CountDownLatch(1);
            var liberarCommit = new CountDownLatch(1);
            var segundaIniciada = new CountDownLatch(1);

            try (var executor = Executors.newFixedThreadPool(2)) {
                var primeira = executor.submit(() -> tx.execute(status -> {
                    var dados = venda("Cliente");
                    return operacoes.executar(chave, "CRIAR_OU_FINALIZAR", dados, () -> {
                        gravacoes.incrementAndGet();
                        var resultado = comercial.criarVenda(dados);
                        vendaGravada.countDown();
                        aguardar(liberarCommit);
                        return resultado;
                    });
                }));
                try {
                    aguardar(vendaGravada);
                    var segunda = executor.submit(() -> tx.execute(status -> {
                        var dados = venda("Cliente");
                        segundaIniciada.countDown();
                        return operacoes.executar(chave, "CRIAR_OU_FINALIZAR", dados, () -> {
                            gravacoes.incrementAndGet();
                            return comercial.criarVenda(dados);
                        });
                    }));
                    aguardar(segundaIniciada);
                    assertThrows(TimeoutException.class, () -> segunda.get(200, TimeUnit.MILLISECONDS));
                    liberarCommit.countDown();
                    int id = primeira.get(10, TimeUnit.SECONDS).getId();
                    assertEquals(id, segunda.get(10, TimeUnit.SECONDS).getId());
                    var repetida = tx.execute(status -> operacoes.executar(chave, "CRIAR_OU_FINALIZAR",
                            venda("Cliente"), () -> fail("Um retry nao deve chamar a gravacao.")));
                    assertEquals(id, repetida.getId());
                } finally {
                    liberarCommit.countDown();
                }
            }

            assertEquals(1, gravacoes.get());
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM vendas", Integer.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos", Integer.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM venda_operacoes", Integer.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM outbox_eventos WHERE event_type='VENDA_GERADA'", Integer.class));

            var conflito = assertThrows(DefaultErrorException.class, () -> tx.execute(status ->
                    operacoes.executar(chave, "CRIAR_OU_FINALIZAR", venda("Outro cliente"),
                            () -> fail("Uma chave ja confirmada nao aceita outros dados."))));
            assertEquals(HttpStatus.CONFLICT, conflito.getStatus());

            when(usuario.buscarIdUsuarioAtual()).thenReturn(2);
            var outroUsuario = assertThrows(DefaultErrorException.class, () -> tx.execute(status ->
                    operacoes.executar(chave, "CRIAR_OU_FINALIZAR", venda("Cliente"),
                            () -> fail("Outro usuario nao pode reutilizar a chave."))));
            assertEquals(HttpStatus.CONFLICT, outroUsuario.getStatus());

            String chaveFalha = UUID.randomUUID().toString();
            assertThrows(IllegalStateException.class, () -> tx.execute(status -> {
                var dados = venda("Nova venda");
                return operacoes.executar(chaveFalha, "CRIAR_OU_FINALIZAR", dados, () -> {
                    comercial.criarVenda(dados);
                    throw new IllegalStateException("Falha antes do commit");
                });
            }));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM venda_operacoes", Integer.class));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos", Integer.class));

            var nova = venda("Nova venda");
            tx.execute(status -> operacoes.executar(chaveFalha, "CRIAR_OU_FINALIZAR", nova, () -> comercial.criarVenda(nova)));
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM vendas", Integer.class));
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos", Integer.class));
            String chaveOs = UUID.randomUUID().toString();
            var resultadoOs = new br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse();
            resultadoOs.setId_ordem_servico(12);
            resultadoOs.setStatus("FINALIZADA");
            tx.execute(status -> operacoes.executar(chaveOs, "OS:12", nova, () -> resultadoOs));
            var repeticaoOs = tx.execute(status -> operacoes.executar(chaveOs, "OS:12", nova,
                    () -> fail("Uma conclusão sem venda também deve ser idempotente.")));
            assertEquals(12, repeticaoOs.getId_ordem_servico());
            assertEquals(0, repeticaoOs.getId());
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM vendas", Integer.class));
        } finally {
            admin.execute("DROP DATABASE " + banco);
        }
    }

    private static CriarVendaRequest venda(String cliente) {
        var dados = new CriarVendaRequest();
        dados.setOrigem_tipo("PDV");
        dados.setCliente_nome(cliente);
        dados.setForma_pagamento("PIX");
        dados.setItens(List.of(new OrcamentoItemRequest("SERVICO", null, null, "Servico",
                BigDecimal.ONE, BigDecimal.TEN, BigDecimal.ZERO, BigDecimal.ZERO, 1)));
        dados.setPagamentos(List.of(new PagamentoVendaRequest(null, "PIX", BigDecimal.TEN, null)));
        return dados;
    }

    private static void aguardar(CountDownLatch sinal) {
        try {
            assertTrue(sinal.await(10, TimeUnit.SECONDS));
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Teste interrompido", erro);
        }
    }
}
