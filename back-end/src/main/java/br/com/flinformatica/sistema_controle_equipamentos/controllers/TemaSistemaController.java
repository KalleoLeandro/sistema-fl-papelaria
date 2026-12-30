package br.com.flinformatica.sistema_controle_equipamentos.controllers;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/config/temas")
@RequiredArgsConstructor
public class TemaSistemaController {
    private final JdbcTemplate jdbc;
    private final ObjectMapper json;
    private static final Set<String> CORES = Set.of(
        "fundo", "painel", "suave", "texto", "muted", "borda", "destaque", "link",
        "menu", "menuFim", "menuTexto", "menuDestaque", "cabecalho", "cabecalhoFim",
        "botao", "botaoFim", "botaoTexto", "secundario", "secundarioTexto", "perigo", "perigoTexto");

    public record Tema(String titulo, String tituloPdf, String logo, String logoLogin, String logoPdf,
                       Map<String, String> claro, Map<String, String> escuro) {}

    // Apenas a identidade visual é pública, para ser usada antes da autenticação.
    @GetMapping
    public Tema consultar() throws JsonProcessingException {
        var linhas = jdbc.queryForList("SELECT configuracao FROM tema_sistema WHERE id = 1", String.class);
        return linhas.isEmpty() ? new Tema("Sistema FL Papelaria", "FL Papelaria", "", "", "", Map.of(), Map.of())
                : json.readValue(linhas.getFirst(), Tema.class);
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEV')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salvar(@RequestBody Tema tema) throws JsonProcessingException {
        validarTitulo(tema.titulo());
        validarTitulo(tema.tituloPdf());
        validarCores(tema.claro());
        validarCores(tema.escuro());
        validarLogo(tema.logo());
        validarLogo(tema.logoLogin());
        validarLogo(tema.logoPdf());
        String dados = json.writeValueAsString(tema);
        jdbc.update("INSERT INTO tema_sistema (id, configuracao) VALUES (1, ?) ON DUPLICATE KEY UPDATE configuracao = ?", dados, dados);
    }

    private void validarTitulo(String titulo) {
        if (titulo == null || titulo.isBlank() || titulo.length() > 80 || titulo.chars().anyMatch(Character::isISOControl))
            throw new DefaultErrorException("Informe um título com até 80 caracteres.", HttpStatus.BAD_REQUEST);
    }

    private void validarCores(Map<String, String> cores) {
        if (cores == null || !CORES.containsAll(cores.keySet()) ||
                cores.values().stream().anyMatch(c -> c == null || !c.matches("#[0-9a-fA-F]{6}")))
            throw new DefaultErrorException("Paleta inválida.", HttpStatus.BAD_REQUEST);
    }

    private void validarLogo(String valor) {
        if ("".equals(valor)) return;
        String prefixo = "data:image/png;base64,";
        if (valor != null && valor.startsWith(prefixo) && valor.length() <= 300000) {
            try {
                byte[] bytes = Base64.getDecoder().decode(valor.substring(prefixo.length()));
                ByteBuffer png = ByteBuffer.wrap(bytes);
                if (bytes.length >= 45 && png.getLong(0) == 0x89504E470D0A1A0AL &&
                        png.getInt(12) == 0x49484452 && png.getInt(16) > 0 && png.getInt(16) <= 512 &&
                        png.getInt(20) > 0 && png.getInt(20) <= 512) return;
            } catch (IllegalArgumentException ignored) {
                // Base64 inválido.
            }
        }
        throw new DefaultErrorException("Logo inválida ou acima do limite.", HttpStatus.BAD_REQUEST);
    }
}
