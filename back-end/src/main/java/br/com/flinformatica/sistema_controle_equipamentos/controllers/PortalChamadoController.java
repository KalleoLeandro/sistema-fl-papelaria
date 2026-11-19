package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import br.com.flinformatica.sistema_controle_equipamentos.services.PortalChamadoService;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.AbrirChamadoRequest;
@RestController @RequestMapping("/portal") @lombok.RequiredArgsConstructor @PreAuthorize("hasRole('CLIENTE')")
public class PortalChamadoController {
 private final PortalChamadoService service;
 private final br.com.flinformatica.sistema_controle_equipamentos.services.FluxoComercialService comercial;

 @PutMapping("/chamados/{id}/orcamento/{orcamentoId}/decisao")
 public Map<String,Object> decidir(@PathVariable int id, @PathVariable int orcamentoId,
     @Valid @RequestBody DecisaoOrcamento decisao) {
  var chamado = service.buscar(id);
  if (!(chamado.get("orcamento") instanceof Map<?,?> orcamento)
      || !Integer.valueOf(orcamentoId).equals(orcamento.get("id"))) {
   throw new br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException(
       "Orcamento do chamado nao encontrado.", org.springframework.http.HttpStatus.NOT_FOUND);
  }
  if (decisao.aprovado()) {
   comercial.aprovarOrcamentoOs(orcamentoId);
  } else {
   var rejeicao = new br.com.flinformatica.sistema_controle_equipamentos.models.requests.RejeitarOrcamentoRequest();
   rejeicao.setId_orcamento(orcamentoId);
   rejeicao.setMotivo("Reprovado pelo cliente no portal.");
   comercial.rejeitarOrcamento(rejeicao);
  }
  return service.buscar(id);
 }

 public record DecisaoOrcamento(@jakarta.validation.constraints.NotNull Boolean aprovado) {}
 @GetMapping("/contexto") public Map<String,Object> contexto(){return service.contexto();}
 @GetMapping("/chamados") public Map<String,Object> listar(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="25") int limit){return service.listar(page,limit);}
 @GetMapping("/chamados/{id}") public Map<String,Object> buscar(@PathVariable int id){return service.buscar(id);}
 @PostMapping("/chamados") public ResponseEntity<Map<String,Object>> abrir(@Valid @RequestBody AbrirChamadoRequest r){return ResponseEntity.status(201).body(service.abrir(r));}
}
