package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.mongo.ImagemDocumento;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;

class PortalImagemControllerTest {
 private final PortalChamadoService portal=mock(PortalChamadoService.class);
 private final ImagemService imagens=mock(ImagemService.class);
 private final PortalImagemController controller=new PortalImagemController(portal,imagens);
 @Test void gravaEvidenciaDiretamenteNaOsDaEmpresa(){
  when(portal.buscar(10)).thenReturn(Map.of("id_os",20));
  var arquivo=new MockMultipartFile("arquivo","foto.png","image/png",new byte[]{1});
  controller.enviar(10,arquivo);
  verify(imagens).salvar("AVULSO",20,"EVIDENCIA",false,arquivo);
 }
 @Test void naoEnviaNemListaImagensDeChamadoDeOutraEmpresa(){
  when(portal.buscar(10)).thenThrow(new DefaultErrorException("Chamado nao encontrado",HttpStatus.NOT_FOUND));
  assertThrows(DefaultErrorException.class,()->controller.listar(10));
  assertThrows(DefaultErrorException.class,()->controller.enviar(10,new MockMultipartFile("arquivo",new byte[]{1})));
  verifyNoInteractions(imagens);
 }
 @Test void naoExpoeConteudoDeOutraOsOuCategoria(){
  when(portal.buscar(10)).thenReturn(Map.of("id_os",20));
  when(imagens.buscarConteudo("foto")).thenReturn(ImagemDocumento.builder().entityType("AVULSO").entityId(21).categoria("EVIDENCIA").build());
  assertThrows(DefaultErrorException.class,()->controller.conteudo(10,"foto"));
  when(imagens.buscarConteudo("foto")).thenReturn(ImagemDocumento.builder().entityType("AVULSO").entityId(20).categoria("INTERNA").build());
  assertThrows(DefaultErrorException.class,()->controller.conteudo(10,"foto"));
 }
 @Test void rejeitaConteudoAtivoNoUploadDoCliente(){
  when(portal.buscar(10)).thenReturn(Map.of("id_os",20));
  assertThrows(DefaultErrorException.class,()->controller.enviar(10,new MockMultipartFile("arquivo","ativo.svg","image/svg+xml",new byte[]{1})));
  verifyNoInteractions(imagens);
 }
}
