package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.flinformatica.sistema_controle_equipamentos.models.response.NotificacaoResponse;
import br.com.flinformatica.sistema_controle_equipamentos.services.NotificacaoService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

	private final NotificacaoService notificacaoService;

	@GetMapping
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL', 'USER')")
	public ResponseEntity<List<NotificacaoResponse>> listar(@RequestParam(defaultValue = "20") int limit) {
		return ResponseEntity.ok(notificacaoService.listarMinhas(limit));
	}

	@GetMapping("/nao-lidas/quantidade")
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL', 'USER')")
	public ResponseEntity<Map<String, Long>> contarNaoLidas() {
		return ResponseEntity.ok(Map.of("quantidade", notificacaoService.contarNaoLidas()));
	}

	@PutMapping("/{id}/ler")
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL', 'USER')")
	public ResponseEntity<Void> marcarComoLida(@PathVariable String id) {
		notificacaoService.marcarComoLida(id);
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}

	@PutMapping("/ler-todas")
	@PreAuthorize("hasAnyRole('ADMIN', 'DEV', 'COMERCIAL', 'USER')")
	public ResponseEntity<Void> marcarTodasComoLidas() {
		notificacaoService.marcarTodasComoLidas();
		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
	}
}
