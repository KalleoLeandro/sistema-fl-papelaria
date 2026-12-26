package br.com.flinformatica.sistema_controle_equipamentos.services;
import java.util.Map;
import java.util.Locale;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FornecedorRepository;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
@Service
@RequiredArgsConstructor
public class FornecedorService {
    private final FornecedorRepository repository;
    @Transactional(readOnly = true)
    public Map<String, Object> listar(int page, int limit, String pesquisa) {
        if (page < 1 || limit < 1 || limit > 100) erro("Paginacao invalida.");
        return repository.listar(page, limit, pesquisa == null ? "" : pesquisa.trim());
    }
    @Transactional(readOnly = true)
    public Fornecedor buscarPorId(int id) { return encontrado(() -> repository.buscarPorId(id)); }
    @Transactional(readOnly = true)
    public Fornecedor buscarPorDocumento(String documento) { return encontrado(() -> repository.buscarPorDocumento(normalizarDocumento(documento))); }
    @Transactional(readOnly = true)
    public Fornecedor localizarPorDocumento(String documento) {
        try {
            return repository.buscarPorDocumento(normalizarDocumento(documento));
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }
    private Fornecedor encontrado(Supplier<Fornecedor> consulta) {
        try { return consulta.get(); }
        catch (EmptyResultDataAccessException e) { throw new DefaultErrorException("Fornecedor nao encontrado.", HttpStatus.NOT_FOUND); }
    }
    @Transactional
    public int cadastrar(Fornecedor fornecedor) {
        normalizarValidar(fornecedor);
        try { return repository.cadastrar(fornecedor); }
        catch (DuplicateKeyException e) { throw duplicado(); }
    }
    @Transactional
    public void atualizar(int id, Fornecedor fornecedor) {
        buscarPorId(id);
        fornecedor.setId(id);
        normalizarValidar(fornecedor);
        try { repository.atualizar(fornecedor); }
        catch (DuplicateKeyException e) { throw duplicado(); }
    }
    private DefaultErrorException duplicado() { return new DefaultErrorException("CPF/CNPJ ja cadastrado para outro fornecedor.", HttpStatus.CONFLICT); }
    private void normalizarValidar(Fornecedor f) {
        String documento = normalizarDocumento(f.getDocumento());
        // Nulo, e não vazio, para que a restrição de unicidade aceite vários sem documento.
        f.setDocumento(documento.isEmpty() ? null : documento);
        if (f.getDocumento() != null && !documentoValido(f.getDocumento(), f.getTipo_pessoa())) erro("CPF/CNPJ invalido para o tipo de pessoa.");
        f.setRazao_social(f.getRazao_social() == null ? "" : f.getRazao_social().trim());
        if (f.getRazao_social().isBlank()) erro("Informe o nome ou razao social.");
        f.setUf(f.getUf() == null ? null : f.getUf().trim().toUpperCase(Locale.ROOT));
        f.setCep(f.getCep() == null ? null : f.getCep().replaceAll("[. -]", ""));
        if (f.getCep() != null && !f.getCep().isBlank() && !f.getCep().matches("[0-9]{8}")) erro("CEP invalido.");
        if (f.getUf() != null && !f.getUf().isBlank() && !java.util.Set.of("AC","AL","AP","AM","BA","CE","DF","ES","GO","MA","MT","MS","MG","PA","PB","PR","PE","PI","RJ","RN","RS","RO","RR","SC","SP","SE","TO","EX").contains(f.getUf())) erro("UF invalida.");
    }
    public static String normalizarDocumento(String valor) { return valor == null ? "" : valor.toUpperCase(Locale.ROOT).replaceAll("[. /-]", ""); }
    public static boolean documentoValido(String doc, String tipo) {
        if (doc == null || doc.chars().distinct().count() == 1) return false;
        if ("f".equals(tipo)) {
            if (!doc.matches("[0-9]{11}")) return false;
            for (int tamanho = 9; tamanho <= 10; tamanho++) {
                int soma = 0;
                for (int i = 0; i < tamanho; i++) soma += (doc.charAt(i) - '0') * (tamanho + 1 - i);
                int dv = (soma * 10) % 11;
                if ((dv == 10 ? 0 : dv) != doc.charAt(tamanho) - '0') return false;
            }
            return true;
        }
        if (!"j".equals(tipo) || !doc.matches("[A-Z0-9]{12}[0-9]{2}")) return false;
        for (int tamanho = 12; tamanho <= 13; tamanho++) {
            int soma = 0, peso = tamanho - 7;
            for (int i = 0; i < tamanho; i++) { soma += (doc.charAt(i) - 48) * peso--; if (peso < 2) peso = 9; }
            int resto = soma % 11;
            if ((resto < 2 ? 0 : 11 - resto) != doc.charAt(tamanho) - '0') return false;
        }
        return true;
    }
    private void erro(String mensagem) { throw new DefaultErrorException(mensagem, HttpStatus.BAD_REQUEST); }
}
