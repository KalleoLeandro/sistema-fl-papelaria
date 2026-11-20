package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import br.com.flinformatica.sistema_controle_equipamentos.services.CompraService;
@SpringJUnitConfig(CompraPermissionTest.Config.class)
class CompraPermissionTest {
 @Configuration @EnableMethodSecurity static class Config {@Bean CompraService service(){return mock(CompraService.class);}@Bean CompraController controller(CompraService service){return new CompraController(service);}}
 @Autowired CompraController controller;
 @Test @WithMockUser(roles="USER") void usuarioComumNaoAlteraCompras(){assertThrows(AccessDeniedException.class,()->controller.listar(1,25,"", null, null));assertThrows(AccessDeniedException.class,()->controller.cancelar(1,new CompraController.Cancelamento("Teste")));}
 @Test @WithMockUser(roles="COMERCIAL") void comercialPodeConsultarEComprar(){assertDoesNotThrow(()->controller.listar(1,25,"", null, null));assertEquals(201,controller.registrar(new br.com.flinformatica.sistema_controle_equipamentos.models.requests.CompraRequest()).getStatusCode().value());}
 @Test @WithMockUser(roles="ADMIN") void administradorPodeConsultar(){assertDoesNotThrow(()->controller.listar(1,25,"", null, null));}
}
