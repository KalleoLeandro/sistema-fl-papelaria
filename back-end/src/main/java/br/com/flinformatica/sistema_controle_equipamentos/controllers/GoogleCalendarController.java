package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarClient;
import br.com.flinformatica.sistema_controle_equipamentos.services.GoogleCalendarSync;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/agendamento/google")
@RequiredArgsConstructor
public class GoogleCalendarController {
    private static final String AUTORIZACAO = GoogleCalendarController.class.getName();

    private final SecureRandom random = new SecureRandom();
    private final GoogleCalendarClient google;
    private final GoogleCalendarSync sync;

    @GetMapping("/status")
    public Map<String, Object> status() {
        return sync.status();
    }

    @PostMapping("/autorizar")
    @PreAuthorize("hasAnyRole('ADMIN', 'DEV')")
    public ResponseEntity<Map<String, URI>> autorizar(HttpSession session) throws NoSuchAlgorithmException {
        if (!google.configured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Configure Google Calendar no servidor");
        }
        String state = UUID.randomUUID().toString();
        byte[] entropy = new byte[32];
        random.nextBytes(entropy);
        var encoder = Base64.getUrlEncoder().withoutPadding();
        String verifier = encoder.encodeToString(entropy);
        String challenge = encoder.encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        session.setAttribute(AUTORIZACAO, new Autorizacao(state, verifier, Instant.now().plusSeconds(600)));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("url", google.authorizationUrl(state, challenge)));
    }

    @GetMapping("/callback")
    public ResponseEntity<String> callback(@RequestParam(required = false) String state,
            @RequestParam(required = false) String code, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(AUTORIZACAO) instanceof Autorizacao autorizacao)
                || state == null || !Instant.now().isBefore(autorizacao.expira())
                || !MessageDigest.isEqual(state.getBytes(StandardCharsets.UTF_8),
                        autorizacao.state().getBytes(StandardCharsets.UTF_8))) {
            return resposta(HttpStatus.BAD_REQUEST, "Autorizacao expirada. Inicie a conexao novamente na agenda.");
        }
        session.removeAttribute(AUTORIZACAO);
        if (code == null || code.isBlank()) {
            return resposta(HttpStatus.BAD_REQUEST, "Autorizacao cancelada. Volte a agenda para tentar novamente.");
        }
        try {
            sync.conectar(code, autorizacao.verifier());
            return resposta(HttpStatus.OK, "Google Calendar conectado. Feche esta aba e volte a agenda.");
        } catch (RuntimeException e) {
            return resposta(HttpStatus.BAD_GATEWAY,
                    "Falha ao conectar. Confira a configuracao e a permissao de escrita da conta na agenda.");
        }
    }

    private ResponseEntity<String> resposta(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore())
                .header("Referrer-Policy", "no-referrer")
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8)).body(mensagem);
    }

    private record Autorizacao(String state, String verifier, Instant expira) {}
}
