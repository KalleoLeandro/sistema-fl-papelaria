package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.ClienteResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.ClienteService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

	private final ClienteService clienteService;

	@GetMapping("/buscar-por-documento")
	public ResponseEntity<ClienteResponse> buscarPorDocumento(@RequestParam String documento,
			@RequestParam(required = false) String tipoPessoa) {
		ClienteResponse cliente = clienteService.buscarPorDocumento(documento, tipoPessoa);
		if (cliente == null) {
			return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
		}
		return ResponseEntity.status(HttpStatus.OK).body(cliente);
	}

	@GetMapping("/buscar")
	public ResponseEntity<List<ClienteResponse>> buscarPorNomeOuDocumento(@RequestParam String termo,
			@RequestParam(required = false) String tipoPessoa) {
		List<ClienteResponse> clientes = clienteService.buscarPorNomeOuDocumento(termo, tipoPessoa);
		return ResponseEntity.status(HttpStatus.OK).body(clientes == null ? List.of() : clientes);
	}

	@GetMapping("/{id}")
	public ResponseEntity<ClienteResponse> buscarPorId(@PathVariable int id) {
		ClienteResponse cliente = clienteService.buscarPorId(id);
		return cliente == null
				? ResponseEntity.status(HttpStatus.NOT_FOUND).build()
				: ResponseEntity.ok(cliente);
	}

	@PostMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	public ResponseEntity<Void> cadastrar(@RequestBody ClienteResponse cliente) {
		clienteService.cadastrar(cliente);
		return ResponseEntity.status(HttpStatus.CREATED).build();
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL')")
	public ResponseEntity<Void> atualizar(@PathVariable int id, @RequestBody ClienteResponse cliente) {
		cliente.setId(id);
		clienteService.atualizar(cliente);
		return ResponseEntity.noContent().build();
	}
}
