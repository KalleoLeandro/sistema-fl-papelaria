package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import br.com.flinformatica.sistema_controle_equipamentos.config.*;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.*;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.utils.JwtUtils;
@WebMvcTest(controllers={PortalChamadoController.class,AntendimentoController.class,OrdemServicoTmaController.class})
@Import({CorsConfig.class,JwtAuthenticationFilter.class,CustomAccessDeniedHandler.class,CustomAuthenticationEntryPoint.class})
class PortalAcessoTest {
 @Autowired MockMvc mvc;
 @MockitoBean PortalChamadoService portal;
 @MockitoBean FluxoComercialService comercial;
 @MockitoBean AtendimentoService atendimento;
 @MockitoBean JwtUtils jwt;
 @MockitoBean OrdemServicoTmaService tma;
 @ParameterizedTest
 @ValueSource(strings={"ADMIN", "DEV", "COMERCIAL", "USER", "CLIENTE"})
 void todosOsPerfisAutenticadosPodemConsultarTma(String perfil) throws Exception {
  mvc.perform(get("/dashboard/tma-os").with(user("teste").roles(perfil))).andExpect(status().isOk());
 }
 @Test void tmaExigeAutenticacao() throws Exception {
  mvc.perform(get("/dashboard/tma-os")).andExpect(status().isUnauthorized());
 }
 @Test @WithMockUser(roles="CLIENTE") void clientePodeConsultarPortalMasNaoBackoffice() throws Exception {mvc.perform(get("/portal/contexto")).andExpect(status().isOk());for(String rota:new String[]{"/ordens-servico/quadro","/financeiro/contas","/login/listar-todos","/empresas/listar","/compras"})mvc.perform(get(rota)).andExpect(status().isForbidden());}
 @Test @WithMockUser(roles="ADMIN") void equipeNaoAbreAtendimentoAntigoNemPortalCliente() throws Exception {mvc.perform(post("/chamados/cadastrar").contentType("application/json").content("{}")).andExpect(status().isForbidden());mvc.perform(get("/portal/contexto")).andExpect(status().isForbidden());}
 @Test @WithMockUser(roles="CLIENTE") void clienteSoDecideOrcamentoDoChamadoConsultado() throws Exception {
  when(portal.buscar(10)).thenReturn(Map.of("orcamento", Map.of("id", 30)));
  mvc.perform(put("/portal/chamados/10/orcamento/31/decisao")
    .contentType("application/json").content("{\"aprovado\":true}"))
    .andExpect(status().isNotFound());
  verifyNoInteractions(comercial);

  mvc.perform(put("/portal/chamados/10/orcamento/30/decisao")
    .contentType("application/json").content("{\"aprovado\":true}"))
    .andExpect(status().isOk());
  verify(comercial).aprovarOrcamentoOs(30);
 }
 @Test @WithMockUser(roles="USER") void usuarioInternoNaoAbreChamadoPeloPortal() throws Exception {mvc.perform(post("/portal/chamados").contentType("application/json").content("{}")).andExpect(status().isForbidden());}
}
