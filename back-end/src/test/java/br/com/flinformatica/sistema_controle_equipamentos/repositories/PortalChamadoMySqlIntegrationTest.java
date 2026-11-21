package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.sql.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import jakarta.validation.Validation;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AbrirChamadoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CadastrarAvulsoRequest;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@EnabledIfEnvironmentVariable(named="PORTAL_TEST_MYSQL_URL",matches=".+")
class PortalChamadoMySqlIntegrationTest {
 @Test void migraHistoricoAbreOsSincronizaEIsolaEmpresas() throws Exception {
  String url=System.getenv("PORTAL_TEST_MYSQL_URL");try(var conn=DriverManager.getConnection(url,"root","root");var validadores=Validation.buildDefaultValidatorFactory()){
   var jdbc=new JdbcTemplate(new SingleConnectionDataSource(conn,true));String original=conn.getCatalog(),temp="portal_test_"+UUID.randomUUID().toString().replace("-","");jdbc.execute("CREATE DATABASE "+temp);
   try{
    for(String table:List.of("login","clientes","empresas","chamados","ordens_servico","ordem_servico_pagamentos","orcamentos","orcamento_itens"))jdbc.execute("CREATE TABLE "+temp+"."+table+" LIKE "+original+"."+table);
    conn.setCatalog(temp);
    jdbc.update("INSERT INTO empresas(id,nome_fantasia,razao_social,possui_contrato,data_inicio,data_fim) VALUES(1,'Empresa A','Empresa A',TRUE,'2020-01-01','2099-12-31'),(2,'Empresa B','Empresa B',TRUE,'2020-01-01','2099-12-31')");
    jdbc.update("INSERT INTO chamados(id,id_empresa,descricao,solicitante,data_inicio,data_fim,executores,status_atendimento) VALUES(10,1,'Historico preservado','Antigo','2026-01-01','2026-01-02','[]',3)");
    String init=Files.readString(Path.of("../db/init.sql"));
    String migration=init.substring(init.indexOf("SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='login' AND COLUMN_NAME='id_empresa')"));
    for(int rodada=0;rodada<2;rodada++){String antes=migration.substring(0,migration.indexOf("DELIMITER //"));for(String sql:antes.split(";"))if(!sql.isBlank())jdbc.execute(sql);String trigger=migration.substring(migration.indexOf("CREATE TRIGGER"),migration.lastIndexOf("END//")+3);jdbc.execute(trigger);}
    assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM ordens_servico",Integer.class));assertEquals("Historico preservado",jdbc.queryForObject("SELECT descricao FROM chamados WHERE id=10",String.class));
    jdbc.update("INSERT INTO login(id,nome,login,senha,perfil,id_empresa) VALUES(11,'Cliente A','cliente.a','teste','CLIENTE',1),(12,'Cliente B','cliente.b','teste','CLIENTE',2)");
    var named=new NamedParameterJdbcTemplate(jdbc);var repository=new PortalChamadoRepository(named);var usuario=mock(CurrentUserService.class);when(usuario.buscarIdUsuarioAtual()).thenReturn(11);var service=new PortalChamadoService(repository,usuario,validadores.getValidator(),mock(AtualizacoesService.class));var tx=new TransactionTemplate(new DataSourceTransactionManager(jdbc.getDataSource()));
    var request=new AbrirChamadoRequest("Solicitacao do cliente",UUID.randomUUID().toString(),"  Impressora sem rede  ");var chamado=tx.execute(s->service.abrir(request));int id=((Number)chamado.get("id")).intValue(),os=((Number)chamado.get("id_os")).intValue();
    var repositorioOs = new AvulsoRepository(named);
    assertEquals("Impressora sem rede", repositorioOs.listarQuadro().stream().filter(item -> item.getId() == os).findFirst().orElseThrow().getTitulo_chamado());
    assertEquals("Impressora sem rede", repositorioOs.buscarPorId(os).getTitulo_chamado());
    assertEquals("Solicitacao do cliente", jdbc.queryForObject("SELECT descricao FROM ordens_servico WHERE id=?", String.class, os));
    assertEquals(1,((Number)chamado.get("status_atendimento")).intValue());assertEquals("ALTA",chamado.get("prioridade"));assertNull(chamado.get("tipo_atendimento"));assertEquals("[]",chamado.get("executores"));
    assertEquals(id,((Number)tx.execute(s->service.abrir(request)).get("id")).intValue());assertEquals(2,jdbc.queryForObject("SELECT COUNT(*) FROM ordens_servico",Integer.class));
    jdbc.update("UPDATE ordens_servico SET status_atendimento=2,prioridade='BAIXA',executores=? WHERE id=?","[{\"id\":99,\"nome\":\"Tecnico\",\"principal\":true}]",os);
    assertEquals(2,jdbc.queryForObject("SELECT status_atendimento FROM chamados WHERE id=?",Integer.class,id));assertEquals("BAIXA",service.buscar(id).get("prioridade"));assertTrue(service.buscar(id).get("executores").toString().contains("Tecnico"));
    assertFalse(service.buscar(id).containsKey("total"));assertFalse(service.buscar(id).containsKey("observacoes"));
    var manual = new CadastrarAvulsoRequest();
    manual.setTitulo("  Configurar rede interna  ");
    manual.setDescricao("Descricao da OS manual");
    manual.setExecutores("[]");
    int idManual = repositorioOs.cadastrar(manual, 11, null, 1);
    assertEquals("Configurar rede interna", repositorioOs.listarQuadro().stream()
        .filter(item -> item.getId() == idManual).findFirst().orElseThrow().getTitulo_chamado());
    assertEquals("Configurar rede interna", repositorioOs.buscarPorId(idManual).getTitulo_chamado());
    assertEquals("Descricao da OS manual", jdbc.queryForObject("SELECT descricao FROM ordens_servico WHERE id=?", String.class, idManual));
    manual.setTitulo(null);
    manual.setDescricao("<p>Rede&nbsp;interna " + "x".repeat(70) + "</p>");
    int idSemTitulo = repositorioOs.cadastrar(manual, 11, null, 1);
    assertEquals("Rede interna " + "x".repeat(37), repositorioOs.listarQuadro().stream()
        .filter(item -> item.getId() == idSemTitulo).findFirst().orElseThrow().getTitulo_chamado());
    when(usuario.buscarIdUsuarioAtual()).thenReturn(12);assertThrows(DefaultErrorException.class,()->service.buscar(id));assertEquals(0L,service.listar(1,25).get("total"));
    when(usuario.buscarIdUsuarioAtual()).thenReturn(11);jdbc.update("UPDATE empresas SET possui_contrato=FALSE WHERE id=1");assertThrows(DefaultErrorException.class,()->tx.execute(s->service.abrir(new AbrirChamadoRequest("Outro",UUID.randomUUID().toString(),null))));assertNotNull(service.buscar(id));
    jdbc.update("UPDATE empresas SET possui_contrato=TRUE WHERE id=1");int quantidade=jdbc.queryForObject("SELECT COUNT(*) FROM chamados",Integer.class);jdbc.execute("CREATE TRIGGER falha_os BEFORE INSERT ON ordens_servico FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='falha de teste'");assertThrows(Exception.class,()->tx.execute(s->service.abrir(new AbrirChamadoRequest("Falha atomica",UUID.randomUUID().toString(),null))));assertEquals(quantidade,jdbc.queryForObject("SELECT COUNT(*) FROM chamados",Integer.class));
   }finally{conn.setCatalog(original);jdbc.execute("DROP DATABASE "+temp);}
  }
 }
}
