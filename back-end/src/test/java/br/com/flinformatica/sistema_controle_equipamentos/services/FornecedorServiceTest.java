package br.com.flinformatica.sistema_controle_equipamentos.services;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
import br.com.flinformatica.sistema_controle_equipamentos.repositories.FornecedorRepository;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
class FornecedorServiceTest {
    private final FornecedorRepository repository = mock(FornecedorRepository.class);
    private final FornecedorService service = new FornecedorService(repository);
    private Fornecedor fornecedor() {
        var f = new Fornecedor(); f.setTipo_pessoa("j"); f.setDocumento("11.222.333/0001-81");
        f.setRazao_social("  Fornecedor teste  "); f.setNumero("100-A"); return f;
    }
    @Test void normalizaDocumentoSemPerderNumeroTextualDoEndereco() {
        var f = fornecedor(); when(repository.cadastrar(f)).thenReturn(7);
        assertEquals(7, service.cadastrar(f));
        assertEquals("11222333000181", f.getDocumento());
        assertEquals("Fornecedor teste", f.getRazao_social()); assertEquals("100-A", f.getNumero());
    }
    @Test void validaDocumentosNumericosEAlfanumericos() {
        assertTrue(FornecedorService.documentoValido("52998224725", "f"));
        assertTrue(FornecedorService.documentoValido("11222333000181", "j"));
        assertTrue(FornecedorService.documentoValido("12ABC34501DE35", "j"));
        assertFalse(FornecedorService.documentoValido("11222333000180", "j"));
        assertFalse(FornecedorService.documentoValido("00000000000000", "j"));
        assertFalse(FornecedorService.documentoValido("11222333000181", "f"));
    }
    @Test void bloqueiaDocumentoInvalidoAntesDeGravar() {
        var f = fornecedor(); f.setDocumento("123");
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(DefaultErrorException.class, () -> service.cadastrar(f)).getStatus());
        verifyNoInteractions(repository);
    }
    @Test void aceitaFornecedorSemDocumento() {
        for (String vazio : new String[] {null, "", "  ", "./-"}) {
            var f = fornecedor(); f.setDocumento(vazio);
            service.cadastrar(f);
            assertNull(f.getDocumento());
        }
    }
    @Test void informaConflitoPorDocumentoDuplicado() {
        var f = fornecedor(); when(repository.cadastrar(f)).thenThrow(new DuplicateKeyException("Duplicado"));
        assertEquals(HttpStatus.CONFLICT, assertThrows(DefaultErrorException.class, () -> service.cadastrar(f)).getStatus());
    }
    @Test void naoAtualizaFornecedorInexistente() {
        when(repository.buscarPorId(99)).thenThrow(new EmptyResultDataAccessException(1));
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(DefaultErrorException.class, () -> service.atualizar(99, fornecedor())).getStatus());
        verify(repository, never()).atualizar(any());
    }
    @Test void atualizacaoUsaIdDaRota() {
        var f = fornecedor(); f.setId(100);
        when(repository.buscarPorId(7)).thenReturn(new Fornecedor());
        service.atualizar(7, f);
        assertEquals(7, f.getId()); verify(repository).atualizar(f);
    }
    @Test void bloqueiaPaginacaoInvalida() {
        assertThrows(DefaultErrorException.class, () -> service.listar(0, 25, ""));
        assertThrows(DefaultErrorException.class, () -> service.listar(1, 101, ""));
        verifyNoInteractions(repository);
    }
}
