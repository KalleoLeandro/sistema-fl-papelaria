package br.com.flinformatica.sistema_controle_equipamentos.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.http.HttpStatus;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import java.util.HashSet;

/** Mantem o formato historico [{id,nome}], acrescentando o papel de cada executor. */
public final class ExecutoresUtils {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private ExecutoresUtils() {}

    public static ArrayNode ler(String json) {
        try {
            var node = MAPPER.readTree(json == null || json.isBlank() ? "[]" : json);
            if (!(node instanceof ArrayNode lista) || lista.size() > 100) throw new IllegalArgumentException();
            boolean temPapel = false;
            for (var item : lista) if (item.has("principal")) temPapel = true;
            var ids = new HashSet<Integer>();
            int principais = 0;
            for (int i = 0; i < lista.size(); i++) {
                var item = lista.get(i);
                if (!(item instanceof ObjectNode executor) || !item.path("id").canConvertToInt()
                        || item.path("id").asInt() < 0 || !ids.add(item.path("id").asInt())
                        || !item.path("nome").isTextual() || item.path("nome").asText().isBlank()) throw new IllegalArgumentException();
                if (item.has("principal") && !item.get("principal").isBoolean()) throw new IllegalArgumentException();
                boolean principal = temPapel ? item.path("principal").asBoolean(false) : i == 0;
                executor.put("principal", principal);
                if (principal) principais++;
            }
            if (principais > 1) throw new IllegalArgumentException();
            return lista;
        } catch (Exception e) {
            throw new DefaultErrorException("Informe executores validos e somente um principal.", HttpStatus.BAD_REQUEST);
        }
    }

    private static ObjectNode principal(ArrayNode lista) {
        for (var item : lista) if (item.path("principal").asBoolean()) return (ObjectNode)item;
        return null;
    }

    public static String cadastrar(String json) { return ler(json).toString(); }

    public static String atualizar(String anterior, String novo) {
        var antigos = ler(anterior);
        var novos = ler(novo);
        var principal = principal(antigos);
        var solicitado = principal(novos);
        if (principal == null ? solicitado != null : solicitado == null
                || principal.path("id").asInt() != solicitado.path("id").asInt()
                || principal.path("id").asInt() == 0 && !principal.path("nome").asText().equals(solicitado.path("nome").asText())) {
            throw new DefaultErrorException("O executor principal e definido na criacao ou ao iniciar o atendimento e nao pode ser alterado.", HttpStatus.CONFLICT);
        }
        if (principal != null) for (int i = 0; i < novos.size(); i++) if (novos.get(i) == solicitado) novos.set(i, principal.deepCopy());
        return novos.toString();
    }

    public static String atribuirPrincipal(String json, int id, String nome) {
        var lista = ler(json);
        if (principal(lista) != null) return lista.toString();
        for (var item : lista) if (item.path("id").asInt() == id) {
            ((ObjectNode)item).put("principal", true);
            return lista.toString();
        }
        var executor = MAPPER.createObjectNode().put("id", id).put("nome", nome).put("principal", true);
        lista.insert(0, executor);
        return lista.toString();
    }
}
