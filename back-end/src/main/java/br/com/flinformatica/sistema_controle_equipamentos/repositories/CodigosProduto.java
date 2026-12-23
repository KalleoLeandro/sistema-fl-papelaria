package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;

/** As escritas são serializadas pelo mesmo bloqueio das entradas de estoque. */
record CodigosProduto(NamedParameterJdbcTemplate jdbc) {
    void bloquear() {
        jdbc.queryForObject("SELECT id FROM compras_catalogo_lock WHERE id=1 FOR UPDATE", Map.of(), Integer.class);
    }

    List<Integer> buscar(String codigo) {
        boolean gtin = codigo.matches("[0-9]{8}|[0-9]{12,14}");
        String condicao = gtin
            ? "TRIM(codigo) REGEXP '^([0-9]{8}|[0-9]{12,14})$' AND LPAD(TRIM(codigo),14,'0')=LPAD(:codigo,14,'0')"
            : "TRIM(codigo)=:codigo";
        return jdbc.queryForList("SELECT codigo FROM produtos WHERE :codigo REGEXP '^[0-9]{1,10}$' "
            + "AND codigo=CAST(:codigo AS UNSIGNED) "
            + "UNION SELECT id_produto FROM produto_codigos WHERE " + condicao + " ORDER BY 1",
            Map.of("codigo", codigo), Integer.class);
    }

    void verificarPrincipal(String codigo, Integer id) {
        if (codigo != null && !codigo.isBlank() && buscar(codigo.trim()).stream().anyMatch(outro -> !outro.equals(id))) {
            throw new DefaultErrorException("Código já vinculado a outro produto.", HttpStatus.CONFLICT);
        }
    }

    void vincular(int id, List<String> codigos, boolean substituir) {
        if (codigos == null || codigos.size() > 200) {
            throw new DefaultErrorException("Lista de códigos inválida.", HttpStatus.BAD_REQUEST);
        }
        if (substituir) {
            jdbc.update("DELETE FROM produto_codigos WHERE id_produto=:id", Map.of("id", id));
        }
        for (String valor : codigos) {
            if (valor == null || valor.isBlank() || valor.trim().length() > 40) {
                throw new DefaultErrorException("Informe de 1 a 40 caracteres por código.", HttpStatus.BAD_REQUEST);
            }
            String codigo = valor.trim();
            var ids = buscar(codigo);
            if (ids.contains(id)) {
                if (!substituir) continue;
                throw new DefaultErrorException("Código repetido neste produto: " + codigo, HttpStatus.CONFLICT);
            }
            jdbc.update("INSERT INTO produto_codigos(id_produto,codigo) VALUES(:id,:codigo)",
                Map.of("id", id, "codigo", codigo));
        }
    }
}
