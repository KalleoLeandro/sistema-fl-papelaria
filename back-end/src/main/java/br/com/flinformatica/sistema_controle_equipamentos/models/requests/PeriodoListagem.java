package br.com.flinformatica.sistema_controle_equipamentos.models.requests;

import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;

public record PeriodoListagem(LocalDate inicio, LocalDate fim) {
    public PeriodoListagem {
        if (inicio != null && fim != null && fim.isBefore(inicio)) {
            throw new DefaultErrorException("A data final deve ser igual ou posterior à data inicial.", HttpStatus.BAD_REQUEST);
        }
    }

    public static String filtro(PeriodoListagem periodo, String coluna, MapSqlParameterSource parametros) {
        if (periodo == null) return "";
        StringBuilder filtro = new StringBuilder();
        if (periodo.inicio() != null) {
            parametros.addValue("inicio", periodo.inicio());
            filtro.append(" AND ").append(coluna).append(" >= :inicio");
        }
        if (periodo.fim() != null) {
            parametros.addValue("fim", periodo.fim().atTime(23, 59, 59, 999_999_000));
            filtro.append(" AND ").append(coluna).append(" <= :fim");
        }
        return filtro.toString();
    }
}
