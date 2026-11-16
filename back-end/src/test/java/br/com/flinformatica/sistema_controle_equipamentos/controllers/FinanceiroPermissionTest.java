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
import br.com.flinformatica.sistema_controle_equipamentos.services.FinanceiroService;
@SpringJUnitConfig(FinanceiroPermissionTest.Config.class)
class FinanceiroPermissionTest {
 @Configuration @EnableMethodSecurity static class Config {
  @Bean FinanceiroService service(){return mock(FinanceiroService.class);}
  @Bean FinanceiroController controller(FinanceiroService service){return new FinanceiroController(service);}
 }
 @Autowired FinanceiroController controller;
 @Test @WithMockUser(roles="USER") void usuarioComumNaoConsultaNemAlteraFinanceiro(){assertThrows(AccessDeniedException.class,()->controller.categorias());assertThrows(AccessDeniedException.class,()->controller.cancelar(1));}
 @Test @WithMockUser(roles="ADMIN") void administradorAcessa(){assertDoesNotThrow(()->controller.categorias());assertEquals(204,controller.cancelar(1).getStatusCode().value());}
 @Test @WithMockUser(roles="DEV") void desenvolvedorAcessa(){assertDoesNotThrow(()->controller.categorias());}
 @Test @WithMockUser(roles="COMERCIAL") void comercialAcessaFinanceiro(){assertDoesNotThrow(()->controller.categorias());assertDoesNotThrow(()->controller.dre(java.time.LocalDate.of(2026,11,1),java.time.LocalDate.of(2026,11,30)));assertEquals(204,controller.cancelar(1).getStatusCode().value());}
}
