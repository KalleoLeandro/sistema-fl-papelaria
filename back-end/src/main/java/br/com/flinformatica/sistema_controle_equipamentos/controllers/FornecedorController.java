package br.com.flinformatica.sistema_controle_equipamentos.controllers;
import java.util.Map;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import br.com.flinformatica.sistema_controle_equipamentos.models.dto.Fornecedor;
import br.com.flinformatica.sistema_controle_equipamentos.services.FornecedorService;
@RestController
@RequestMapping("/fornecedores")
@RequiredArgsConstructor
@Tag(name = "Fornecedores")
public class FornecedorController {
    private final FornecedorService service;
    @GetMapping
    public Map<String, Object> listar(@RequestParam(defaultValue="1") int page, @RequestParam(defaultValue="25") int limit,
            @RequestParam(defaultValue="") String pesquisa) {
        return service.listar(page, limit, pesquisa);
    }
    @GetMapping("/documento/{documento}")
    public Fornecedor porDocumento(@PathVariable String documento) { return service.buscarPorDocumento(documento); }
    @GetMapping("/{id}")
    public Fornecedor buscar(@PathVariable int id) { return service.buscarPorId(id); }
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL','USER')")
    public ResponseEntity<Integer> cadastrar(@Valid @RequestBody Fornecedor fornecedor) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.cadastrar(fornecedor));
    }
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DEV','COMERCIAL')")
    public ResponseEntity<Void> atualizar(@PathVariable int id, @Valid @RequestBody Fornecedor fornecedor) {
        service.atualizar(id, fornecedor); return ResponseEntity.noContent().build();
    }
}
