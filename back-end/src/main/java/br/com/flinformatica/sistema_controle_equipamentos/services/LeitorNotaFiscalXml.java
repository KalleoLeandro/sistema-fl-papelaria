package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.NotaFiscalXml;

@Component
public class LeitorNotaFiscalXml {
    private static final String NS = "http://www.portalfiscal.inf.br/nfe";
    private static final long LIMITE_ARQUIVO = 5L * 1024 * 1024;
    private static final BigDecimal LIMITE_DINHEIRO = new BigDecimal("9999999999.99");

    public NotaFiscalXml ler(MultipartFile arquivo) {
        return ler(arquivo, Map.of());
    }

    public NotaFiscalXml ler(MultipartFile arquivo, Map<Integer, String> codigosBarras) {
        var documento = lerDocumento(arquivo);
        Element inf = documento.inf();
        String chave = documento.chave();

        Element ide = obrigatorio(inf, "ide");
        if (!"55".equals(texto(ide, "mod")) || !"1".equals(texto(ide, "tpNF"))) {
            throw invalido("Use uma NF-e modelo 55 de saída emitida pelo fornecedor.");
        }
        var fornecedor = pessoa(obrigatorio(inf, "emit"), "enderEmit");
        var detalhes = filhos(inf, "det");
        if (detalhes.isEmpty() || detalhes.size() > 200) {
            throw invalido("A nota precisa conter de 1 a 200 itens.");
        }
        if (codigosBarras == null) codigosBarras = Map.of();
        if (codigosBarras.keySet().stream().anyMatch(linha -> linha < 1 || linha > detalhes.size())) {
            throw invalido("Confira as linhas dos códigos de barras informados.");
        }
        var itens = new ArrayList<NotaFiscalXml.Item>();
        for (Element detalhe : detalhes) {
            Element produto = obrigatorio(detalhe, "prod");
            String codigo = textoObrigatorio(produto, "cProd");
            String nome = textoObrigatorio(produto, "xProd");
            String unidade = textoObrigatorio(produto, "uCom");
            if (codigo.length() > 60 || nome.length() > 120 || unidade.length() > 20) {
                throw invalido("Código, descrição ou unidade fora do limite no item " + (itens.size() + 1) + ".");
            }
            BigDecimal quantidade = decimal(produto, "qCom", true);
            if (quantidade.signum() <= 0 || quantidade.stripTrailingZeros().scale() > 3
                    || quantidade.compareTo(new BigDecimal("999999999.999")) > 0) {
                throw invalido("A quantidade do item " + (itens.size() + 1) + " precisa caber no estoque com até três casas decimais.");
            }
            BigDecimal unitario = decimal(produto, "vUnCom", true);
            if (unitario.compareTo(LIMITE_DINHEIRO) > 0) throw invalido("Valor unitário acima do limite.");
            int linha = itens.size() + 1;
            String codigoBarras = validarCodigoBarras(codigosBarras.getOrDefault(linha, texto(produto, "cEAN")), linha);
            itens.add(new NotaFiscalXml.Item(linha, codigo, codigoBarras, texto(produto, "NCM"), texto(produto, "CEST"), nome, unidade,
                    quantidade, unitario, dinheiro(produto, "vProd", true)));
        }

        var parcelas = filhos(filho(inf, "cobr"), "dup").stream()
                .map(dup -> new NotaFiscalXml.Parcela(texto(dup, "nDup"),
                        texto(dup, "dVenc") == null ? null : data(texto(dup, "dVenc")),
                        dinheiro(dup, "vDup", true))).toList();
        Element totais = obrigatorio(obrigatorio(inf, "total"), "ICMSTot");
        String dataEmissao = texto(ide, "dhEmi");
        LocalDate emissao = data(dataEmissao == null ? textoObrigatorio(ide, "dEmi") : dataEmissao);
        BigDecimal total = dinheiro(totais, "vNF", true);
        if (total.signum() <= 0) throw invalido("O valor total da NF-e precisa ser positivo para gerar uma conta a pagar.");
        return new NotaFiscalXml(chave, textoObrigatorio(ide, "nNF"), textoObrigatorio(ide, "serie"),
                emissao, fornecedor, List.copyOf(itens), parcelas,
                dinheiro(totais, "vProd", true), dinheiro(totais, "vDesc", false),
                dinheiro(totais, "vFrete", false), dinheiro(totais, "vOutro", false), total);
    }

    public NotaFiscalXml.Pessoa lerCadastro(MultipartFile arquivo, boolean fornecedor) {
        Element inf = lerDocumento(arquivo).inf();
        return fornecedor ? pessoa(obrigatorio(inf, "emit"), "enderEmit")
                : pessoa(obrigatorio(inf, "dest"), "enderDest");
    }

    private DocumentoXml lerDocumento(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty() || arquivo.getSize() > LIMITE_ARQUIVO) {
            throw invalido("Selecione um arquivo XML de NF-e de até 5 MB.");
        }
        Element raiz = lerRaiz(arquivo);
        Element nfe = switch (raiz.getLocalName()) {
            case "NFe" -> raiz;
            case "nfeProc" -> {
                var notas = filhos(raiz, "NFe");
                if (notas.size() != 1) throw invalido("Selecione um XML com uma única NF-e.");
                yield notas.getFirst();
            }
            default -> throw invalido("Selecione um XML com uma única NF-e.");
        };
        Element inf = obrigatorio(nfe, "infNFe");
        String identidade = inf.getAttribute("Id");
        if (!identidade.matches("NFe[0-9]{44}")) throw invalido("Chave da NF-e inválida.");
        String chave = identidade.substring(3);
        validarProtocolo(raiz, chave);

