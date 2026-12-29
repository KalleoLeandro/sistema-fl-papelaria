package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.OpcaoProduto;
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
 @Test void listaVaziaSemFornecedoresMesmoComProdutosImportados() {
  jdbc.update("DELETE FROM fornecedores");
  jdbc.update("INSERT INTO produtos(nome,fornecedor_principal) VALUES('Caneta','Antigo')");
  var repo=new ProdutoRepository(new NamedParameterJdbcTemplate(jdbc));
  assertTrue(repo.listarFornecedores().isEmpty());
 }
 @Test void rejeitaValoresNaoCadastradosNosTresCampos() {
  for(var dados:List.of(new DetalhesProduto("Inexistente",null,null,null,null),
      new DetalhesProduto(null,"Inexistente",null,null,null),
      new DetalhesProduto(null,null,"Inexistente",null,null))) {
   var entrada=compra("P01","Adaptador","3",false);
   entrada.getItens().getFirst().setDetalhes(dados);
   assertThrows(DefaultErrorException.class,()->confirmar(entrada));
  }
  assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));
 }

 @Test void detalhesDaEntradaGeramDescricaoSemAlterarProdutosJaCadastrados() {
  jdbc.update("INSERT INTO produto_opcoes VALUES ('CATEGORIA','INFORMÁTICA'), ('MARCA','KAPBOM')");
  var entrada=compra("P01","Adaptador","3",false);
  var item=entrada.getItens().getFirst();
  item.setDetalhes(new DetalhesProduto("INFORMÁTICA","KAPBOM",null,"00123","2111000"));
  item.setDescricao("Bluetooth");
  confirmar(entrada);
  var repo=new ProdutoRepository(new NamedParameterJdbcTemplate(jdbc));
  var id=jdbc.queryForObject("SELECT codigo FROM produtos",Integer.class);
  var produto=repo.buscarPorId(id);
  assertEquals(List.of("INFORMÁTICA"),repo.listarOpcoes(OpcaoProduto.CATEGORIA));
  assertEquals("Categoria: INFORMÁTICA\nMarca: KAPBOM\nFornecedor Principal: Loja teste\nCódigo Ref.: 00123\nCEST: 2111000\nBluetooth",produto.getDescricao());
  confirmar(compra("P01","Outro nome","2",false));
  assertEquals(produto.getDescricao(),repo.buscarPorId(id).getDescricao());
  var novos=new DetalhesProduto("PAPELARIA",null,null,null,null);
  repo.criarOpcao(OpcaoProduto.CATEGORIA,"PAPELARIA");
  tx.executeWithoutResult(status -> repo.salvarFicha(id,new FichaProdutoRequest(novos,"Observação",List.of("ABC"),"01234567",null)));
  var atualizado=repo.buscarPorId(id);
  assertEquals("Categoria: PAPELARIA\nObservação",atualizado.getDescricao());
  assertEquals(List.of("ABC"),atualizado.getCodigosAdicionais());
  money("5",atualizado.getEstoque_atual());
 }

 @Test void cadastroDiretoNoCatalogoNaoGeraCompraNemFinanceiro() {
  jdbc.update("INSERT INTO produto_opcoes VALUES ('CATEGORIA','PAPELARIA'), ('MARCA','BIC')");
  var repo=new ProdutoRepository(new NamedParameterJdbcTemplate(jdbc));
  var produto=new CadastrarProdutoRequest();
  produto.setNome("Caneta");
  produto.setEstoque_atual(new BigDecimal("12"));
  produto.setValor_custo(new BigDecimal("2.50"));
  produto.setDetalhes(new DetalhesProduto("PAPELARIA","BIC",null,null,null));
  int codigo=tx.execute(s -> repo.cadastrar(produto,1));
  money("12",repo.buscarPorId(codigo).getEstoque_atual());
  for(String tabela : List.of("compras","financeiro_titulos","financeiro_baixas"))
   assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM "+tabela,Integer.class));
  money("2.50",repo.buscarPorId(codigo).getValor_custo());
  jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,subtotal,total_geral) VALUES(1,'PDV','Cliente',5,5)");
  var vendido=new br.com.flinformatica.sistema_controle_equipamentos.models.response.OrcamentoItemResponse();
  vendido.setTipo_item("PRODUTO");
  vendido.setId_produto(codigo);
  vendido.setDescricao("Caneta");
  vendido.setQuantidade(BigDecimal.ONE);
  vendido.setValor_unitario(new BigDecimal("5"));
  vendido.setPercentual_desconto(BigDecimal.ZERO);
  vendido.setValor_desconto(BigDecimal.ZERO);
  vendido.setValor_total(new BigDecimal("5"));
  var vendas=new FluxoComercialRepository(new NamedParameterJdbcTemplate(jdbc),new com.fasterxml.jackson.databind.ObjectMapper());
  String ultimo="SELECT valor_custo_unitario FROM venda_itens ORDER BY id DESC LIMIT 1";
  vendas.inserirItemVenda(1,vendido);
  money("2.50",jdbc.queryForObject(ultimo,BigDecimal.class));
  jdbc.update("UPDATE produtos SET valor_custo=0");
  vendas.inserirItemVenda(1,vendido);
  assertNull(jdbc.queryForObject(ultimo,BigDecimal.class));
  jdbc.update("UPDATE produtos SET valor_custo=2.5");
  var reposicao=compra("X1","Caneta","1",false);
  reposicao.getItens().getFirst().setId_produto(codigo);
  confirmar(reposicao);
  vendas.inserirItemVenda(1,vendido);
  money("10",jdbc.queryForObject(ultimo,BigDecimal.class));
  jdbc.update("UPDATE produtos SET fornecedor_principal='Antigo'");
  assertEquals(List.of("Loja teste"),repo.listarFornecedores());
  produto.setDetalhes(new DetalhesProduto(null,null,"Antigo",null,null));
  assertThrows(DefaultErrorException.class, () -> tx.execute(s -> repo.cadastrar(produto,1)));
  assertEquals("BIC",repo.criarOpcao(OpcaoProduto.MARCA,"bic"));
  assertEquals("Pilot",repo.criarOpcao(OpcaoProduto.MARCA,"Pilot"));
  assertEquals("Pilot",repo.criarOpcao(OpcaoProduto.MARCA,"PILOT"));
  assertEquals(List.of("BIC","Pilot"),repo.listarOpcoes(OpcaoProduto.MARCA));
  assertEquals(List.of("PAPELARIA"),repo.listarOpcoes(OpcaoProduto.CATEGORIA));
 }

 @Test void editarFichaPreservaCompraVendaCustoETitulos() {
  confirmar(compra("B01","Caderno","3",false));
  var repo=new ProdutoRepository(new NamedParameterJdbcTemplate(jdbc));
  int codigo=jdbc.queryForObject("SELECT codigo FROM produtos",Integer.class);
  jdbc.update("INSERT INTO vendas(id,origem_tipo,cliente_nome,subtotal,total_geral) VALUES(1,'PDV','Cliente',30,30)");
  jdbc.update("""
   INSERT INTO venda_itens(id_venda,tipo_item,id_produto,descricao,quantidade,valor_unitario,valor_total,valor_custo_unitario)
   VALUES(1,'PRODUTO',?,'Caderno',2,15,30,10)
   """,codigo);
  jdbc.update("UPDATE produtos SET estoque_atual=1");
  var edicao = new FichaProdutoRequest.Edicao("Caderno A4","PC",new BigDecimal("24.90"),
    new BigDecimal("15"),BigDecimal.ONE,new BigDecimal("3"),new BigDecimal("3"),false,new BigDecimal("9"));
  var ficha = new FichaProdutoRequest(DetalhesProduto.VAZIO,"",List.of("B01"),"",edicao);
  tx.executeWithoutResult(s -> repo.salvarFicha(codigo,ficha));
  var atual=repo.buscarPorId(codigo);
  assertEquals("Caderno A4",atual.getNome());
  assertEquals("PC",atual.getUnidade_medida());
  money("24.90",atual.getValor_venda());
  money("1",atual.getEstoque_atual());
  money("1",atual.getEstoque_minimo());
  money("10",jdbc.queryForObject("SELECT valor_unitario FROM compra_itens",BigDecimal.class));
  money("30",jdbc.queryForObject("SELECT total FROM compras",BigDecimal.class));
  money("15",jdbc.queryForObject("SELECT valor_unitario FROM venda_itens",BigDecimal.class));
  money("10",jdbc.queryForObject("SELECT valor_custo_unitario FROM venda_itens",BigDecimal.class));
  money("30",jdbc.queryForObject("SELECT valor_total FROM venda_itens",BigDecimal.class));
  for(String origem : List.of("MANUAL","VENDA"))
   money("30",jdbc.queryForObject("SELECT valor FROM financeiro_documentos WHERE origem_tipo=?",BigDecimal.class,origem));
 }

 @Test void ajusteDeEstoqueNaoSobrescreveEntradaConcorrente() {
  confirmar(compra("B01","Caderno","3",false));
  var repo=new ProdutoRepository(new NamedParameterJdbcTemplate(jdbc));
  int codigo=jdbc.queryForObject("SELECT codigo FROM produtos",Integer.class);
  var edicao=new FichaProdutoRequest.Edicao("Caderno","UN",BigDecimal.TEN,BigDecimal.valueOf(15),
    BigDecimal.ZERO,BigDecimal.ONE,BigDecimal.valueOf(3),true,null);
  var ficha=new FichaProdutoRequest(DetalhesProduto.VAZIO,"",List.of("B02"),"",edicao);
  confirmar(compra("B01","Caderno","2",false));
  assertThrows(DefaultErrorException.class,()->tx.executeWithoutResult(s -> repo.salvarFicha(codigo,ficha)));
  money("5",repo.buscarPorId(codigo).getEstoque_atual());
  assertEquals(List.of("B01"),repo.buscarPorId(codigo).getCodigosAdicionais());
 }

 @Test void servicoUsaCodigoGeradoAPartirDoMaiorCodigoImportado() {
  jdbc.update("INSERT INTO servicos(codigo,nome) VALUES(452,'Anterior'),(1,'Primeiro')");
  var repo=new ServicoRepository(new NamedParameterJdbcTemplate(jdbc));
  int codigo=repo.cadastrar(new CadastrarServicoRequest("Revisão",null,BigDecimal.TEN,true),1);
  assertEquals(453,codigo);
  assertEquals("000453",repo.buscarPorCodigo(codigo).getCodigo());
  assertEquals(1,repo.listarPorPagina(10,1,"000453").get("total"));
  repo.atualizar(new AtualizarServicoRequest(codigo,"Revisão técnica",null,BigDecimal.ONE,true));
  assertEquals("Revisão técnica",repo.buscarPorCodigo(codigo).getNome());
  assertEquals("Anterior",repo.buscarPorCodigo(452).getNome());
  repo.excluir(codigo);
  assertThrows(DefaultErrorException.class,()->repo.buscarPorCodigo(codigo));
 }

 @Test void ordenaAntesDoLimiteComFiltroEDesempateEstavel() {
  jdbc.update("INSERT INTO produtos(codigo,nome,valor_venda) VALUES(1,'Mouse A',20),(2,'Mouse B',90),(3,'Mouse C',20),(4,'Outro',999)");
  jdbc.update("INSERT INTO servicos(codigo,nome,valor_padrao) VALUES(1,'A',30),(2,'B',10)");
  var named = new NamedParameterJdbcTemplate(jdbc);
  var produtos = new ProdutoRepository(named);
  var servicos = new ServicoRepository(named);
  var req = new org.springframework.mock.web.MockHttpServletRequest();
  var ctx = new org.springframework.web.context.request.ServletRequestAttributes(req);
  org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(ctx);
  try {
   req.setParameter("ordem","-valor_venda");
   var lista = (List<?>)produtos.listarPorPagina(2,1,"Mouse").get("lista");
   assertEquals(2,((br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse)lista.getFirst()).getId());
   var segunda = (List<?>)produtos.listarPorPagina(2,2,"Mouse").get("lista");
   assertEquals(3,((br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse)segunda.getFirst()).getId());
   req.setParameter("ordem","imagem");
   var imagens = (List<?>)produtos.listarPorPagina(1,1,"",List.of(4)).get("lista");
   assertEquals(4,((br.com.flinformatica.sistema_controle_equipamentos.models.response.ProdutoResponse)imagens.getFirst()).getId());
   req.setParameter("ordem","valor_padrao");
   var serv = (List<?>)servicos.listarPorPagina(1,1,"").get("lista");
   assertEquals("000002",((br.com.flinformatica.sistema_controle_equipamentos.models.response.ServicoResponse)serv.getFirst()).getCodigo());
   req.setParameter("ordem","desconhecido");
   assertEquals(" ORDER BY nome, codigo",OrdenacaoPagina.SERVICOS.sql());
  } finally {
   org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
  }
 }

 @Test void pesquisaCatalogoAntesDePaginarESemRepetirVinculos() {
  jdbc.update("INSERT INTO produtos(codigo,nome,ncm) VALUES(1,'Mouse','01234567'),(2,'Teclado',NULL)");
  jdbc.update("INSERT INTO produto_codigos(id_produto,codigo) VALUES(1,'78901'),(1,'78902'),(2,'78901')");
  jdbc.update("INSERT INTO servicos(codigo,nome,descricao) VALUES(1,'Revisão','Notebook'),(2,'Limpeza','Desktop')");
  var named = new NamedParameterJdbcTemplate(jdbc);
  var produtos = new ProdutoRepository(named);
  var servicos = new ServicoRepository(named);
  var ativos = produtos.listarAtivos();
  assertEquals(2,ativos.stream().filter(p -> p.getCodigosAdicionais().contains("78901")).count());
  assertEquals("000001",ativos.stream().filter(p -> p.getCodigosAdicionais().contains("78902")).findFirst().orElseThrow().getCodigo());
  var pagina = produtos.listarPorPagina(1,2,"789");
  assertEquals(2,pagina.get("total"));
  assertEquals(1,((List<?>)pagina.get("lista")).size());
  assertEquals(1,produtos.listarPorPagina(10,1,"01234567").get("total"));
  assertEquals(1,produtos.listarPorPagina(10,1,"0002").get("total"));
  assertEquals(1,servicos.listarPorPagina(10,1,"revisao").get("total"));
  assertEquals(1,servicos.listarPorPagina(10,1,"Notebook").get("total"));
  assertEquals(0,servicos.listarPorPagina(10,1,"%").get("total"));
  assertEquals(2,servicos.listarPorPagina(10,1,"").get("total"));
 }

 @Test void compraAceitaSomenteCategoriasDeEstoque(){
  var r=compra("CAT","Material", "3",false);
  r.setCategoria(financeiro.criarCategoria("PAGAR","Aluguel","DESPESAS_ADMINISTRATIVAS").codigo());
  assertThrows(DefaultErrorException.class,()->confirmar(r));
  r.setCategoria(financeiro.criarCategoria("PAGAR","Papel","COMPRA_ESTOQUE").codigo());
  int id=confirmar(r);
  assertEquals(r.getCategoria(),jdbc.queryForObject("SELECT categoria FROM financeiro_titulos t JOIN compras c ON c.id_titulo_financeiro=t.id WHERE c.id=?",String.class,id));
 }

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
  String url=System.getenv("COMPRAS_TEST_MYSQL_URL");conn=DriverManager.getConnection(url,"root",System.getenv().getOrDefault("COMPRAS_TEST_MYSQL_PASSWORD","root"));original=conn.getCatalog();temp="compras_test_"+UUID.randomUUID().toString().replace("-","");var setup=new JdbcTemplate(new SingleConnectionDataSource(conn,true));setup.execute("CREATE DATABASE "+temp);
  for(String tabela:List.of("compras","compra_itens","compras_catalogo_lock","produtos","servicos","produto_codigos","produto_opcoes","fornecedores","financeiro_categorias","financeiro_titulos","financeiro_baixas","financeiro_vencimentos","os_preparacoes","vendas","pagamentos","ordens_servico","ordem_servico_pagamentos","orcamentos","venda_itens","clientes","empresas"))setup.execute("CREATE TABLE "+temp+"."+tabela+" LIKE "+original+"."+tabela);
  var ds=new DriverManagerDataSource(url.replace("/"+original,"/"+temp),"root",System.getenv().getOrDefault("COMPRAS_TEST_MYSQL_PASSWORD","root"));jdbc=new JdbcTemplate(ds);tx=new TransactionTemplate(new DataSourceTransactionManager(ds));jdbc.update("INSERT INTO compras_catalogo_lock VALUES(1)");
  String init=Files.readString(Path.of("../db/init.sql"));String views=init.substring(init.indexOf("CREATE OR REPLACE VIEW financeiro_documentos"),init.indexOf("CREATE TABLE IF NOT EXISTS compras"));for(String sql:views.split(";"))if(!sql.isBlank())jdbc.execute(sql);
  jdbc.update("INSERT INTO fornecedores(id,tipo_pessoa,documento,razao_social,nome_fantasia) VALUES(1,'j','11222333000181','Fornecedor teste','Loja teste')");
  var named=new NamedParameterJdbcTemplate(ds);var repository=new CompraRepository(named);financeiro=new FinanceiroRepository(named);var usuario=mock(CurrentUserService.class);when(usuario.buscarIdUsuarioAtual()).thenReturn(1);validadores=Validation.buildDefaultValidatorFactory();service=new CompraService(repository,new EntradaProdutoService(repository),financeiro,usuario,validadores.getValidator());
 }
 @AfterEach void limpar() throws Exception {if(validadores!=null)validadores.close();if(conn!=null){try(var statement=conn.createStatement()){if(temp!=null)statement.execute("DROP DATABASE "+temp);}finally{conn.close();}}}
 private CompraRequest compra(String codigo,String nome,String quantidade,boolean pago){var r=new CompraRequest();r.setId_fornecedor(1);r.setData_compra(LocalDate.of(2026,11,1));r.setVencimento(LocalDate.of(2026,11,30));r.setChave_operacao(UUID.randomUUID().toString());r.setJa_pago(pago);if(pago){r.setData_pagamento(LocalDate.of(2026,11,2));r.setForma_pagamento("PIX");}var item=new CompraRequest.Item();item.setCodigo(codigo);item.setNome(nome);item.setUnidade_medida("UN");item.setQuantidade(new BigDecimal(quantidade));item.setValor_unitario(new BigDecimal("10.00"));item.setValor_venda(new BigDecimal("15.00"));r.setItens(List.of(item));return r;}
 private int confirmar(CompraRequest r){return tx.execute(s->service.registrar(r));}
 private void money(String esperado,Object atual){assertEquals(0,new BigDecimal(esperado).compareTo(new BigDecimal(atual.toString())));}
 @Test void codigoContinuaDoMaiorImportadoESepareBarras() {
  jdbc.update("INSERT INTO produtos(codigo,nome) VALUES(1012,'Importado'),(7,'Anterior')");
  confirmar(compra("7891234567895","Produto novo","2",false));
  assertEquals(1013, jdbc.queryForObject("SELECT id_produto FROM produto_codigos WHERE codigo='7891234567895'",Integer.class));
  assertEquals("001013",service.produtos("codigo","001013").getFirst().get("codigo"));
  confirmar(compra("001013","Produto novo","1",false));
  money("3",jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=1013",BigDecimal.class));
 }

 @Test void novoProdutoEstoqueContaEReenvioIdempotente(){var r=compra("A01","Produto A","2.5",false);r.setFrete(new BigDecimal("5.00"));r.setDesconto(new BigDecimal("1.00"));int id=confirmar(r);assertEquals(id,confirmar(r));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("2.5",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));money("29",jdbc.queryForObject("SELECT total FROM compras WHERE id=?",BigDecimal.class,id));int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);money("29",financeiro.buscar("MANUAL",titulo).getSaldo());assertEquals(id,financeiro.buscar("MANUAL",titulo).getId_compra());assertThrows(DefaultErrorException.class,()->tx.execute(t->{new FinanceiroService(financeiro,mock(CurrentUserService.class)).cancelar(titulo);return null;}));r.setFrete(new BigDecimal("6.00"));assertThrows(DefaultErrorException.class,()->confirmar(r));}
 @Test void vinculaNaCompraEAcumulaNoMesmoProduto() {
  confirmar(compra("A01","Mouse","2",false));
  int id=jdbc.queryForObject("SELECT codigo FROM produtos",Integer.class);
  var entrada=compra("A01","Mouse","3",false);
  var item=entrada.getItens().getFirst();
  item.setId_produto(id);
  item.setCodigosAdicionais(List.of("7891234567895"));
  assertTrue(service.produtos("codigo","7891234567895").isEmpty());
  confirmar(entrada);
  confirmar(entrada);
  assertEquals(id,service.produtos("codigo","07891234567895").getFirst().get("id"));
  assertEquals(id,service.produtos("codigo","7891234567895").getFirst().get("id"));
  var proxima=compra("7891234567895","Mouse","4",false);
  proxima.setItens(List.of(proxima.getItens().getFirst(),compra("A01","Mouse","1",false).getItens().getFirst()));
  confirmar(proxima);
  assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));
  money("10",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));
 }

 @Test void codigosCompartilhadosExigemEscolhaEPreservamEstoquesEPrecos() {
  var inicial=compra("A01","Produto A","2",false);
  inicial.getItens().getFirst().setNcm("01234567");
  inicial.getItens().getFirst().setCodigosAdicionais(List.of("B02","7891234567895"));
  confirmar(inicial);
  assertEquals("01234567",service.produtos("codigo","B02").getFirst().get("ncm"));
  assertEquals(1,service.produtos("codigo","B02").size());
  confirmar(compra("B02","Outro nome","3",false));
  confirmar(compra("07891234567895","Nome fiscal","1",false));
  var outro=compra("C03","Outro produto","1",false);
  outro.getItens().getFirst().setCodigosAdicionais(List.of("B02"));
  outro.getItens().getFirst().setValor_venda(new BigDecimal("27.00"));
  confirmar(outro);
  assertEquals(2,service.produtos("codigo","B02").size());
  var entrada=compra("B02","Outro produto","4",false);
  assertThrows(DefaultErrorException.class,()->confirmar(entrada));
  var item=entrada.getItens().getFirst();
  item.setId_produto(jdbc.queryForObject("SELECT codigo FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='C03')",Integer.class));
  item.setValor_venda(new BigDecimal("27.00"));
  confirmar(entrada);
  money("6",jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='A01')",BigDecimal.class));
  money("5",jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='C03')",BigDecimal.class));
  money("15",jdbc.queryForObject("SELECT valor_venda FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='A01')",BigDecimal.class));
  money("27",jdbc.queryForObject("SELECT valor_venda FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='C03')",BigDecimal.class));
 }

 @Test void codigoENomeEncontramMesmoProdutoECompraPagaEntraNoFluxo(){int primeira=confirmar(compra("A01","Produto A","2",false));var segunda=compra("A01","Nome recebido da nota","3",true);int id=confirmar(segunda);assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("5",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));int titulo=jdbc.queryForObject("SELECT id_titulo_financeiro FROM compras WHERE id=?",Integer.class,id);assertEquals("QUITADO",financeiro.buscar("MANUAL",titulo).getSituacao());money("30",jdbc.queryForObject("SELECT SUM(valor) FROM financeiro_movimentos WHERE tipo='PAGAR'",BigDecimal.class));var terceira=compra(null,"Produto A","1",false);confirmar(terceira);money("6",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));assertThrows(DefaultErrorException.class,()->tx.execute(s->{service.cancelar(id,"Teste");return null;}));assertNotEquals(primeira,id);}
 @Test void falhaNoSegundoItemDesfazProdutoEstoqueCompraETitulo(){confirmar(compra("A01","Produto A","2",false));var r=compra("NOVO","Produto novo","3",false);var invalido=compra("A01","Produto A","1",false).getItens().get(0);invalido.setUnidade_medida("CX");r.setItens(List.of(r.getItens().get(0),invalido));assertThrows(DefaultErrorException.class,()->confirmar(r));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM compras",Integer.class));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_titulos",Integer.class));money("2",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}
 @Test void cancelamentoEstornaQuantidadeEContaUmaUnicaVez(){int id=confirmar(compra("A01","Produto A","2",false));tx.execute(s->{service.cancelar(id,"Compra duplicada");service.cancelar(id,"Compra duplicada");return null;});money("0",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));assertEquals("CANCELADA",jdbc.queryForObject("SELECT status FROM compras WHERE id=?",String.class,id));assertTrue(jdbc.queryForObject("SELECT cancelado FROM financeiro_titulos",Boolean.class));}
 @Test void recusaCodigoAmbiguoNotaDuplicadaEDadosInvalidos(){var r=compra("A01","Produto A","1",false);r.setChave_nfe("1".repeat(44));confirmar(r);var repetida=compra("B01","Produto B","1",false);repetida.setChave_nfe(r.getChave_nfe());assertThrows(DefaultErrorException.class,()->confirmar(repetida));jdbc.update("INSERT INTO produtos(codigo,nome) VALUES(2000,'Outro legado')");jdbc.update("INSERT INTO produto_codigos(id_produto,codigo) VALUES(2000,'A01')");assertThrows(DefaultErrorException.class,()->confirmar(compra("A01","Produto A","1",false)));var invalida=compra("X","Invalido","0",false);assertThrows(DefaultErrorException.class,()->confirmar(invalida));}
 @Test void concorrenciaNaoDuplicaProdutoOuEntrada() throws Exception {var pool=Executors.newFixedThreadPool(2);try{String chave=UUID.randomUUID().toString();Callable<Integer> chamada=()->{var r=compra("A01","Produto A","2",false);r.setChave_operacao(chave);return confirmar(r);};var a=pool.submit(chamada);var b=pool.submit(chamada);assertEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("2",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}finally{pool.shutdownNow();}}
 @Test void cancelamentoAposEstornoPreservaHistoricoENaoPermiteEstoqueNegativo(){int id=confirmar(compra("A01","Produto A","2",true));int baixa=jdbc.queryForObject("SELECT id FROM financeiro_baixas",Integer.class);tx.execute(s->{financeiro.estornar(baixa,"Devolucao");return null;});jdbc.update("UPDATE produtos SET estoque_atual=1");assertThrows(DefaultErrorException.class,()->tx.execute(s->{service.cancelar(id,"Devolucao");return null;}));assertEquals("CONFIRMADA",jdbc.queryForObject("SELECT status FROM compras WHERE id=?",String.class,id));jdbc.update("UPDATE produtos SET estoque_atual=2");tx.execute(s->{service.cancelar(id,"Devolucao");return null;});assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_baixas WHERE estornado",Integer.class));money("0",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}
 @Test void comprasConcorrentesDistintasSomamQuantidadeSemDuplicarCatalogo() throws Exception {var pool=Executors.newFixedThreadPool(2);try{Callable<Integer> chamada=()->confirmar(compra("A01","Produto A","2",false));var a=pool.submit(chamada);var b=pool.submit(chamada);assertNotEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM produtos",Integer.class));money("4",jdbc.queryForObject("SELECT estoque_atual FROM produtos",BigDecimal.class));}finally{pool.shutdownNow();}}
}
