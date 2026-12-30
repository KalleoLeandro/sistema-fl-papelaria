package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ContagemDinheiro;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.sql.DriverManager;
import java.util.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.services.impl.FluxoComercialServiceImpl;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import com.fasterxml.jackson.databind.ObjectMapper;

@EnabledIfEnvironmentVariable(named="OS_TEST_MYSQL_URL",matches=".+")
class OsVendaMySqlIntegrationTest {
 private void perfil(String role){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("teste","",List.of(new SimpleGrantedAuthority("ROLE_"+role))));}
 private CriarVendaRequest venda(int os){
  var r=new CriarVendaRequest();r.setId_ordem_servico(os);r.setForma_pagamento("MULTIPLO");
  r.setItens(List.of(new OrcamentoItemRequest("PRODUTO",11,null,"Produto executado",BigDecimal.ONE,new BigDecimal("100"),BigDecimal.ZERO,BigDecimal.ZERO,1)));
  r.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("70"),null),new PagamentoVendaRequest(null,"DINHEIRO",new BigDecimal("50"),null)));return r;
 }
 @Test void vendaRecebeConcluiOsAtomicamenteSemDuplicarFinanceiro() throws Exception {
  try(var conn=DriverManager.getConnection(System.getenv("OS_TEST_MYSQL_URL"),"root",System.getenv().getOrDefault("OS_TEST_MYSQL_PASSWORD","root"))){
   var jdbc=new JdbcTemplate(new SingleConnectionDataSource(conn,true));String original=conn.getCatalog(),temp="os_venda_test_"+UUID.randomUUID().toString().replace("-","");jdbc.execute("CREATE DATABASE "+temp);
   try{
    for(String table:List.of("caixa_fechamentos","caixa_fechamento_itens","chamados","ordens_servico","ordem_servico_pagamentos","clientes","empresas","vendas","pagamentos","orcamentos","orcamento_itens","venda_itens","produtos","servicos","outbox_eventos","financeiro_titulos","financeiro_baixas","financeiro_vencimentos","compras","compra_itens","os_preparacoes"))jdbc.execute("CREATE TABLE "+temp+"."+table+" LIKE "+original+"."+table);
    conn.setCatalog(temp);
    jdbc.update("INSERT INTO clientes(id,nome) VALUES(1,'Cliente teste')");
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,status_atendimento,total,executores,descricao) VALUES(1,1,3,0,'[]','Teste'),(2,1,2,0,'[]','Teste'),(3,1,3,0,'[]','Teste'),(4,1,6,55,'[]','Teste')");
    jdbc.update("INSERT INTO ordem_servico_pagamentos(id_ordem_servico,forma_pagamento,valor_pago,data_pagamento) VALUES(4,'PIX',55,?)",java.time.LocalDateTime.now());
    String init=Files.readString(Path.of("../db/init.sql"));String views=init.substring(init.indexOf("CREATE OR REPLACE VIEW financeiro_documentos"),init.indexOf("CREATE TABLE IF NOT EXISTS compras"));for(String sql:views.split(";"))if(!sql.isBlank())jdbc.execute(sql);
    var named=new NamedParameterJdbcTemplate(jdbc);var repository=new FluxoComercialRepository(named,new ObjectMapper().findAndRegisterModules());var usuario=mock(CurrentUserService.class);when(usuario.buscarIdUsuarioAtual()).thenReturn(1);var service=new FluxoComercialServiceImpl(repository,mock(ClienteService.class),usuario,mock(NotificacaoService.class),mock(AtualizacoesService.class));var tx=new TransactionTemplate(new DataSourceTransactionManager(jdbc.getDataSource()));
    for (String sql : init.substring(init.indexOf("CREATE TABLE IF NOT EXISTS caixa_contagem"), init.indexOf("CREATE TABLE caixa_fechamentos")).split(";"))
        if (sql.contains("caixa_contagem")) jdbc.execute(sql);
    var inicial = service.contagem();
    assertEquals(14, inicial.size());
    var valores = inicial.stream().map(i -> new ContagemDinheiro(i.tipo(), i.centavos(),
        i.centavos() == 100 ? (i.tipo().equals("MOEDA") ? 3 : 8) : 0)).toList();
    tx.executeWithoutResult(s -> service.salvarContagem(valores));
    assertEquals(valores, service.contagem());
    assertThrows(DefaultErrorException.class, () -> service.salvarContagem(List.of()));
    tx.executeWithoutResult(s -> service.salvarContagem(inicial));
    assertEquals(inicial, service.contagem());
    perfil("ADMIN");
    jdbc.update("INSERT INTO produtos(codigo,nome,estoque_atual,valor_venda) VALUES(11,'Item de teste',100,150)");
    var hoje=java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
    var ontem=hoje.minusDays(1);
    tx.execute(s->repository.bloquearCaixa(ontem,1,ontem.atStartOfDay()));
    assertTrue(service.buscarResumoCaixaDia().getPendentes().contains(ontem));
    tx.execute(s->service.fecharCaixa(new br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest(hoje,null,null)));
    assertTrue(service.buscarResumoCaixaDia().isFechado());
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(venda(1))));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class));
    assertThrows(DefaultErrorException.class,()->service.reabrirCaixa(ontem));
    tx.executeWithoutResult(s->service.reabrirCaixa(hoje));
    assertFalse(service.buscarResumoCaixaDia().isFechado());
    assertTrue(service.buscarResumoCaixaDia().getPendentes().contains(ontem));
    tx.execute(s->service.fecharCaixa(new br.com.flinformatica.sistema_controle_equipamentos.models.requests.FecharCaixaRequest(ontem,null,null)));
    assertFalse(service.buscarResumoCaixaDia().getPendentes().contains(ontem));
    assertFalse(service.buscarResumoCaixaDia().isFechado());
    var insuficiente=venda(1);insuficiente.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("90"),null)));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(insuficiente)));assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class));assertEquals(3,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=1",Integer.class));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(venda(2))));
    perfil("USER");assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(venda(1))));perfil("ADMIN");
    var criada=tx.execute(s->service.criarVenda(venda(1)));assertEquals(1,criada.getId_ordem_servico());assertEquals(6,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=1",Integer.class));assertEquals(0,jdbc.queryForObject("SELECT total FROM ordens_servico WHERE id=1",Integer.class));
    var historico=service.historicoCaixa(hoje);
    assertEquals(1,historico.vendas().size());
    assertEquals(criada.getId(),historico.vendas().getFirst().id());
    var itemHistorico=historico.vendas().getFirst().itens().getFirst();
    assertEquals(criada.getItens().getFirst().getDescricao(),itemHistorico.descricao());
    assertEquals(criada.getItens().getFirst().getQuantidade(),itemHistorico.quantidade());
    assertEquals(0,new BigDecimal("100").compareTo(historico.total()));
    assertTrue(service.historicoCaixa(ontem).vendas().isEmpty());
    assertEquals(new BigDecimal("100.00"),criada.getItens().getFirst().getValor_unitario());
    assertEquals(new BigDecimal("150.00"),jdbc.queryForObject("SELECT valor_venda FROM produtos WHERE codigo=11",BigDecimal.class));
    assertEquals(0,new BigDecimal("100").compareTo(jdbc.queryForObject("SELECT SUM(valor_pago) FROM pagamentos WHERE id_venda=?",BigDecimal.class,criada.getId())));assertEquals(0,new BigDecimal("20").compareTo(jdbc.queryForObject("SELECT SUM(troco) FROM pagamentos WHERE id_venda=?",BigDecimal.class,criada.getId())));
    assertEquals(criada.getId(),tx.execute(s->service.criarVenda(venda(1))).getId());assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class));
    assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE id_os=1",Integer.class));assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE origem_tipo='OS' AND origem_id=1",Integer.class));assertEquals(0,new BigDecimal("100").compareTo(jdbc.queryForObject("SELECT SUM(valor) FROM financeiro_movimentos WHERE origem_tipo='VENDA' AND origem_id=?",BigDecimal.class,criada.getId())));
    assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM ordem_servico_pagamentos WHERE id_ordem_servico=4",Integer.class));
    assertEquals(0,new BigDecimal("155").compareTo(repository.listarResumoCaixaDia(java.time.LocalDate.now()).stream().map(p->p.getValor_recebido()).reduce(BigDecimal.ZERO,BigDecimal::add)));
    // O rascunho pode ser preparado antes de Finalizado, sem caixa, financeiro ou estoque.
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,status_atendimento,total,executores,descricao) VALUES(5,1,2,0,'[]','Com pecas'),(6,1,2,0,'[]','Cancelar rascunho')");
    jdbc.update("INSERT INTO produtos(codigo,nome,estoque_atual) VALUES(10,'Peca teste',5)");
    jdbc.update("""
        INSERT INTO compras(id,fornecedor_nome,data_compra,vencimento,chave_operacao,resumo_requisicao,subtotal,total,status,id_usuario_criacao)
        VALUES (1,'Fornecedor',CURRENT_DATE - INTERVAL 2 DAY,CURRENT_DATE,UUID(),REPEAT('a',64),3,3,'CONFIRMADA',1),
               (2,'Fornecedor',CURRENT_DATE - INTERVAL 1 DAY,CURRENT_DATE,UUID(),REPEAT('b',64),5,5,'CONFIRMADA',1),
               (3,'Fornecedor',CURRENT_DATE,CURRENT_DATE,UUID(),REPEAT('c',64),7,7,'CANCELADA',1)
        """);
    jdbc.update("""
        INSERT INTO compra_itens(id_compra,id_produto,nome,unidade_medida,quantidade,valor_unitario,valor_total)
        VALUES (1,10,'Peca teste','UN',1,3,3),(2,10,'Peca teste','UN',1,5,5),(3,10,'Peca teste','UN',1,7,7)
        """);
    var rascunho=venda(5);rascunho.setPagamentos(null);
    var peca=new OrcamentoItemRequest("PRODUTO",10,null,"Peca teste",new BigDecimal("2"),new BigDecimal("20"),BigDecimal.ZERO,BigDecimal.ZERO,2);
    rascunho.setItens(List.of(rascunho.getItens().get(0),peca));
    var salva=tx.execute(s->service.salvarRascunhoOs(5,rascunho));
    assertEquals("RASCUNHO",salva.getStatus());assertEquals(2,salva.getItens().size());
    assertEquals(0,new BigDecimal("140").compareTo(salva.getTotal_geral()));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos WHERE id_venda=?",Integer.class,salva.getId()));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE id_os=5",Integer.class));
    assertEquals(0,new BigDecimal("5").compareTo(jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=10",BigDecimal.class)));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(rascunho)));
    // Alteracao de itens preserva a mesma venda; somente o recebimento baixa as pecas.
    peca.setQuantidade(new BigDecimal("3"));
    assertEquals(salva.getId(),tx.execute(s->service.salvarRascunhoOs(5,rascunho)).getId());
    jdbc.update("UPDATE ordens_servico SET status_atendimento=3 WHERE id=5");
    rascunho.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("160"),null)));
    var paga=tx.execute(s->service.criarVenda(rascunho));assertEquals(0,salva.getId());assertTrue(paga.getId()>0);assertEquals("FINALIZADA",paga.getStatus());
    assertEquals(new BigDecimal("5.00"),jdbc.queryForObject("SELECT valor_custo_unitario FROM venda_itens WHERE id_venda=? AND id_produto=10",BigDecimal.class,paga.getId()));
    assertEquals(0,new BigDecimal("2").compareTo(jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=10",BigDecimal.class)));
    assertEquals(paga.getId(),tx.execute(s->service.criarVenda(rascunho)).getId());
    assertEquals(0,new BigDecimal("2").compareTo(jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=10",BigDecimal.class)));
    var osService=new br.com.flinformatica.sistema_controle_equipamentos.services.impl.AvulsoServiceImpl(new AvulsoRepository(named),usuario,mock(ClienteService.class),mock(EmpresaRepository.class),mock(NotificacaoService.class),mock(AtualizacoesService.class),service);
    assertThrows(DefaultErrorException.class, () -> tx.executeWithoutResult(s -> osService.alterarStatus(5, 2, "")));
    perfil("USER");
    assertThrows(DefaultErrorException.class, () -> tx.executeWithoutResult(s -> osService.alterarStatus(5, 4, "Cancelar paga")));
    perfil("ADMIN");
    tx.executeWithoutResult(s -> osService.alterarStatus(5, 4, "Cancelar paga"));
    tx.executeWithoutResult(s -> osService.alterarStatus(5, 4, "Repetir cancelamento"));
    assertEquals("CANCELADA", repository.buscarVendaPorId(paga.getId()).getStatus());
    assertEquals(4, jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=5", Integer.class));
    assertEquals(0, new BigDecimal("5").compareTo(jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=10", BigDecimal.class)));
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos WHERE id_venda=?", Integer.class, paga.getId()));
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_movimentos WHERE origem_tipo='VENDA' AND origem_id=?", Integer.class, paga.getId()));
    tx.executeWithoutResult(s -> osService.alterarStatus(4, 4, "Estornar recebimento anterior"));
    assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM ordem_servico_pagamentos WHERE id_ordem_servico=4", Integer.class));
    assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_movimentos WHERE origem_tipo='OS' AND origem_id=4", Integer.class));
    // Cancelamento conserva a venda e os itens para historico, sem movimentar estoque.
    jdbc.update("INSERT INTO orcamentos(id,origem_tipo,id_ordem_servico,cliente_nome,status) VALUES(60,'AVULSO',6,'Cliente teste','ABERTO')");
    var rejeitar = new RejeitarOrcamentoRequest();
    rejeitar.setId_orcamento(60);
    assertThrows(DefaultErrorException.class, () -> tx.execute(s -> service.rejeitarOrcamento(rejeitar)));
    assertEquals(2, jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=6", Integer.class));
    rejeitar.setMotivo("Cliente reprovou");
    assertEquals("REJEITADO", tx.execute(s -> service.rejeitarOrcamento(rejeitar)).getStatus());
    assertEquals(3, jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=6", Integer.class));
    assertTrue(jdbc.queryForObject("SELECT observacoes FROM ordens_servico WHERE id=6", String.class).contains("Cliente reprovou"));
    var cancelar=venda(6);cancelar.setPagamentos(null);var cancelada=tx.execute(s->service.salvarRascunhoOs(6,cancelar));
    tx.executeWithoutResult(s->osService.alterarStatus(6,4,"Cliente desistiu"));
    assertEquals(0,cancelada.getId());assertNull(repository.buscarVendaPorOs(6));assertEquals(1,repository.buscarPreparacaoOs(6).getItens().size());
    assertEquals(4,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=6",Integer.class));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.salvarRascunhoOs(6,cancelar)));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE id_os=6",Integer.class));
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,status_atendimento,total,executores,descricao) VALUES(7,1,3,0,'[]','Estoque insuficiente')");
    var semEstoque=venda(7);semEstoque.setPagamentos(null);var muitasPecas=new OrcamentoItemRequest("PRODUTO",10,null,"Sem estoque",new BigDecimal("20"),new BigDecimal("10"),BigDecimal.ZERO,BigDecimal.ZERO,1);semEstoque.setItens(List.of(muitasPecas));
    jdbc.update("INSERT INTO orcamentos(id,origem_tipo,id_ordem_servico,cliente_nome,status) VALUES(70,'AVULSO',7,'Cliente teste','ABERTO')");
    jdbc.update("INSERT INTO orcamento_itens(id_orcamento,tipo_item,descricao,quantidade,valor_unitario,valor_total,ordem) VALUES(70,'SERVICO','Servico',1,20,20,1)");
    assertThrows(DefaultErrorException.class, () -> tx.executeWithoutResult(s -> osService.alterarStatus(7, 2, "")));
    assertThrows(DefaultErrorException.class, () -> tx.execute(s -> service.salvarRascunhoOs(7, semEstoque)));
    var conversao = new AprovarOrcamentoRequest();
    conversao.setId_orcamento(70);
    assertThrows(DefaultErrorException.class, () -> tx.execute(s -> service.aprovarOrcamento(conversao)));
    var aprovado = tx.execute(s -> service.aprovarOrcamentoOs(70));
    assertEquals("APROVADO", aprovado.getStatus());
    assertNull(repository.buscarVendaPorOs(7));
    var pendente=tx.execute(s->service.salvarRascunhoOs(7,semEstoque));
    semEstoque.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("200"),null)));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.criarVenda(semEstoque)));
    assertEquals("RASCUNHO",repository.buscarPreparacaoOs(7).getStatus());
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM pagamentos WHERE id_venda=?",Integer.class,pendente.getId()));
    assertEquals(0,new BigDecimal("5").compareTo(jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=10",BigDecimal.class)));
    assertEquals("OS", paga.getOrigem_tipo());
    var diaFiltro = java.time.LocalDate.of(2020, 2, 3);
    var periodo = new PeriodoListagem(diaFiltro, diaFiltro);
    jdbc.update("UPDATE vendas SET origem_tipo='ATENDIMENTO', data_venda='2020-02-03 23:59:59' WHERE id=?", paga.getId());
    jdbc.update("UPDATE orcamentos SET criado_em='2020-02-03 23:59:59' WHERE id=70");
    jdbc.update("UPDATE ordens_servico SET data_inicio='2020-02-03 23:59:59' WHERE id=7");
    jdbc.update("UPDATE compras SET data_compra='2020-02-03' WHERE id=1");
    var vendasFiltradas = repository.listarVendasPorPagina(10, 1, "OS", periodo);
    assertEquals(1, vendasFiltradas.get("total"));
    assertEquals("OS", ((br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse)
            ((List<?>) vendasFiltradas.get("lista")).getFirst()).getOrigem_tipo());
    jdbc.update("UPDATE vendas SET id_ordem_servico=NULL, id_orcamento=70 WHERE id=?", paga.getId());
    assertEquals(1, repository.listarVendasPorPagina(10, 1, "OS", periodo).get("total"));
    jdbc.update("UPDATE vendas SET id_orcamento=NULL WHERE id=?", paga.getId());
    assertEquals(0, repository.listarVendasPorPagina(10, 1, "OS", periodo).get("total"));
    assertEquals(1, repository.listarVendasPorPagina(10, 1, "PDV", periodo).get("total"));
    jdbc.update("UPDATE vendas SET id_ordem_servico=5 WHERE id=?", paga.getId());
    assertEquals(1, repository.listarOrcamentosPorPagina(10, 1, "", "", periodo).get("total"));
    var osRepository = new AvulsoRepository(named);
    assertEquals(1, osRepository.listarPorPagina(10, 1, periodo).get("total"));
    assertEquals(1, osRepository.listarPorAtributoEPagina(10, 1, "Cliente", "nome", periodo).get("total"));
    assertEquals(1L, new CompraRepository(named).listar(1, 10, "", periodo).get("total"));
    assertEquals(0, repository.listarVendasPorPagina(10, 1, "", new PeriodoListagem(diaFiltro.plusDays(1), diaFiltro.plusDays(1))).get("total"));
    jdbc.update("""
        INSERT INTO empresas(id,nome_fantasia,razao_social,possui_contrato,data_inicio,data_fim)
        VALUES(21,'Com contrato','Com contrato',TRUE,CURRENT_DATE-INTERVAL 1 DAY,CURRENT_DATE+INTERVAL 1 DAY)
        """);
    jdbc.update("""
        INSERT INTO ordens_servico(id,id_empresa,id_cliente,status_atendimento,total,executores,descricao,data_inicio)
        VALUES(21,21,NULL,3,100,'[]','Coberta',NOW()),(22,NULL,1,3,0,'[]','Avulsa',NOW()),
              (23,21,NULL,3,0,'[]','Peças e serviços',NOW()),(24,NULL,1,3,0,'[]','Cortesia',NOW()),
              (25,21,NULL,3,0,'[]','Serviço fora da cobertura',NOW())
        """);
    var servico = new OrcamentoItemRequest("SERVICO",null,null,"Serviço executado",BigDecimal.ONE,new BigDecimal("100"),BigDecimal.ZERO,BigDecimal.ZERO,1);
    var coberta = venda(21);
    coberta.setItens(List.of(servico));
    coberta.setPagamentos(List.of());
    var avulsa = venda(22);
    avulsa.setItens(List.of(servico));
    avulsa.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("100"),null)));
    int vendasAntes = jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class);
    assertEquals(0,tx.execute(s->service.salvarRascunhoOs(21,coberta)).getId());
    var concluida = tx.execute(s->service.criarVenda(coberta));
    assertEquals(0,concluida.getTotal_geral().signum());
    assertEquals(new BigDecimal("100.00"),concluida.getItens().getFirst().getValor_desconto());
    assertEquals(0,tx.execute(s->service.criarVenda(coberta)).getId());
    var cortesia = venda(24);
    cortesia.getItens().getFirst().setPercentual_desconto(new BigDecimal("100"));
    cortesia.setPagamentos(List.of());
    var saldoAnterior = jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=11",BigDecimal.class);
    assertEquals(0,tx.execute(s->service.criarVenda(cortesia)).getId());
    assertEquals(saldoAnterior,jdbc.queryForObject("SELECT estoque_atual FROM produtos WHERE codigo=11",BigDecimal.class));
    assertEquals(vendasAntes,jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE id_os=21",Integer.class));
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE id_os=24",Integer.class));
    var vendaServico = tx.execute(s->service.criarVenda(avulsa));
    assertTrue(vendaServico.getId()>0);
    assertEquals(new BigDecimal("100.00"),vendaServico.getTotal_geral());
    assertEquals(0,jdbc.queryForObject("SELECT COUNT(*) FROM financeiro_documentos WHERE origem_tipo='OS' AND origem_id=22",Integer.class));
    var mista = venda(23);
    mista.setItens(List.of(servico,mista.getItens().getFirst()));
    assertEquals(new BigDecimal("100.00"),tx.execute(s->service.criarVenda(mista)).getTotal_geral());
    var excecao = venda(25);
    jdbc.update("INSERT INTO servicos(codigo,nome,valor_padrao) VALUES(80,'Mão de obra',150)");
    var maoDeObra = new OrcamentoItemRequest("SERVICO",null,80,"Mão de obra",BigDecimal.ONE,
            new BigDecimal("100"),new BigDecimal("25"),BigDecimal.ZERO,1);
    maoDeObra.setDesconto_definido(true);
    excecao.setItens(List.of(maoDeObra));
    excecao.setPagamentos(List.of());
    assertEquals(new BigDecimal("75.00"),tx.execute(s->service.salvarRascunhoOs(25,excecao)).getTotal_geral());
    var itemSalvo = service.buscarVendaPorOs(25).getItens().getFirst();
    assertEquals("Mão de obra",itemSalvo.getDescricao());
    assertTrue(itemSalvo.getDesconto_definido());
    maoDeObra.setValor_unitario(new BigDecimal("120"));
    maoDeObra.setPercentual_desconto(BigDecimal.ZERO);
    excecao.setPagamentos(List.of(new PagamentoVendaRequest(null,"PIX",new BigDecimal("120"),null)));
    var vendaExcecao = tx.execute(s->service.criarVenda(excecao));
    assertTrue(vendaExcecao.getId()>0);
    assertEquals(new BigDecimal("120.00"),vendaExcecao.getTotal_geral());
    assertEquals(new BigDecimal("0.00"),vendaExcecao.getItens().getFirst().getValor_desconto());
    assertEquals(new BigDecimal("150.00"),jdbc.queryForObject("SELECT valor_padrao FROM servicos WHERE codigo=80",BigDecimal.class));
    jdbc.update("INSERT INTO chamados(id,id_empresa,descricao,data_inicio,data_fim,solicitante) VALUES(90,21,'Teste',NOW(),NOW(),'Cliente')");
    jdbc.update("INSERT INTO ordens_servico(id,id_chamado,id_empresa,status_atendimento,total,executores,descricao) VALUES(90,90,21,3,0,'[]','Teste')");
    jdbc.update("INSERT INTO orcamentos(id,origem_tipo,id_ordem_servico,cliente_nome,status,total_geral) VALUES(90,'AVULSO',90,'Empresa','APROVADO',20)");
    jdbc.update("INSERT INTO orcamento_itens(id_orcamento,tipo_item,descricao,quantidade,valor_unitario,valor_total,ordem) VALUES(90,'SERVICO','Servico',1,20,20,1)");
    assertEquals(Boolean.FALSE, tx.execute(s -> service.concluirChamadoSemCobranca(90)));
    assertEquals(3, jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=90",Integer.class));
    jdbc.update("UPDATE orcamentos SET desconto_financeiro=20,total_geral=0 WHERE id=90");
    assertEquals(Boolean.TRUE,tx.execute(s -> service.concluirChamadoSemCobranca(90)));
    assertEquals(6, jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=90",Integer.class));
    assertNull(repository.buscarVendaPorOs(90));
    assertThrows(DefaultErrorException.class,()->tx.execute(s->service.concluirChamadoSemCobranca(3)));
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,status_atendimento,total,executores,descricao) VALUES(92,1,4,0,'[]','Retomada')");
    jdbc.update("INSERT INTO orcamentos(id,origem_tipo,id_ordem_servico,cliente_nome,status,total_geral) VALUES(92,'AVULSO',92,'Cliente','REJEITADO',45)");
    for (int destino : List.of(1,5)) {
        tx.executeWithoutResult(s -> osService.moverNoQuadro(92,destino,""));
        assertEquals("REABERTO",repository.buscarOrcamentoPorId(92).getStatus());
        tx.executeWithoutResult(s -> osService.moverNoQuadro(92,4,"Cancelar"));
        jdbc.update("UPDATE orcamentos SET status='APROVADO',aprovado_em=NOW() WHERE id=92");
    }
    assertThrows(DefaultErrorException.class, () -> tx.executeWithoutResult(s -> osService.moverNoQuadro(92,3,"")));
    assertEquals(4,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=92",Integer.class));
    jdbc.update("INSERT INTO orcamento_itens(id_orcamento,tipo_item,descricao,quantidade,valor_unitario,valor_total,ordem) VALUES(92,'SERVICO','Servico',1,45,45,1)");
    jdbc.update("UPDATE orcamentos SET status='REJEITADO' WHERE id=92");
    tx.executeWithoutResult(s -> osService.moverNoQuadro(92,3,""));
    var retomado = repository.buscarOrcamentoPorId(92);
    assertEquals("APROVADO",retomado.getStatus());
    assertEquals(1,retomado.getItens().size());
    assertEquals(new BigDecimal("45.00"),retomado.getTotal_geral());
    assertNull(repository.buscarVendaPorOs(92));
    int quantidadeVendas=jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class);
    jdbc.execute("CREATE TRIGGER falhar_conclusao BEFORE UPDATE ON ordens_servico FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='falha atomica'");
    assertThrows(Exception.class,()->tx.execute(s->service.criarVenda(venda(3))));assertEquals(quantidadeVendas,jdbc.queryForObject("SELECT COUNT(*) FROM vendas",Integer.class));assertEquals(3,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=3",Integer.class));
    assertThrows(Exception.class,()->tx.executeWithoutResult(s->osService.alterarStatus(7,4,"Falha no cancelamento")));
    assertEquals("RASCUNHO",repository.buscarPreparacaoOs(7).getStatus());assertEquals(3,jdbc.queryForObject("SELECT status_atendimento FROM ordens_servico WHERE id=7",Integer.class));
   }finally{conn.setCatalog(original);jdbc.execute("DROP DATABASE "+temp);SecurityContextHolder.clearContext();}
  }
 }
}
