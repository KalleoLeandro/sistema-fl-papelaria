package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import java.time.LocalDate;
import java.util.Map;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import br.com.flinformatica.sistema_controle_equipamentos.services.FinanceiroService;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.*;
@RestController @RequestMapping("/financeiro") @lombok.RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL')")
@io.swagger.v3.oas.annotations.tags.Tag(name="Financeiro")
public class FinanceiroController {
 private final FinanceiroService service;
 public record Vencimento(@NotNull LocalDate vencimento){}
 public record Estorno(@NotBlank @Size(max=500) String motivo){}
 public record NovaCategoria(@NotBlank @Pattern(regexp="PAGAR|RECEBER") String tipo,
   @NotBlank @Size(max=100) String nome,@NotBlank @Size(max=40) String grupo){}
 @PostMapping("/categorias")
 public br.com.flinformatica.sistema_controle_equipamentos.repositories.FinanceiroRepository.Categoria criarCategoria(@Valid @RequestBody NovaCategoria categoria){
  return service.criarCategoria(categoria.tipo(),categoria.nome(),categoria.grupo());
 }
 @GetMapping("/categorias") public Map<String,Object> categorias(){return service.categorias();}
 @GetMapping("/contas") public Map<String,Object> contas(@RequestParam String tipo,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate inicio,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate fim,@RequestParam(defaultValue="") String pesquisa,@RequestParam(defaultValue="") String situacao,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="25") int limit){return service.contas(tipo,inicio,fim,pesquisa,situacao,page,limit);}
 @GetMapping("/contas/{origem}/{id}") public Map<String,Object> detalhe(@PathVariable String origem,@PathVariable int id){return service.detalhe(origem,id);}
 @PostMapping("/contas") public ResponseEntity<Integer> criar(@Valid @RequestBody FinanceiroTituloRequest request){return ResponseEntity.status(201).body(service.salvar(null,request));}
 @PutMapping("/contas/{id}") public ResponseEntity<Void> editar(@PathVariable int id,@Valid @RequestBody FinanceiroTituloRequest request){service.salvar(id,request);return ResponseEntity.noContent().build();}
 @PutMapping("/contas/{origem}/{id}/vencimento") public ResponseEntity<Void> vencimento(@PathVariable String origem,@PathVariable int id,@Valid @RequestBody Vencimento request){service.vencimento(origem,id,request.vencimento());return ResponseEntity.noContent().build();}
 @PostMapping("/contas/{id}/cancelar") public ResponseEntity<Void> cancelar(@PathVariable int id){service.cancelar(id);return ResponseEntity.noContent().build();}
 @PostMapping("/contas/{origem}/{id}/baixar") public ResponseEntity<Void> baixar(@PathVariable String origem,@PathVariable int id,@Valid @RequestBody FinanceiroBaixaRequest request){service.baixar(origem,id,request);return ResponseEntity.noContent().build();}
 @PostMapping("/baixas/{id}/estornar") public ResponseEntity<Void> estornar(@PathVariable int id,@Valid @RequestBody Estorno request){service.estornar(id,request.motivo());return ResponseEntity.noContent().build();}
 @GetMapping("/fluxo-caixa") public Map<String,Object> fluxo(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate inicio,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate fim,@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="25") int limit){return service.fluxo(inicio,fim,page,limit);}
 @GetMapping("/dre") public Map<String,Object> dre(@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate inicio,@RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) LocalDate fim){return service.dre(inicio,fim);}
}
