package br.com.flinformatica.sistema_controle_equipamentos.services;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.DetalhesProduto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.NotaFiscalXml;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CompraRequest;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.ClienteRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.CompraRepository;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.CompraRepository.ProdutoVinculado;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class ImportacaoXmlService {
    private final LeitorNotaFiscalXml leitor;
    private final CompraService compras;
    private final CompraRepository catalogo;
    private final ClienteRepository clientes;
    private final FornecedorService fornecedores;

    @Transactional(readOnly = true)
    public Cadastro previaCadastro(MultipartFile arquivo, TipoCadastro tipo) {
        var pessoa = leitor.lerCadastro(arquivo, tipo == TipoCadastro.FORNECEDOR);
        return procurarCadastro(pessoa, tipo);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Cadastro confirmarCadastro(MultipartFile arquivo, TipoCadastro tipo, NotaFiscalXml.Pessoa editado) {
        var original = leitor.lerCadastro(arquivo, tipo == TipoCadastro.FORNECEDOR);
        var pessoa = revisarPessoa(original, editado);

        catalogo.bloquearCatalogo();
        var atual = procurarCadastro(pessoa, tipo);
        if (atual.existente()) return atual;

        int id = tipo == TipoCadastro.FORNECEDOR ? fornecedores.cadastrar(novoFornecedor(pessoa)) : obterCliente(pessoa);
        return new Cadastro(pessoa, Math.abs(id), id < 0, false);
    }

    private Cadastro procurarCadastro(NotaFiscalXml.Pessoa pessoa, TipoCadastro tipo) {
        if (tipo == TipoCadastro.FORNECEDOR) {
            var fornecedor = fornecedores.localizarPorDocumento(pessoa.documento());
            return new Cadastro(pessoa, fornecedor == null ? null : fornecedor.getId(), false, fornecedor != null);
        }
        var cliente = localizarCliente(pessoa);
        return new Cadastro(pessoa, cliente == null ? null : Math.abs(cliente.getId()),
                cliente != null && cliente.getId() < 0, cliente != null);
    }

    public enum TipoCadastro { CLIENTE, FORNECEDOR }
    public record Cadastro(NotaFiscalXml.Pessoa pessoa, Integer id, boolean empresa, boolean existente) {}

    @Transactional(readOnly = true)
    public Previa previa(MultipartFile arquivo) {
        return previa(arquivo, Map.of());
    }

    @Transactional(readOnly = true)
    public Previa previa(MultipartFile arquivo, Map<Integer, String> codigosBarras) {
        var nota = leitor.ler(arquivo, codigosBarras);
        var fornecedor = fornecedores.localizarPorDocumento(nota.fornecedor().documento());
        List<Associacao> associacoes = nota.itens().stream()
                .map(item -> conferirProduto(item)).toList();
        var vencimentos = nota.parcelas().stream().map(NotaFiscalXml.Parcela::vencimento)
                .filter(java.util.Objects::nonNull).distinct().toList();
        return new Previa(nota, fornecedor != null, catalogo.compraPorNfe(nota.chave()),
                vencimentos.size() == 1 ? vencimentos.getFirst() : null, associacoes);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Resultado confirmar(MultipartFile arquivo, Confirmacao dados) {
        var nota = leitor.ler(arquivo, dados.codigosBarras());
        if (!nota.chave().equals(dados.chave())) throw erro("O XML enviado mudou. Faça uma nova conferência.");
        var selecoes = dados.produtos() == null ? Map.<Integer, Integer>of() : dados.produtos();
        if (selecoes.entrySet().stream().anyMatch(e -> e.getKey() < 1 || e.getKey() > nota.itens().size()
                || e.getValue() == null || e.getValue() <= 0)) {
            throw erro("Confira os produtos selecionados.");
        }

        // O mesmo bloqueio protege a confirmação manual que usa a chave da NF-e.
        catalogo.bloquearCatalogo();
        Integer anterior = catalogo.compraPorNfe(nota.chave());
        if (anterior != null) return resultado(anterior, true);

        var emitente = revisarPessoa(nota.fornecedor(), dados.fornecedor());
        var fornecedor = fornecedores.localizarPorDocumento(emitente.documento());
        int idFornecedor = fornecedor == null ? fornecedores.cadastrar(novoFornecedor(emitente)) : fornecedor.getId();
        var compra = montarCompra(nota, dados.vencimento(), idFornecedor);
        Map<String, Integer> escolhidos = reunirSelecoes(nota, selecoes);
        compra.setItens(nota.itens().stream()
                .map(item -> montarItem(item, escolhidos, dados)).toList());
        int compraId = compras.registrarXml(compra, nota.subtotal(), nota.total(),
                nota.itens().stream().map(NotaFiscalXml.Item::total).toList());

        return resultado(compraId, false);
    }

    private Associacao conferirProduto(NotaFiscalXml.Item item) {
        ProdutoVinculado produto = null;
        if (item.codigoBarras() != null) {
            var ids = catalogo.procurarCodigoBarras(item.codigoBarras());
            if (ids.size() > 1) {
                return new Associacao(item.linha(), null, "Selecione o produto para este código.",
                        ids.stream().map(catalogo::produtoPorId).toList());
            }
            if (!ids.isEmpty()) produto = catalogo.produtoPorId(ids.getFirst());
        }
        String conflito = null;
        if (produto != null && !produto.ativo()) conflito = "O produto encontrado está inativo.";
        else if (produto != null && !produto.unidade().trim().equalsIgnoreCase(item.unidade().trim())) {
            conflito = "A unidade do catálogo é diferente da unidade da NF-e.";
        }
        return new Associacao(item.linha(), produto, conflito, List.of());
    }

    private Map<String, Integer> reunirSelecoes(NotaFiscalXml nota, Map<Integer, Integer> selecoes) {
        Map<String, Integer> escolhidos = new HashMap<>();
        for (var item : nota.itens()) {
            Integer selecionado = selecoes.get(item.linha());
            if (selecionado == null) continue;
            if (item.codigoBarras() != null) {
                var ids = catalogo.procurarCodigoBarras(item.codigoBarras());
                if (ids.size() < 2 || !ids.contains(selecionado)) {
                    throw erro("Confira o produto selecionado para o código " + item.codigoBarras() + ".");
                }
                continue;
            }
            Integer anterior = escolhidos.putIfAbsent(item.codigo(), selecionado);
            if (anterior != null && !anterior.equals(selecionado)) {
                throw erro("Selecione o mesmo produto para todas as linhas com o código " + item.codigo() + ".");
            }
        }
        return escolhidos;
    }

    private CompraRequest.Item montarItem(NotaFiscalXml.Item item, Map<String, Integer> escolhidos, Confirmacao dados) {
        Integer selecionado = escolhidos.get(item.codigo());
        var entrada = new CompraRequest.Item();
        entrada.setId_produto(item.codigoBarras() == null ? selecionado :
                dados.produtos() == null ? null : dados.produtos().get(item.linha()));
        entrada.setCodigo(item.codigoBarras());
        if (item.cest() != null && item.cest().matches("[0-9]{6,7}")) {
            entrada.setDetalhes(new DetalhesProduto(null, null, null, null, item.cest()));
        }
        if (item.ncm() != null && item.ncm().matches("[0-9]{8}")) entrada.setNcm(item.ncm());
        String nome = dados.nomes() == null ? item.nome() : dados.nomes().getOrDefault(item.linha(), item.nome());
        entrada.setNome(nome == null ? null : nome.trim());
        entrada.setDescricao(entrada.getNome());
        entrada.setUnidade_medida(item.unidade().toUpperCase(Locale.ROOT));
        entrada.setQuantidade(item.quantidade().setScale(3, RoundingMode.UNNECESSARY));
        entrada.setValor_unitario(item.unitario().setScale(2, RoundingMode.HALF_UP));
        entrada.setValor_venda(dados.valoresVenda() == null ? null : dados.valoresVenda().get(item.linha()));
        entrada.setEstoque_minimo(dados.estoquesMinimos() == null ? null : dados.estoquesMinimos().get(item.linha()));
        return entrada;
    }

    private CompraRequest montarCompra(NotaFiscalXml nota, LocalDate vencimento, int fornecedor) {
        var compra = new CompraRequest();
        compra.setId_fornecedor(fornecedor);
        compra.setData_compra(nota.emissao());
        compra.setVencimento(vencimento);
        compra.setNumero_documento(nota.numero() + " / " + nota.serie());
        compra.setChave_nfe(nota.chave());
        compra.setChave_operacao(UUID.nameUUIDFromBytes(("NF-e:" + nota.chave()).getBytes(StandardCharsets.US_ASCII)).toString());
        compra.setDesconto(nota.desconto());
        compra.setFrete(nota.frete());
        compra.setOutras_despesas(nota.outrasDespesas());
        compra.setObservacoes("Importação da NF-e " + nota.chave());
        return compra;
    }

    private Resultado resultado(int compra, boolean existente) {
        var dados = catalogo.buscar(compra);
        var titulo = (Number) dados.get("id_titulo_financeiro");
        return new Resultado(compra, titulo == null ? null : titulo.intValue(), existente,
                (String) dados.get("status"), LocalDate.parse(dados.get("vencimento").toString()));
    }

    private ClienteResponse localizarCliente(NotaFiscalXml.Pessoa pessoa) {
        if ("j".equals(pessoa.tipo())) {
            var empresa = clientes.buscarEmpresaPorDocumentoNormalizado(pessoa.documento());
            if (empresa != null) return empresa;
        }
        return clientes.buscarPorDocumentoNormalizado(pessoa.documento());
    }

    private int obterCliente(NotaFiscalXml.Pessoa pessoa) {
        var existente = localizarCliente(pessoa);
        if (existente != null) return existente.getId();
        var endereco = pessoa.endereco();
        var cliente = ClienteResponse.builder()
                .nome(limitar(pessoa.nome(), 120)).documento(pessoa.documento())
                .cep(limitar(endereco.cep(), 15)).endereco(limitar(endereco.logradouro(), 100))
                .numero(numero(endereco.numero())).complemento(limitar(endereco.complemento(), 50))
                .bairro(limitar(endereco.bairro(), 100)).cidade(limitar(endereco.cidade(), 100))
                .uf(limitar(endereco.uf(), 2)).telefone(limitar(endereco.telefone(), 20))
                .email(limitar(pessoa.email(), 64)).build();
        clientes.cadastrar(cliente, pessoa.documento());
        return clientes.buscarPorDocumentoNormalizado(pessoa.documento()).getId();
    }

    private Fornecedor novoFornecedor(NotaFiscalXml.Pessoa pessoa) {
        var endereco = pessoa.endereco();
        var fornecedor = new Fornecedor();
        fornecedor.setTipo_pessoa(pessoa.tipo());
        fornecedor.setDocumento(pessoa.documento());
        fornecedor.setRazao_social(limitar(pessoa.nome(), 120));
        fornecedor.setNome_fantasia(limitar(pessoa.fantasia(), 120));
        fornecedor.setInscricao_estadual(limitar(pessoa.inscricaoEstadual(), 14));
        fornecedor.setInscricao_municipal(limitar(pessoa.inscricaoMunicipal(), 15));
        fornecedor.setCep(limitar(endereco.cep(), 8));
        fornecedor.setEndereco(limitar(endereco.logradouro(), 120));
        fornecedor.setNumero(limitar(endereco.numero(), 60));
        fornecedor.setComplemento(limitar(endereco.complemento(), 120));
        fornecedor.setBairro(limitar(endereco.bairro(), 60));
        fornecedor.setCidade(limitar(endereco.cidade(), 60));
        fornecedor.setUf(limitar(endereco.uf(), 2));
        fornecedor.setTelefone(limitar(endereco.telefone(), 20));
        fornecedor.setEmail(limitar(pessoa.email(), 254));
        return fornecedor;
    }

    private NotaFiscalXml.Pessoa revisarPessoa(NotaFiscalXml.Pessoa original, NotaFiscalXml.Pessoa editado) {
        if (editado == null) return original;
        String documento = FornecedorService.normalizarDocumento(editado.documento());
        String tipo = documento.length() == 11 ? "f" : "j";
        if (!FornecedorService.documentoValido(documento, tipo) || editado.nome() == null
                || editado.nome().isBlank() || editado.endereco() == null) {
            throw erro("Confira o nome, o CPF/CNPJ e o endereço informado.");
        }
        return new NotaFiscalXml.Pessoa(tipo, documento, editado.nome().trim(), editado.fantasia(),
                editado.inscricaoEstadual(), editado.inscricaoMunicipal(), editado.email(), editado.endereco());
    }

    private String limitar(String valor, int tamanho) {
        return valor == null || valor.length() <= tamanho ? valor : valor.substring(0, tamanho);
    }

    private Integer numero(String valor) {
        if (valor == null || !valor.matches("[0-9]{1,9}")) return null;
        return Integer.valueOf(valor);
    }

    private DefaultErrorException erro(String mensagem) {
        return new DefaultErrorException(mensagem, HttpStatus.BAD_REQUEST);
    }

    public record Confirmacao(@NotNull @Pattern(regexp = "[0-9]{44}") String chave,
            @NotNull LocalDate vencimento, Map<Integer, Integer> produtos, NotaFiscalXml.Pessoa fornecedor,
            Map<Integer, String> nomes, Map<Integer, BigDecimal> valoresVenda, Map<Integer, String> codigosBarras,
            Map<Integer, BigDecimal> estoquesMinimos) {}
    public record Previa(NotaFiscalXml nota, boolean fornecedorCadastrado,
            Integer compraExistente, LocalDate vencimento, List<Associacao> associacoes) {}
    public record Associacao(int linha, ProdutoVinculado produto, String conflito, List<ProdutoVinculado> opcoes) {}
    public record Resultado(int compra, Integer titulo, boolean existente, String status, LocalDate vencimento) {}
}
