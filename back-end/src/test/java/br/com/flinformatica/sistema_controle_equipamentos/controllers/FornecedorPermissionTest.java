package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import br.com.flinformatica.sistema_controle_equipamentos.services.FornecedorService;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
@SpringJUnitConfig(FornecedorPermissionTest.Config.class)
class FornecedorPermissionTest {
    @Configuration @EnableMethodSecurity
    static class Config {
        @Bean FornecedorService service() { return mock(FornecedorService.class); }
        @Bean FornecedorController controller(FornecedorService service) { return new FornecedorController(service); }
    }
    @Autowired FornecedorController controller;
    @Test @WithMockUser(roles="USER")
    void usuarioComumPodeCadastrar() {
        assertEquals(201, controller.cadastrar(new Fornecedor()).getStatusCode().value());
    }
    @Test @WithMockUser(roles="USER")
    void usuarioComumNaoRecebePermissaoDeEditar() {
        assertThrows(AccessDeniedException.class, () -> controller.atualizar(1, new Fornecedor()));
    }
    @Test @WithMockUser(roles="ADMIN")
    void administradorContinuaPodendoEditar() {
        assertEquals(204, controller.atualizar(1, new Fornecedor()).getStatusCode().value());
    }
}
