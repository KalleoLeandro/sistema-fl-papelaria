package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

class ImportacaoXmlMySqlIntegrationTest {
    private static final String CHAVE = "1".repeat(44);
    private static final LocalDate VENCIMENTO = LocalDate.of(2026, 6, 25);

    @Test
    void aceitaCincoMegabytesERejeitaUmByteAcima() throws java.io.IOException {
        int limite = 5 * 1024 * 1024;
        byte[] nota = xml(CHAVE, "Cabo").getBytes();
        byte[] arquivo = java.util.Arrays.copyOf(nota, limite);
        java.util.Arrays.fill(arquivo, nota.length, arquivo.length, (byte) ' ');
        var leitor = new LeitorNotaFiscalXml();
        assertEquals(CHAVE, leitor.ler(new MockMultipartFile("arquivo", arquivo)).chave());
        assertThrows(DefaultErrorException.class, () ->
                leitor.ler(new MockMultipartFile("arquivo", java.util.Arrays.copyOf(arquivo, limite + 1))));
    }

    @Test
    void bloqueiaDoctypeELeValoresFiscaisSemArredondarOPrecoOriginal() {
        var leitor = new LeitorNotaFiscalXml();
        var nota = leitor.ler(xml(CHAVE, "Cabo"));
        assertEquals(CHAVE, nota.chave());
        assertEquals("11222333000181", nota.fornecedor().documento());
        assertEquals("52998224725", leitor.lerCadastro(xml(CHAVE, "Cabo"), false).documento());
        assertEquals(VENCIMENTO, nota.parcelas().getFirst().vencimento());
        assertEquals(new BigDecimal("1.2345"), nota.itens().getFirst().unitario());
        assertEquals(new BigDecimal("4.31"), nota.total());
        assertNull(nota.itens().getFirst().codigoBarras());
        assertEquals("7894900011517", leitor.ler(xml(CHAVE, "Cabo", "7894900011517"))
                .itens().getFirst().codigoBarras());
        assertThrows(DefaultErrorException.class, () -> leitor.ler(xml(CHAVE, "Cabo", "7894900011510")));
        var inseguro = new MockMultipartFile("arquivo", "nota.xml", "application/xml",
                ("<!DOCTYPE NFe [<!ENTITY x SYSTEM 'file:///nota'>]><NFe xmlns='http://www.portalfiscal.inf.br/nfe'>&x;</NFe>")
                        .getBytes(StandardCharsets.UTF_8));
        assertThrows(DefaultErrorException.class, () -> leitor.ler(inseguro));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "COMPRAS_TEST_MYSQL_URL", matches = ".+")
    void importaUmaVezReutilizaCadastrosEEstornaComACompra() throws Exception {
        String url = System.getenv("COMPRAS_TEST_MYSQL_URL");
        var fontePrincipal = new DriverManagerDataSource(url, "root",System.getenv().getOrDefault("COMPRAS_TEST_MYSQL_PASSWORD","root"));
        String origem;
        try (var conexao = fontePrincipal.getConnection()) { origem = conexao.getCatalog(); }
        var admin = new JdbcTemplate(fontePrincipal);
        String banco = "xml_test_" + UUID.randomUUID().toString().replace("-", "");
        admin.execute("CREATE DATABASE " + banco);
        try (var validadores = Validation.buildDefaultValidatorFactory()) {
            for (String tabela : List.of("compras", "compra_itens", "compras_catalogo_lock", "os_preparacoes", "fornecedores",
                    "clientes", "empresas", "produtos", "produto_codigos", "financeiro_titulos", "financeiro_baixas",
                    "financeiro_vencimentos",
                    "vendas", "pagamentos", "ordens_servico", "ordem_servico_pagamentos", "orcamentos")) {
                admin.execute("CREATE TABLE " + banco + "." + tabela + " LIKE " + origem + "." + tabela);
            }
            var fonte = new DriverManagerDataSource(url, "root",System.getenv().getOrDefault("COMPRAS_TEST_MYSQL_PASSWORD","root"));
            fonte.setCatalog(banco);
            var jdbc = new JdbcTemplate(fonte);
            jdbc.update("INSERT INTO compras_catalogo_lock VALUES (1)");
            var named = new NamedParameterJdbcTemplate(jdbc);
            var catalogo = new CompraRepository(named);
            var financeiro = new FinanceiroRepository(named);
            String init = java.nio.file.Files.readString(java.nio.file.Path.of("../db/init.sql"));
            String views = init.substring(init.indexOf("CREATE OR REPLACE VIEW financeiro_documentos"),
                    init.indexOf("CREATE TABLE IF NOT EXISTS compras"));
            for (String sql : views.split(";")) {
                if (!sql.isBlank()) jdbc.execute(sql);
            }
            var usuario = mock(CurrentUserService.class);
            when(usuario.buscarIdUsuarioAtual()).thenReturn(1);
            var compras = new CompraService(catalogo, new EntradaProdutoService(catalogo), financeiro, usuario,
                    validadores.getValidator());
            var service = new ImportacaoXmlService(new LeitorNotaFiscalXml(), compras, catalogo,
                    new ClienteRepository(named), new FornecedorService(new FornecedorRepository(named)));
            var tx = new TransactionTemplate(new DataSourceTransactionManager(fonte));
            tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);

            var arquivo = xml(CHAVE, "Cabo");
            var previa = service.previa(arquivo);
            assertFalse(previa.fornecedorCadastrado());
            assertEquals(0, contar(jdbc, "compras"));
            String chaveFalha = "3".repeat(44);
            assertThrows(DefaultErrorException.class, () -> tx.execute(status -> service.confirmar(xml(chaveFalha, "Cabo"),
                    new ImportacaoXmlService.Confirmacao(chaveFalha, VENCIMENTO, Map.of(1, 99999), null, null, null, null, null))));
            assertEquals(0, contar(jdbc, "clientes"));
            assertEquals(0, contar(jdbc, "fornecedores"));
            assertEquals(0, contar(jdbc, "compras"));

            var confirmar = new ImportacaoXmlService.Confirmacao(CHAVE, VENCIMENTO, Map.of(), null, null, null, null, null);
            var resultado = tx.execute(status -> service.confirmar(arquivo, confirmar));
            assertNotNull(resultado);
            assertFalse(resultado.existente());
            assertEquals(0, contar(jdbc, "clientes"));
            assertEquals(1, contar(jdbc, "fornecedores"));
            assertNotNull(resultado.titulo());
            assertEquals("XML", jdbc.queryForObject("SELECT origem FROM compras", String.class));
            assertEquals(new BigDecimal("4.11"), jdbc.queryForObject("SELECT valor_total FROM compra_itens", BigDecimal.class));
            assertEquals(new BigDecimal("4.31"), jdbc.queryForObject("SELECT valor FROM financeiro_titulos", BigDecimal.class));
            assertEquals("PAGAR", jdbc.queryForObject("SELECT tipo FROM financeiro_titulos", String.class));
            assertEquals(VENCIMENTO, jdbc.queryForObject("SELECT vencimento FROM financeiro_titulos", LocalDate.class));

            var repetida = tx.execute(status -> service.confirmar(arquivo, confirmar));
            assertTrue(repetida.existente());
            assertEquals(resultado.compra(), repetida.compra());
            assertEquals(1, contar(jdbc, "financeiro_titulos"));

            String outraChave = "2".repeat(44);
            var outroArquivo = xml(outraChave, "Cabo");
            var outraPrevia = service.previa(outroArquivo);
            assertTrue(outraPrevia.fornecedorCadastrado());
            tx.execute(status -> service.confirmar(outroArquivo, new ImportacaoXmlService.Confirmacao(outraChave, VENCIMENTO, Map.of(), null, null, null, null, null)));
            assertEquals(0, contar(jdbc, "clientes"));
            assertEquals(1, contar(jdbc, "fornecedores"));
            assertEquals(1, contar(jdbc, "produtos"));
            assertEquals(new BigDecimal("6.666"), jdbc.queryForObject("SELECT estoque_atual FROM produtos", BigDecimal.class));

            var original = service.previaCadastro(arquivo, ImportacaoXmlService.TipoCadastro.CLIENTE).pessoa();
            var editado = new br.com.flinformatica.sistema_controle_equipamentos.models.dto.NotaFiscalXml.Pessoa(
                    original.tipo(), original.documento(), "Cliente revisado", null, null, null, null, original.endereco());
            var cliente = tx.execute(status -> service.confirmarCadastro(arquivo,
                    ImportacaoXmlService.TipoCadastro.CLIENTE, editado));
            assertEquals("Cliente revisado", jdbc.queryForObject("SELECT nome FROM clientes", String.class));
            assertFalse(cliente.existente());
            assertEquals(1, contar(jdbc, "clientes"));

            tx.executeWithoutResult(status -> compras.cancelar(resultado.compra(), "Cancelamento de teste"));
            assertEquals(new BigDecimal("3.333"), jdbc.queryForObject("SELECT estoque_atual FROM produtos", BigDecimal.class));
            assertTrue(jdbc.queryForObject("SELECT cancelado FROM financeiro_titulos WHERE id=?",
                    Boolean.class, resultado.titulo()));

            jdbc.update("""
                    INSERT INTO produtos(codigo,nome,descricao,estoque_atual,estoque_minimo,valor_venda)
                    VALUES (1012,'Produto do catálogo','Descrição original',5,4.500,30)
                    """);
            jdbc.update("INSERT INTO produto_codigos(id_produto,codigo) VALUES(1012,'07894900011517')");
            String chaveBarras = "4".repeat(44);
            var comBarras = xml(chaveBarras, "Nome recebido no XML", "7894900011517");
            var existente = service.previa(comBarras).associacoes().getFirst().produto();
            assertEquals("Produto do catálogo", existente.nome());
            assertEquals(new BigDecimal("5.000"), existente.estoque());
            assertEquals(new BigDecimal("4.500"), existente.estoqueMinimo());
            tx.execute(status -> service.confirmar(comBarras,
                    new ImportacaoXmlService.Confirmacao(chaveBarras, VENCIMENTO, Map.of(), null, null, null, null, null)));
            assertEquals(new BigDecimal("8.333"), jdbc.queryForObject(
                    "SELECT estoque_atual FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals(new BigDecimal("30.00"), jdbc.queryForObject(
                    "SELECT valor_venda FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals(new BigDecimal("4.500"), jdbc.queryForObject(
                    "SELECT estoque_minimo FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals("Descrição original", jdbc.queryForObject(
                    "SELECT descricao FROM produtos WHERE codigo=?", String.class, existente.id()));
            assertEquals(2, contar(jdbc, "produtos"));

            String chaveVinculo = "6".repeat(44);
            String notaEmRolos = xml(chaveVinculo, "Rolo sem GTIN").getResource().getContentAsString(StandardCharsets.UTF_8)
                    .replace("<uCom>UN</uCom>", "<uCom>RL</uCom><uTrib>UN</uTrib><qTrib>12.0000</qTrib>")
                    .replace("<qCom>3.3330</qCom><vUnCom>1.2345</vUnCom>", "<qCom>1.0000</qCom><vUnCom>4.11</vUnCom>");
            var arquivoEmRolos = new MockMultipartFile("arquivo", "nota.xml", "application/xml",
                    notaEmRolos.getBytes(StandardCharsets.UTF_8));
            var vinculo = tx.execute(status -> service.confirmar(arquivoEmRolos,
                    new ImportacaoXmlService.Confirmacao(chaveVinculo, VENCIMENTO, Map.of(1, existente.id()), null, null, Map.of(1, new BigDecimal("45.50")), null, Map.of(1, new BigDecimal("2.500")))));
            assertEquals(new BigDecimal("9.333"), jdbc.queryForObject(
                    "SELECT estoque_atual FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals("UN", jdbc.queryForObject(
                    "SELECT unidade_medida FROM compra_itens WHERE id_compra=?", String.class, vinculo.compra()));
            assertEquals(new BigDecimal("30.00"), jdbc.queryForObject(
                    "SELECT valor_venda FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals(new BigDecimal("4.500"), jdbc.queryForObject(
                    "SELECT estoque_minimo FROM produtos WHERE codigo=?", BigDecimal.class, existente.id()));
            assertEquals("Descrição original", jdbc.queryForObject(
                    "SELECT descricao FROM produtos WHERE codigo=?", String.class, existente.id()));
            assertEquals(2, contar(jdbc, "produtos"));

            String chaveNovo = "5".repeat(44);
            var barrasNovo = xml(chaveNovo, "Produto do catálogo");
            var gtinDigitado = Map.of(1, "7894900011524");
            assertThrows(DefaultErrorException.class, () -> service.previa(barrasNovo, Map.of(1, "7894900011520")));
            assertEquals(existente.id(), service.previa(barrasNovo, Map.of(1, "7894900011517"))
                    .associacoes().getFirst().produto().id());
            assertNull(service.previa(barrasNovo, gtinDigitado).associacoes().getFirst().produto());
            tx.execute(status -> service.confirmar(barrasNovo,
                    new ImportacaoXmlService.Confirmacao(chaveNovo, VENCIMENTO, Map.of(), null, Map.of(1, "Nome revisado"), Map.of(1, new BigDecimal("15.90")), gtinDigitado, Map.of(1, new BigDecimal("3.125")))));
            assertEquals(3, contar(jdbc, "produtos"));
            assertEquals(new BigDecimal("3.333"), jdbc.queryForObject(
                    "SELECT estoque_atual FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='7894900011524')", BigDecimal.class));
            assertEquals(new BigDecimal("15.90"), jdbc.queryForObject(
                    "SELECT valor_venda FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='7894900011524')", BigDecimal.class));
            assertEquals(new BigDecimal("3.125"), jdbc.queryForObject(
                    "SELECT estoque_minimo FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='7894900011524')", BigDecimal.class));
            assertEquals("Fornecedor Principal: Fornecedor XML\nNome revisado", jdbc.queryForObject(
                    "SELECT descricao FROM produtos WHERE codigo=(SELECT id_produto FROM produto_codigos WHERE codigo='7894900011524')", String.class));

            jdbc.update("INSERT INTO produtos(codigo,nome) VALUES(2000,'Legado duplicado')");jdbc.update("INSERT INTO produto_codigos(id_produto,codigo) VALUES(2000,'7894900011517')");
            assertNotNull(service.previa(comBarras).associacoes().getFirst().conflito());
            assertEquals(2, service.previa(comBarras).associacoes().getFirst().opcoes().size());
        } finally {
            admin.execute("DROP DATABASE " + banco);
        }
    }

    private int contar(JdbcTemplate jdbc, String tabela) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + tabela, Integer.class);
    }

    private MockMultipartFile xml(String chave, String nome) {
        return xml(chave, nome, "SEM GTIN");
    }

    private MockMultipartFile xml(String chave, String nome, String barras) {
        String conteudo = """
                <nfeProc xmlns="http://www.portalfiscal.inf.br/nfe">
                  <NFe><infNFe Id="NFe%s">
                    <ide><mod>55</mod><tpNF>1</tpNF><serie>1</serie><nNF>37</nNF><dhEmi>2026-05-20T15:30:00-03:00</dhEmi></ide>
                    <emit><CNPJ>11222333000181</CNPJ><xNome>Fornecedor XML</xNome></emit>
                    <dest><CPF>52998224725</CPF><xNome>Cliente XML</xNome></dest>
                    <det nItem="1"><prod><cProd>A-10</cProd><cEAN>%s</cEAN><xProd>%s</xProd><uCom>UN</uCom>
                      <qCom>3.3330</qCom><vUnCom>1.2345</vUnCom><vProd>4.11</vProd>
                    </prod></det>
                    <total><ICMSTot><vProd>4.11</vProd><vNF>4.31</vNF></ICMSTot></total>
                    <cobr><dup><nDup>001</nDup><dVenc>2026-06-25</dVenc><vDup>4.31</vDup></dup></cobr>
                  </infNFe></NFe>
                  <protNFe><infProt><chNFe>%s</chNFe><cStat>100</cStat></infProt></protNFe>
                </nfeProc>
                """.formatted(chave, barras, nome, chave);
        return new MockMultipartFile("arquivo", "nota.xml", "application/xml", conteudo.getBytes(StandardCharsets.UTF_8));
    }
}
