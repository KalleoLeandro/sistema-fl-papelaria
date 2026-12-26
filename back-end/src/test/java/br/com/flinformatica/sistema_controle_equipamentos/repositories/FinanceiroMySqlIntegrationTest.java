package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@EnabledIfEnvironmentVariable(named="FINANCEIRO_TEST_MYSQL_URL",matches=".+")
class FinanceiroMySqlIntegrationTest {
 @Test void integraReceitasBaixasEstornosProjecaoEDreSemModificarDadosReais() throws Exception {
  try(var connection=DriverManager.getConnection(System.getenv("FINANCEIRO_TEST_MYSQL_URL"),"root",System.getenv().getOrDefault("FINANCEIRO_TEST_MYSQL_PASSWORD","root"))){
   var source=new SingleConnectionDataSource(connection,true);var jdbc=new JdbcTemplate(source);
   String original=connection.getCatalog(),temporario="financeiro_test_"+UUID.randomUUID().toString().replace("-","");
   jdbc.execute("CREATE DATABASE "+temporario);
   try {
    for(String tabela:List.of("financeiro_categorias","compras","os_preparacoes","financeiro_titulos","financeiro_baixas","financeiro_vencimentos","fornecedores","vendas","pagamentos","ordens_servico","ordem_servico_pagamentos","orcamentos","venda_itens","produtos","clientes","empresas"))jdbc.execute("CREATE TABLE "+temporario+"."+tabela+" LIKE "+original+"."+tabela);
    connection.setCatalog(temporario);
    String sql=Files.readString(Path.of("../db/init.sql"));sql=sql.substring(sql.indexOf("CREATE OR REPLACE VIEW financeiro_documentos"),sql.indexOf("CREATE TABLE IF NOT EXISTS compras"));
    for(String statement:sql.split(";"))if(!statement.isBlank())jdbc.execute(statement);
    var repository=new FinanceiroRepository(new NamedParameterJdbcTemplate(source));var usuario=mock(CurrentUserService.class);when(usuario.buscarIdUsuarioAtual()).thenReturn(1);
    var service=new FinanceiroService(repository,usuario);var tx=new TransactionTemplate(new DataSourceTransactionManager(source));
    LocalDate dia=LocalDate.of(2026,10,10),inicio=dia.withDayOfMonth(1),fim=dia.withDayOfMonth(31);
    jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,status,total_geral,total_desconto,forma_pagamento,data_venda) VALUES(1,'PDV','Teste','FINALIZADA',100,10,'MULTIPLO','2026-10-10 10:00:00')");
    jdbc.update("INSERT INTO pagamentos(id_venda,forma_pagamento,valor_pago,troco,data_pagamento) VALUES(1,'DINHEIRO',60,20,'2026-10-10 12:00:00')");
    assertMoney("40",repository.buscar("VENDA",1).getSaldo());
    var baixa=new FinanceiroBaixaRequest();baixa.setValor(new BigDecimal("40.00"));baixa.setData_pagamento(dia);baixa.setForma_pagamento("PIX");
    tx.execute(s->{service.baixar("VENDA",1,baixa);return null;});
    assertEquals("QUITADO",repository.buscar("VENDA",1).getSituacao());
    assertThrows(DefaultErrorException.class,()->service.baixar("VENDA",1,baixa));
    assertThrows(DefaultErrorException.class,()->service.baixar("OS",1,baixa));
    var titulo=new FinanceiroTituloRequest();titulo.setTipo("PAGAR");titulo.setDescricao("Aluguel");titulo.setEntidade_nome("Fornecedor teste");
    var cat=service.criarCategoria("PAGAR","Aluguel da loja","DESPESAS_ADMINISTRATIVAS");
    assertTrue(repository.categoriaValida("PAGAR",cat.codigo()));
    assertFalse(repository.categoriaValida("RECEBER",cat.codigo()));
    assertThrows(DefaultErrorException.class,()->service.criarCategoria("PAGAR","Aluguel da loja","RETIRADA"));
    titulo.setCategoria(cat.codigo());titulo.setCompetencia(dia);titulo.setVencimento(dia);titulo.setValor(new BigDecimal("30.00"));
    int id=tx.execute(s->service.salvar(null,titulo));
    baixa.setValor(new BigDecimal("10.00"));tx.execute(s->{service.baixar("MANUAL",id,baixa);return null;});
    assertMoney("20",repository.buscar("MANUAL",id).getSaldo());assertEquals("PARCIAL",repository.buscar("MANUAL",id).getSituacao());
    assertThrows(DefaultErrorException.class,()->service.salvar(id,titulo));assertThrows(DefaultErrorException.class,()->service.cancelar(id));
    baixa.setValor(new BigDecimal("20.01"));assertThrows(DefaultErrorException.class,()->service.baixar("MANUAL",id,baixa));
    var resumo=(Map<?,?>)service.fluxo(inicio,fim,1,25).get("resumo");assertMoney("100",resumo.get("entradas"));assertMoney("10",resumo.get("saidas"));assertMoney("90",resumo.get("saldo"));assertMoney("70",resumo.get("saldo_previsto"));
    var dre=service.dre(inicio,fim);assertMoney("110",linha(dre,"RECEITA_BRUTA"));assertMoney("-10",linha(dre,"DESCONTOS"));assertMoney("70",linha(dre,"RESULTADO"));
    int idBaixa=jdbc.queryForObject("SELECT id FROM financeiro_baixas WHERE id_titulo=?",Integer.class,id);
    tx.execute(s->{service.estornar(idBaixa,"Pagamento devolvido");return null;});assertMoney("30",repository.buscar("MANUAL",id).getSaldo());assertEquals(1,((List<?>)service.detalhe("MANUAL",id).get("historico_baixas")).size());
    tx.execute(s->{service.cancelar(id);return null;});assertEquals("CANCELADO",repository.buscar("MANUAL",id).getSituacao());assertMoney("100",linha(service.dre(inicio,fim),"RESULTADO"));
    var apos=(Map<?,?>)service.fluxo(inicio,fim,1,25).get("resumo");assertMoney("0",apos.get("saidas"));assertMoney("100",apos.get("saldo_previsto"));
    tx.execute(s->{service.vencimento("VENDA",1,dia.plusDays(5));return null;});assertEquals(dia.plusDays(5),repository.buscar("VENDA",1).getVencimento());
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,executores,descricao,status_atendimento,total,data_fim) VALUES(1,1,'[]','OS vinculada',6,50,'2026-10-11 10:00:00')");
    jdbc.update("INSERT INTO ordem_servico_pagamentos(id_ordem_servico,forma_pagamento,valor_pago,data_pagamento) VALUES(1,'PIX',50,'2026-10-11 10:00:00')");
    jdbc.update("INSERT INTO orcamentos(id,origem_tipo,id_ordem_servico,cliente_nome) VALUES(1,'AVULSO',1,'Cliente OS')");
    jdbc.update("INSERT INTO vendas(id,id_orcamento,origem_tipo,cliente_nome,status,total_geral,data_venda) VALUES(2,1,'AVULSO','Cliente OS','FINALIZADA',50,'2026-10-11 10:00:00')");
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE origem_tipo='OS'",Integer.class));assertMoney("0",repository.buscar("VENDA",2).getSaldo());
    assertMoney("150",((Map<?,?>)service.fluxo(inicio,fim,1,25).get("resumo")).get("entradas"));assertMoney("150",linha(service.dre(inicio,fim),"RECEITA_LIQUIDA"));
    jdbc.update("INSERT INTO venda_itens(id_venda,tipo_item,descricao,quantidade,valor_custo_unitario) VALUES(1,'PRODUTO','Custo historico',2,12)");
    assertMoney("-24",linha(service.dre(inicio,fim),"CMV"));
    assertMoney("126",linha(service.dre(inicio,fim),"RESULTADO"));
    jdbc.update("INSERT INTO venda_itens(id_venda,tipo_item,descricao,quantidade) VALUES(1,'PRODUTO','Legado sem custo',1)");assertEquals(0,service.dre(inicio,fim).get("custos_estimados"));assertEquals(1,service.dre(inicio,fim).get("custos_nao_informados"));
    assertThrows(DefaultErrorException.class,()->service.fluxo(fim,inicio,1,25));assertThrows(DefaultErrorException.class,()->service.contas("PAGAR",inicio,fim,"","",0,25));
   }finally{connection.setCatalog(original);jdbc.execute("DROP DATABASE "+temporario);}
  }
 }
 private static Object linha(Map<String,Object> dre,String codigo){return ((List<Map<String,Object>>)dre.get("linhas")).stream().filter(l->codigo.equals(l.get("codigo"))).findFirst().orElseThrow().get("total");}
 private static void assertMoney(String esperado,Object valor){assertEquals(0,new BigDecimal(esperado).compareTo(new BigDecimal(valor.toString())));}
}
