package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.PeriodoListagem;
import java.util.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import br.com.flinformatica.sistema_controle_equipamentos.services.CompraService;
import br.com.flinformatica.sistema_controle_equipamentos.models.requests.CompraRequest;
@RestController @RequestMapping("/compras") @lombok.RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL')")
@io.swagger.v3.oas.annotations.tags.Tag(name="Compras")
public class CompraController {
 private final CompraService service;
 @GetMapping public Map<String,Object> listar(@RequestParam(defaultValue="1") int page,@RequestParam(defaultValue="25") int limit,@RequestParam(defaultValue="") String pesquisa,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate inicio,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fim) {return service.listar(page,limit,pesquisa,new PeriodoListagem(inicio,fim));}
 @GetMapping("/produtos") public List<Map<String,Object>> produtos(@RequestParam String campo,@RequestParam(defaultValue="") String pesquisa){return service.produtos(campo,pesquisa);}
 @GetMapping("/{id}") public Map<String,Object> detalhe(@PathVariable int id){return service.detalhe(id);}
 @PostMapping public ResponseEntity<Integer> registrar(@Valid @RequestBody CompraRequest r){return ResponseEntity.status(201).body(service.registrar(r));}
 public record Cancelamento(@NotBlank @Size(max=500) String motivo){}
 @PostMapping("/{id}/cancelar") public ResponseEntity<Void> cancelar(@PathVariable int id,@Valid @RequestBody Cancelamento r){service.cancelar(id,r.motivo());return ResponseEntity.noContent().build();}
}
