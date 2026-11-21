package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import jakarta.validation.Validation;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@EnabledIfEnvironmentVariable(named="COMPRAS_TEST_MYSQL_URL",matches=".+")
class CompraMySqlIntegrationTest {
 @Test void entradaSemFornecedorENotaGeraContaPeloCustoESemDuplicar(){
  var r=compra("SEM-NOTA","Produto sem nota","3",false);r.setId_fornecedor(null);r.setNumero_documento("");r.setChave_nfe("");r.getItens().get(0).setValor_venda(new BigDecimal("999.00"));
  int id=confirmar(r);assertEquals(id,confirmar(r));
  assertNull(jdbc.queryForObject("SELECT id_fornecedor FROM compras WHERE id=?",Integer.class,id));
  assertNull(jdbc.queryForObject("SELECT numero_documento FROM compras WHERE id=?",String.class,id));
  assertNull(jdbc.queryForObject("SELECT chave_nfe FROM compras WHERE id=?",String.class,id));
  int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);
  money("30",financeiro.buscar("MANUAL",titulo).getValor());assertNull(financeiro.buscar("MANUAL",titulo).getId_fornecedor());
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_titulos",Integer.class));
  money("3",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));
 }
 @Test void cadastroDeProdutosSemNotaAcrescentaEstoqueEGeraAPagar(){
  var r=compra("CAD-PROD","Produto cadastrado","2",false);r.setOrigem("PRODUTO");r.setId_fornecedor(null);
  int id=confirmar(r);assertEquals("PRODUTO",jdbc.queryForObject("SELECT origem FROM compras WHERE id=?",String.class,id));
  int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);
  assertEquals("Entrada sem nota #"+id,financeiro.buscar("MANUAL",titulo).getDescricao());money("20",financeiro.buscar("MANUAL",titulo).getValor());
  var outra=compra("CAD-PROD","Produto cadastrado","1",false);outra.setOrigem("PRODUTO");outra.setId_fornecedor(null);confirmar(outra);
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("3",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));
  assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_titulos",Integer.class));
 }
 private Connection conn;private String original,temp;private JdbcTemplate jdbc;private CompraService service;private FinanceiroRepository financeiro;private TransactionTemplate tx;private jakarta.validation.ValidatorFactory validadores;
 @BeforeEach void preparar() throws Exception {
  String url=System.getenv("COMPRAS_TEST_MYSQL_URL");conn=DriverManager.getConnection(url,"root","root");original=conn.getCatalog();temp="compras_test_"+UUID.randomUUID().toString().replace("-","");var setup=new JdbcTemplate(new SingleConnectionDataSource(conn,true));setup.execute("CREATE DATABASE "+temp);
  for(String tabela:List.of("compras","compra_itens","compras_catalogo_lock","produtos","fornecedores","financeiro_titulos","financeiro_baixas","financeiro_vencimentos","os_preparacoes","vendas","pagamentos","ordens_servico","ordem_servico_pagamentos","orcamentos","venda_itens","clientes","empresas"))setup.execute("CREATE TABLE "+temp+"."+tabela+" LIKE "+original+"."+tabela);
  var ds=new DriverManagerDataSource(url.replace("/"+original,"/"+temp),"root","root");jdbc=new JdbcTemplate(ds);tx=new TransactionTemplate(new DataSourceTransactionManager(ds));jdbc.update("INSERT INTO compras_catalogo_lock VALUES(1)");
  String init=Files.readString(Path.of("../db/init.sql"));String views=init.substring(init.indexOf("CREATE OR REPLACE VIEW financeiro_documentos"),init.indexOf("CREATE TABLE IF NOT EXISTS compras"));for(String sql:views.split(";"))if(!sql.isBlank())jdbc.execute(sql);
  jdbc.update("INSERT INTO fornecedores(id,tipo_pessoa,documento,razao_social,nome_fantasia) VALUES(1,'j','11222333000181','Fornecedor teste','Loja teste')");
  var named=new NamedParameterJdbcTemplate(ds);var repository=new CompraRepository(named);financeiro=new FinanceiroRepository(named);var usuario=mock(CurrentUserService.class);when(usuario.buscarIdUsuarioAtual()).thenReturn(1);validadores=Validation.buildDefaultValidatorFactory();service=new CompraService(repository,new EntradaProdutoService(repository),financeiro,usuario,validadores.getValidator());
 }
 @AfterEach void limpar() throws Exception {if(validadores!=null)validadores.close();if(conn!=null){try(var statement=conn.createStatement()){if(temp!=null)statement.execute("DROP DATABASE "+temp);}finally{conn.close();}}}
 private CompraRequest compra(String codigo,String nome,String quantidade,boolean pago){var r=new CompraRequest();r.setId_fornecedor(1);r.setData_compra(LocalDate.of(2026,11,1));r.setVencimento(LocalDate.of(2026,11,30));r.setChave_operacao(UUID.randomUUID().toString());r.setJa_pago(pago);if(pago){r.setData_pagamento(LocalDate.of(2026,11,2));r.setForma_pagamento("PIX");}var item=new CompraRequest.Item();item.setCodigo(codigo);item.setNome(nome);item.setUnidade_medida("UN");item.setQuantidade(new BigDecimal(quantidade));item.setValor_unitario(new BigDecimal("10.00"));item.setValor_venda(new BigDecimal("15.00"));r.setItens(List.of(item));return r;}
 private int confirmar(CompraRequest r){return tx.execute(s->service.registrar(r));}
 private void money(String esperado,Object atual){assertEquals(0,new BigDecimal(esperado).compareTo(new BigDecimal(atual.toString())));}
 @Test void novoProdutoEstoqueContaEReenvioIdempotente(){var r=compra("A01","Produto A","2.5",false);r.setFrete(new BigDecimal("5.00"));r.setDesconto(new BigDecimal("1.00"));int id=confirmar(r);assertEquals(id,confirmar(r));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("2.5",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));money("29",jdbc.queryForObject("SELECT total FROM compras WHERE id=?",BigDecimal.class,id));int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);money("29",financeiro.buscar("MANUAL",titulo).getSaldo());assertEquals(id,financeiro.buscar("MANUAL",titulo).getId_compra());assertThrows(DefaultErrorException.class,()->tx.execute(t->{new FinanceiroService(financeiro,mock(CurrentUserService.class)).cancelar(titulo);return null;}));r.setFrete(new BigDecimal("6.00"));assertThrows(DefaultErrorException.class,()->confirmar(r));}
 @Test void codigoENomeEncontramMesmoProdutoECompraPagaEntraNoFluxo(){int primeira=confirmar(compra("A01","Produto A","2",false));var segunda=compra("A01","Nome recebido da nota","3",true);int id=confirmar(segunda);assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("5",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);assertEquals("QUITADO",financeiro.buscar("MANUAL",titulo).getSituacao());money("30",jdbc.queryForObject("SELECT SUM(valor) FROM financeiro_movimentos WHERE tipo='PAGAR'",BigDecimal.class));var terceira=compra(null,"Produto A","1",false);confirmar(terceira);money("6",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));assertThrows(DefaultErrorException.class,()->tx.execute(s->{service.cancelar(id,"Teste");return null;}));assertNotEquals(primeira,id);}
 @Test void falhaNoSegundoItemDesfazProdutoEstoqueCompraETitulo(){confirmar(compra("A01","Produto A","2",false));var r=compra("NOVO","Produto novo","3",false);var invalido=compra("A01","Produto A","1",false).getItens().get(0);invalido.setUnidade_medida("CX");r.setItens(List.of(r.getItens().get(0),invalido));assertThrows(DefaultErrorException.class,()->confirmar(r));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM compras",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_titulos",Integer.class));money("2",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}
 @Test void cancelamentoEstornaQuantidadeEContaUmaUnicaVez(){int id=confirmar(compra("A01","Produto A","2",false));tx.execute(s->{service.cancelar(id,"Compra duplicada");service.cancelar(id,"Compra duplicada");return null;});money("0",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));assertEquals("CANCELADA",jdbc.queryForObject("SELECT status FROM compras WHERE id=?",String.class,id));assertTrue(jdbc.queryForObject("SELECT cancelado FROM financeiro_titulos",Boolean.class));}
 @Test void recusaCodigoAmbiguoNotaDuplicadaEDadosInvalidos(){var r=compra("A01","Produto A","1",false);r.setChave_nfe("1".repeat(44));confirmar(r);var repetida=compra("B01","Produto B","1",false);repetida.setChave_nfe(r.getChave_nfe());assertThrows(DefaultErrorException.class,()->confirmar(repetida));jdbc.update("INSERT INTO produtos(codigo,nome) VALUES('A01','Outro legado')");assertThrows(DefaultErrorException.class,()->confirmar(compra("A01","Produto A","1",false)));var invalida=compra("X","Invalido","0",false);assertThrows(DefaultErrorException.class,()->confirmar(invalida));}
 @Test void concorrenciaNaoDuplicaProdutoOuEntrada() throws Exception {var pool=Executors.newFixedThreadPool(2);try{String chave=UUID.randomUUID().toString();Callable<Integer> chamada=()->{var r=compra("A01","Produto A","2",false);r.setChave_operacao(chave);return confirmar(r);};var a=pool.submit(chamada);var b=pool.submit(chamada);assertEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("2",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}finally{pool.shutdownNow();}}
 @Test void cancelamentoAposEstornoPreservaHistoricoENaoPermiteEstoqueNegativo(){int id=confirmar(compra("A01","Produto A","2",true));int baixa=jdbc.queryForObject("SELECT id FROM financeiro_baixas",Integer.class);tx.execute(s->{financeiro.estornar(baixa,"Devolucao");return null;});jdbc.update("UPDATE produtos SET estoque_atual=1");assertThrows(DefaultErrorException.class,()->tx.execute(s->{service.cancelar(id,"Devolucao");return null;}));assertEquals("CONFIRMADA",jdbc.queryForObject("SELECT status FROM compras WHERE id=?",String.class,id));jdbc.update("UPDATE produtos SET estoque_atual=2");tx.execute(s->{service.cancelar(id,"Devolucao");return null;});assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_baixas WHERE estornado",Integer.class));money("0",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}
 @Test void comprasConcorrentesDistintasSomamQuantidadeSemDuplicarCatalogo() throws Exception {var pool=Executors.newFixedThreadPool(2);try{Callable<Integer> chamada=()->confirmar(compra("A01","Produto A","2",false));var a=pool.submit(chamada);var b=pool.submit(chamada);assertNotEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("4",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}finally{pool.shutdownNow();}}
}