        return new DocumentoXml(inf, chave);
    }

    private record DocumentoXml(Element inf, String chave) {}

    private String validarCodigoBarras(String codigo, int linha) {
        if (codigo == null || codigo.isBlank()) return null;
        codigo = codigo.trim();
        if ("SEM GTIN".equalsIgnoreCase(codigo)) return null;
        if (!codigo.matches("(?:[0-9]{8}|[0-9]{12,14})") || codigo.matches("0+")) {
            throw invalido("Código de barras inválido no item " + linha + ".");
        }
        int soma = 0;
        for (int i = codigo.length() - 2, peso = 3; i >= 0; i--, peso = 4 - peso) {
            soma += (codigo.charAt(i) - '0') * peso;
        }
        if ((10 - soma % 10) % 10 != codigo.charAt(codigo.length() - 1) - '0') {
            throw invalido("Dígito verificador do código de barras inválido no item " + linha + ".");
        }
        return codigo;
    }

    private Element lerRaiz(MultipartFile arquivo) {
        try (var stream = arquivo.getInputStream()) {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            var parser = factory.newDocumentBuilder();
            parser.setErrorHandler(new DefaultHandler());
            Element raiz = parser.parse(stream).getDocumentElement();
            if (!NS.equals(raiz.getNamespaceURI())) throw invalido("O arquivo não utiliza o leiaute XML da NF-e.");
            return raiz;
        } catch (SAXException | IOException erro) {
            throw invalido("Não foi possível ler o XML da NF-e.");
        } catch (ParserConfigurationException erro) {
            throw new IllegalStateException("Falha ao configurar a leitura de XML.", erro);
        }
    }

    private void validarProtocolo(Element raiz, String chave) {
        if (!"nfeProc".equals(raiz.getLocalName())) return;
        var protocolo = obrigatorio(obrigatorio(raiz, "protNFe"), "infProt");
        if (!chave.equals(texto(protocolo, "chNFe")) || !Set.of("100", "150").contains(textoObrigatorio(protocolo, "cStat"))) {
            throw invalido("O protocolo do XML não corresponde a uma autorização da NF-e informada.");
        }
    }

    private NotaFiscalXml.Pessoa pessoa(Element pessoa, String campoEndereco) {
        String cnpj = texto(pessoa, "CNPJ");
        String tipo = cnpj == null ? "f" : "j";
        String documento = FornecedorService.normalizarDocumento(cnpj == null ? texto(pessoa, "CPF") : cnpj);
        if (!FornecedorService.documentoValido(documento, tipo)) {
            throw invalido("CPF/CNPJ inválido no emitente ou destinatário.");
        }
        Element endereco = filho(pessoa, campoEndereco);
        var dadosEndereco = new NotaFiscalXml.Endereco(texto(endereco, "CEP"), texto(endereco, "xLgr"),
                texto(endereco, "nro"), texto(endereco, "xCpl"), texto(endereco, "xBairro"),
                texto(endereco, "xMun"), texto(endereco, "UF"), texto(endereco, "fone"));
        return new NotaFiscalXml.Pessoa(tipo, documento, textoObrigatorio(pessoa, "xNome"),
                texto(pessoa, "xFant"), texto(pessoa, "IE"), texto(pessoa, "IM"), texto(pessoa, "email"), dadosEndereco);
    }

    private BigDecimal dinheiro(Element pai, String campo, boolean exigido) {
        BigDecimal valor = decimal(pai, campo, exigido);
        if (valor.stripTrailingZeros().scale() > 2 || valor.compareTo(LIMITE_DINHEIRO) > 0) {
            throw invalido("Valor monetário inválido em " + campo + ".");
        }
        return valor.setScale(2, RoundingMode.UNNECESSARY);
    }

    private BigDecimal decimal(Element pai, String campo, boolean exigido) {
        String valor = exigido ? textoObrigatorio(pai, campo) : texto(pai, campo);
        if (valor == null) return BigDecimal.ZERO;
        if (!valor.matches("[0-9]{1,16}(\\.[0-9]{1,10})?")) throw invalido("Valor inválido em " + campo + ".");
        return new BigDecimal(valor);
    }

    private LocalDate data(String valor) {
        try {
            return valor.length() == 10 ? LocalDate.parse(valor) : OffsetDateTime.parse(valor).toLocalDate();
        } catch (DateTimeParseException erro) {
            throw invalido("A NF-e contém uma data inválida.");
        }
    }

    private Element obrigatorio(Element pai, String campo) {
        Element elemento = filho(pai, campo);
        if (elemento == null) throw invalido("Grupo obrigatório da NF-e ausente: " + campo + ".");
        return elemento;
    }

    private String textoObrigatorio(Element pai, String campo) {
        String valor = texto(pai, campo);
        if (valor == null) throw invalido("Campo obrigatório da NF-e ausente: " + campo + ".");
        return valor;
    }

    private String texto(Element pai, String campo) {
        Element elemento = filho(pai, campo);
        if (elemento == null) return null;
        String valor = elemento.getTextContent().trim();
        return valor.isEmpty() ? null : valor;
    }

    private Element filho(Element pai, String nome) {
        return filhos(pai, nome).stream().findFirst().orElse(null);
    }

    private List<Element> filhos(Element pai, String nome) {
        var filhos = new ArrayList<Element>();
        if (pai != null) {
            for (var no = pai.getFirstChild(); no != null; no = no.getNextSibling()) {
                if (no instanceof Element elemento && NS.equals(elemento.getNamespaceURI()) && nome.equals(elemento.getLocalName())) {
                    filhos.add(elemento);
                }
            }
        }
        return filhos;
    }

    private DefaultErrorException invalido(String mensagem) {
        return new DefaultErrorException(mensagem, HttpStatus.BAD_REQUEST);
    }
}
