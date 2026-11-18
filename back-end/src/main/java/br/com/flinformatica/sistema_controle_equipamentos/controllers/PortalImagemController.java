package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;
import java.util.Objects;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import br.com.flinformatica.sistema_controle_equipamentos.services.*;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.ImagemResponse;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;

@RestController
@RequestMapping("/portal/chamados/{chamado}/imagens")
@PreAuthorize("hasRole('CLIENTE')")
@lombok.RequiredArgsConstructor
public class PortalImagemController {
 private final PortalChamadoService portal;
 private final ImagemService imagens;

 private int ordem(int chamado) { return ((Number)portal.buscar(chamado).get("id_os")).intValue(); }

 @GetMapping
 public List<ImagemResponse> listar(@PathVariable int chamado) {
  return imagens.listar("AVULSO",ordem(chamado),"EVIDENCIA");
 }

 @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 @ResponseStatus(HttpStatus.CREATED)
 public ImagemResponse enviar(@PathVariable int chamado,@RequestParam("arquivo") MultipartFile arquivo) {
  int os=ordem(chamado);
  if(arquivo==null||arquivo.getContentType()==null||!java.util.Set.of("image/jpeg","image/png","image/webp","image/gif").contains(arquivo.getContentType()))
   throw new DefaultErrorException("Envie uma imagem JPG, PNG, WEBP ou GIF.",HttpStatus.BAD_REQUEST);
  return imagens.salvar("AVULSO",os,"EVIDENCIA",false,arquivo);
 }

 @GetMapping("/{id}/conteudo")
 public ResponseEntity<byte[]> conteudo(@PathVariable int chamado,@PathVariable String id) {
  int os=ordem(chamado);
  var imagem=imagens.buscarConteudo(id);
  if(!"AVULSO".equals(imagem.getEntityType())||!Objects.equals(os,imagem.getEntityId())||!"EVIDENCIA".equals(imagem.getCategoria()))
   throw new DefaultErrorException("Imagem nao encontrada.",HttpStatus.NOT_FOUND);
  return ResponseEntity.ok().contentType(MediaType.parseMediaType(imagem.getContentType()))
   .cacheControl(CacheControl.noCache()).body(imagem.getConteudo().getData());
 }
}
