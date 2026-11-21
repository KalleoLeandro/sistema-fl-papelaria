package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.DriverManager;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import br.com.flinformatica.sistema_controle_equipamentos.utils.ExecutoresUtils;
@EnabledIfEnvironmentVariable(named="EXECUTORES_TEST_MYSQL_URL",matches=".+")
class ExecutoresMySqlIntegrationTest {
 @Test void migraLegadosSemPerdasEAtribuiPrincipalSemSubstituir() throws Exception {
  try(var conn=DriverManager.getConnection(System.getenv("EXECUTORES_TEST_MYSQL_URL"),"root","root")){
   var jdbc=new JdbcTemplate(new SingleConnectionDataSource(conn,true));String original=conn.getCatalog(),temp="executores_test_"+UUID.randomUUID().toString().replace("-","");jdbc.execute("CREATE DATABASE "+temp);
   try {
    for(String tabela:List.of("ordens_servico","chamados","manutencao"))jdbc.execute("CREATE TABLE "+temp+"."+tabela+" LIKE "+original+"."+tabela);
    conn.setCatalog(temp);
    jdbc.update("INSERT INTO ordens_servico(id,id_cliente,executores,descricao,status_atendimento,total) VALUES(1,1,?,'Legado',1,0)","[{\"id\":1,\"nome\":\"Ana\"},{\"id\":2,\"nome\":\"Bia\"}]");
    String sql=Files.readString(Path.of("../db/migrations/20261114_executores_principal.sql")).replace("USE sistema_controle_equipamentos;","");
    for(int vez=0;vez<2;vez++)for(String statement:sql.split(";"))if(!statement.isBlank())jdbc.execute(statement);
    assertEquals(1,jdbc.queryForObject("SELECT COUNT(*) FROM executores_legado_backup",Integer.class));
    var antes=ExecutoresUtils.ler(jdbc.queryForObject("SELECT executores FROM ordens_servico WHERE id=1",String.class));assertEquals(2,antes.size());assertTrue(antes.get(0).path("principal").asBoolean());
    var repository=new AvulsoRepository(new NamedParameterJdbcTemplate(jdbc));repository.atribuirExecutor(1,9,"Outro");assertEquals(antes,ExecutoresUtils.ler(jdbc.queryForObject("SELECT executores FROM ordens_servico WHERE id=1",String.class)));
    jdbc.update("UPDATE ordens_servico SET executores=? WHERE id=1","[{\"id\":2,\"nome\":\"Bia\",\"principal\":false}]");repository.atribuirExecutor(1,9,"Outro");var depois=ExecutoresUtils.ler(jdbc.queryForObject("SELECT executores FROM ordens_servico WHERE id=1",String.class));assertEquals(2,depois.size());assertEquals(9,depois.get(0).path("id").asInt());assertFalse(depois.get(1).path("principal").asBoolean());
   }finally{conn.setCatalog(original);jdbc.execute("DROP DATABASE "+temp);}
  }
 }
}
