package br.com.flinformatica.sistema_controle_equipamentos.repositories;
import static org.junit.jupiter.api.Assertions.*;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.dao.DuplicateKeyException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
import br.com.flinformatica.sistema_controle_equipamentos.services.FornecedorService;
@EnabledIfEnvironmentVariable(named="FORNECEDOR_TEST_MYSQL_URL", matches=".+")
class FornecedorMySqlIntegrationTest {
    @Test void cadastraListaPesquisaEAtualizaSemAlterarDadosDaAplicacao() throws Exception {
        try (var connection = DriverManager.getConnection(System.getenv("FORNECEDOR_TEST_MYSQL_URL"), "root", "root")) {
            var source = new SingleConnectionDataSource(connection, true);
            var jdbc = new JdbcTemplate(source);
            String original = connection.getCatalog();
            String temporario = "fornecedor_test_" + java.util.UUID.randomUUID().toString().replace("-", "");
            jdbc.execute("CREATE DATABASE " + temporario);
            try {
                jdbc.execute("CREATE TABLE " + temporario + ".fornecedores LIKE " + original + ".fornecedores");
                connection.setCatalog(temporario);
                var repository = new FornecedorRepository(new NamedParameterJdbcTemplate(source));
                var service = new FornecedorService(repository);
                var f = new Fornecedor(); f.setTipo_pessoa("j"); f.setDocumento("11.222.333/0001-81");
                f.setRazao_social("Fornecedor de teste"); f.setNome_fantasia("Loja"); f.setNumero("S/N");
                f.setInscricao_estadual("ISENTO"); f.setInscricao_municipal("001234"); f.setEmail("teste@example.com");
                int id = service.cadastrar(f);
                var salvo = service.buscarPorId(id);
                assertEquals("11222333000181", salvo.getDocumento()); assertEquals("S/N", salvo.getNumero());
                assertEquals("001234", salvo.getInscricao_municipal()); assertEquals("ISENTO", salvo.getInscricao_estadual());
                assertNotNull(salvo.getCriado_em()); assertNotNull(salvo.getAtualizado_em());
                assertEquals(1L, service.listar(1, 25, "Loja").get("total"));
                assertEquals(1L, service.listar(1, 25, "11.222.333").get("total"));
                assertEquals(0L, service.listar(1, 25, "Inexistente").get("total"));
                assertEquals(id, service.buscarPorDocumento("11.222.333/0001-81").getId());
                salvo.setNumero("100-A"); salvo.setNome_fantasia("Novo nome");
                service.atualizar(id, salvo);
                assertEquals("100-A", service.buscarPorId(id).getNumero());
                assertEquals("Novo nome", service.buscarPorId(id).getNome_fantasia());
                assertEquals(salvo.getCriado_em(), service.buscarPorId(id).getCriado_em());
                for (String nome : new String[] {"Freelancer A", "Freelancer B"}) {
                    var semDocumento = new Fornecedor(); semDocumento.setTipo_pessoa("f"); semDocumento.setDocumento("");
                    semDocumento.setRazao_social(nome);
                    assertNull(service.buscarPorId(service.cadastrar(semDocumento)).getDocumento());
                }
                assertEquals(2L, service.listar(1, 25, "Freelancer").get("total"));
                assertThrows(DuplicateKeyException.class, () -> repository.cadastrar(salvo));
            } finally { connection.setCatalog(original); jdbc.execute("DROP DATABASE " + temporario); }
        }
    }
}
