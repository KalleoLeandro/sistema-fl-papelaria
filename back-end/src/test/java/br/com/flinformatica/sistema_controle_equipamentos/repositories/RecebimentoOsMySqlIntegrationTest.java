package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.sql.DriverManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.services.impl.AvulsoServiceImpl;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@EnabledIfEnvironmentVariable(named="OS_TEST_MYSQL_URL",matches=".+")
class RecebimentoOsMySqlIntegrationTest {
    private ConcluirAvulsoRequest recebimento() {
        var r=new ConcluirAvulsoRequest();r.setTotal_esperado(new BigDecimal("100.00"));
        r.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("70.00"),null),new PagamentoVendaRequest(null,"DINHEIRO",new BigDecimal("50.00"),null)));return r;
    }
    @Test void conclusaoERecebimentoSaoAtomicosETrocoEntraNoCaixa() throws Exception {
        try(var connection=DriverManager.getConnection(System.getenv("OS_TEST_MYSQL_URL"),"root","root")) {
            var source=new SingleConnectionDataSource(connection,true);var jdbc=new JdbcTemplate(source);
            String original=connection.getCatalog();String banco="os_recebimento_test_"+java.util.UUID.randomUUID().toString().replace("-","");
            jdbc.execute("CREATE DATABASE "+banco);
            try {
                for(String table:List.of("avulsos","avulso_pagamentos","clientes","empresas","vendas","pagamentos"))jdbc.execute("CREATE TABLE "+banco+"."+table+" LIKE "+original+"."+table);
                connection.setCatalog(banco);
                jdbc.update("INSERT INTO clientes(id,nome) VALUES(1,'Cliente teste')");
                jdbc.update("INSERT INTO avulsos(id,id_cliente,executores,descricao,status_atendimento,total) VALUES(1,1,'[]','OS teste',3,100),(2,1,'[]','Rollback',3,100),(3,1,'[]','Sem recebimento',3,100)");
                var named=new NamedParameterJdbcTemplate(source);var repo=new AvulsoRepository(named);var notificacao=mock(NotificacaoService.class);
                var service=new AvulsoServiceImpl(repo,mock(CurrentUserService.class),mock(ClienteService.class),mock(EmpresaRepository.class),notificacao);
                var tx=new TransactionTemplate(new DataSourceTransactionManager(source));
                tx.executeWithoutResult(status->service.concluir(1,recebimento()));
                assertEquals(6,repo.buscarPorId(1).getStatus_atendimento());
                assertEquals(new BigDecimal("100.00"),jdbc.queryForObject("SELECT SUM(valor_pago) FROM avulso_pagamentos WHERE id_avulso=1",BigDecimal.class));
                assertEquals(new BigDecimal("20.00"),jdbc.queryForObject("SELECT SUM(troco) FROM avulso_pagamentos WHERE id_avulso=1",BigDecimal.class));
                assertEquals("MULTIPLO",repo.buscarPorId(1).getForma_pagamento());
                assertThrows(DefaultErrorException.class,()->tx.executeWithoutResult(status->service.concluir(1,recebimento())));
                assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM avulso_pagamentos WHERE id_avulso=1",Integer.class));
                doThrow(new IllegalStateException("Falha simulada")).when(notificacao).notificarAlteracao("AVULSO",2,"concluiu");
                assertThrows(IllegalStateException.class,()->tx.executeWithoutResult(status->service.concluir(2,recebimento())));
                assertEquals(3,repo.buscarPorId(2).getStatus_atendimento());
                assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM avulso_pagamentos WHERE id_avulso=2",Integer.class));
                var caixa=new FluxoComercialRepository(named,new com.fasterxml.jackson.databind.ObjectMapper());
                var resumo=caixa.listarResumoCaixaDia(LocalDate.now(ZoneId.of("America/Sao_Paulo")));
                assertEquals(new BigDecimal("100.00"),resumo.stream().map(r->r.getValor_recebido()).reduce(BigDecimal.ZERO,BigDecimal::add));
                assertEquals(new BigDecimal("20.00"),resumo.stream().map(r->r.getValor_troco()).reduce(BigDecimal.ZERO,BigDecimal::add));
                var comDesconto=recebimento();comDesconto.setDesconto(new BigDecimal("10.00"));comDesconto.setObservacoes("Pagamento no balcao");
                comDesconto.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("90.00"),null)));
                tx.executeWithoutResult(status->service.concluir(3,comDesconto));
                var os=repo.buscarPorId(3);
                assertEquals(new BigDecimal("10.00"),os.getDesconto_recebimento());
                assertEquals("Pagamento no balcao",os.getObservacoes_recebimento());
                assertEquals(100.0,os.getTotal());assertEquals(6,os.getStatus_atendimento());
            } finally {connection.setCatalog(original);jdbc.execute("DROP DATABASE "+banco);}
        }
    }
}
