package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.*;
import java.math.BigDecimal;
import java.sql.DriverManager;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

@EnabledIfEnvironmentVariable(named="CAIXA_TEST_MYSQL_URL", matches=".+")
class CaixaMySqlIntegrationTest {
    @Test
    void resumeRecebimentoLiquidoETrocoSemDuplicarEGravaSnapshot() throws Exception {
        // Banco exclusivo de teste; não modifica registros da aplicação.
        try (var connection = DriverManager.getConnection(System.getenv("CAIXA_TEST_MYSQL_URL"),
                "root", System.getenv().getOrDefault("CAIXA_TEST_MYSQL_PASSWORD", "root"))) {
            var source = new SingleConnectionDataSource(connection, true);
            var jdbc = new JdbcTemplate(source);
            String original = connection.getCatalog();
            String temporary = "caixa_test_" + java.util.UUID.randomUUID().toString().replace("-", "");
            jdbc.execute("CREATE DATABASE " + temporary);
            try {
            for (var table : new String[]{"vendas", "pagamentos", "ordens_servico", "ordem_servico_pagamentos", "caixa_fechamento_itens"}) {
                jdbc.execute("CREATE TABLE " + temporary + "." + table + " LIKE " + original + "." + table);
            }
            connection.setCatalog(temporary);
            var named = new NamedParameterJdbcTemplate(source);
            var repository = new FluxoComercialRepository(named, new com.fasterxml.jackson.databind.ObjectMapper());
            var avulsoRepository = new AvulsoRepository(named);
            jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,status,total_geral,forma_pagamento,data_venda) VALUES(1,'PDV','Teste','FINALIZADA',100,'MULTIPLO','2026-10-25 10:00:00')");
            var dataPagamento = java.time.LocalDateTime.of(2026,10,26,10,0);
            int pagamento = repository.inserirPagamento(1,"TESTE",dataPagamento,"DINHEIRO",new BigDecimal("80.00"),null);
            repository.registrarTrocoPagamento(pagamento,new BigDecimal("20.00"));
            repository.inserirPagamento(1,"TESTE-PIX",dataPagamento,"PIX",new BigDecimal("20.00"),null);
            jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,status,total_geral,forma_pagamento,data_venda) VALUES(2,'PDV','Legado','FINALIZADA',30,'PIX','2026-10-26 10:00:00')");
            jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,status,total_geral,forma_pagamento,data_venda) VALUES(3,'ATENDIMENTO','Orcamento','FINALIZADA',25,'PIX','2026-10-25 10:00:00')");
            jdbc.update("INSERT INTO pagamentos(id_venda,forma_pagamento,valor_pago,data_pagamento) VALUES(3,'PIX',25,'2026-10-26 10:00:00')");
            jdbc.update("INSERT INTO ordens_servico(id,id_cliente,executores,descricao,status_atendimento,total,forma_pagamento) VALUES(1,1,'[]','Teste',6,100,'MULTIPLO')");
            int pagamentoAvulso = avulsoRepository.inserirPagamentoAvulso(1,"TESTE-OS",dataPagamento,"DINHEIRO",new BigDecimal("50.00"),null);
            avulsoRepository.registrarTrocoPagamento(pagamentoAvulso,new BigDecimal("10.00"));
            jdbc.update("UPDATE ordens_servico SET desconto_recebimento=10 WHERE id=1");
            avulsoRepository.inserirPagamentoAvulso(1,"TESTE-OS-PIX",dataPagamento,"PIX",new BigDecimal("40.00"),null);
            // Finalizado sem receber nao entra no caixa, nem gera recebimento pelo total da OS.
            jdbc.update("INSERT INTO ordens_servico(id,id_cliente,executores,descricao,status_atendimento,total,data_fim) VALUES(2,1,'[]','Sem recebimento',3,500,'2026-10-25 10:00:00')");
            var resumo = repository.listarResumoCaixaDia(LocalDate.of(2026,10,26));
            var cash = resumo.stream().filter(r -> r.getForma_pagamento().equals("DINHEIRO")).findFirst().orElseThrow();
            assertEquals(new BigDecimal("130.00"), cash.getValor_recebido());
            assertEquals(new BigDecimal("160.00"), cash.getValor_entregue());
            assertEquals(new BigDecimal("30.00"), cash.getValor_troco());
            assertEquals(new BigDecimal("115.00"), resumo.stream().filter(r -> r.getForma_pagamento().equals("PIX")).findFirst().orElseThrow().getValor_recebido());
            assertTrue(repository.listarResumoCaixaDia(LocalDate.of(2026,10,25)).isEmpty());
            // Reabrir/cancelar uma OS nao desfaz o dinheiro efetivamente recebido.
            jdbc.update("UPDATE ordens_servico SET status_atendimento=2 WHERE id=1");
            assertEquals(new BigDecimal("245.00"), repository.listarResumoCaixaDia(LocalDate.of(2026,10,26)).stream().map(r -> r.getValor_recebido()).reduce(BigDecimal.ZERO,BigDecimal::add));
            jdbc.update("UPDATE ordens_servico SET status_atendimento=4 WHERE id=1");
            assertEquals(new BigDecimal("245.00"), repository.listarResumoCaixaDia(LocalDate.of(2026,10,26)).stream().map(r -> r.getValor_recebido()).reduce(BigDecimal.ZERO,BigDecimal::add));
            repository.substituirItensFechamentoCaixa(999, resumo);
            var snapshot = repository.listarItensFechamentoCaixa(999);
            assertEquals(new BigDecimal("30.00"), snapshot.stream().map(r -> r.getValor_troco()).reduce(BigDecimal.ZERO,BigDecimal::add));
            assertEquals(new BigDecimal("245.00"), snapshot.stream().map(r -> r.getValor_recebido()).reduce(BigDecimal.ZERO,BigDecimal::add));
            } finally {
                connection.setCatalog(original);
                jdbc.execute("DROP DATABASE " + temporary);
            }
        }
    }
}
