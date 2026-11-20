package br.com.flinformatica.sistema_controle_equipamentos.services;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import br.com.flinformatica.sistema_controle_equipamentos.exceptions.DefaultErrorException;
import br.com.flinformatica.sistema_controle_equipamentos.models.response.VendaResponse;

@Service
public class VendaOperacaoService {
    public static final String CABECALHO = "Idempotency-Key";

    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final CurrentUserService usuario;
    private final FluxoComercialService comercial;

    public VendaOperacaoService(JdbcTemplate jdbc, ObjectMapper mapper, CurrentUserService usuario,
                               FluxoComercialService comercial) {
        this.jdbc = jdbc;
        this.mapper = mapper.copy()
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true);
        this.usuario = usuario;
        this.comercial = comercial;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VendaResponse executar(String chaveRecebida, String acao, Object dados, Supplier<VendaResponse> gravar) {
        String chave = normalizarChave(chaveRecebida);
        String resumo = resumo(dados);
        int autor = usuario.buscarIdUsuarioAtual();

        // A restrição única serializa chamadas com o mesmo UUID, inclusive entre instâncias da API.
        jdbc.update("""
                INSERT INTO venda_operacoes(chave_operacao, id_usuario, acao, resumo_requisicao)
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE chave_operacao=chave_operacao
                """, chave, autor, acao, resumo);
        var operacao = jdbc.queryForObject("""
                SELECT id_usuario, acao, resumo_requisicao, id_venda, resposta_os
                FROM venda_operacoes WHERE chave_operacao=? FOR UPDATE
                """, (rs, linha) -> new Operacao(rs.getInt("id_usuario"), rs.getString("acao"),
                rs.getString("resumo_requisicao"), rs.getObject("id_venda", Integer.class), rs.getString("resposta_os")), chave);

        if (operacao.autor() != autor || !operacao.acao().equals(acao) || !operacao.resumo().equals(resumo)) {
            throw new DefaultErrorException("Esta chave de venda ja foi usada em outra operacao ou com outros dados.",
                    HttpStatus.CONFLICT);
        }
        if (operacao.idVenda() != null) return comercial.buscarVendaPorId(operacao.idVenda());
        if (operacao.respostaOs() != null) return lerRespostaOs(operacao.respostaOs());

        VendaResponse venda = gravar.get();
        if (venda.getId() > 0) {
            jdbc.update("UPDATE venda_operacoes SET id_venda=? WHERE chave_operacao=?", venda.getId(), chave);
        } else {
            try {
                jdbc.update("UPDATE venda_operacoes SET resposta_os=? WHERE chave_operacao=?", mapper.writeValueAsString(venda), chave);
            } catch (JsonProcessingException erro) {
                throw new IllegalStateException("Falha ao gravar o resultado da OS.", erro);
            }
        }
        return venda;
    }

    private VendaResponse lerRespostaOs(String resposta) {
        try {
            return mapper.readValue(resposta, VendaResponse.class);
        } catch (JsonProcessingException erro) {
            throw new IllegalStateException("Falha ao recuperar o resultado da OS.", erro);
        }
    }

    private String normalizarChave(String valor) {
        if (valor != null) {
            try {
                String uuid = UUID.fromString(valor).toString();
                if (uuid.equalsIgnoreCase(valor)) return uuid;
            } catch (IllegalArgumentException ignored) {
                // UUID.fromString aceita apenas um valor de operação por requisição.
            }
        }
        throw new DefaultErrorException("Informe um UUID valido no cabecalho Idempotency-Key.", HttpStatus.BAD_REQUEST);
    }

    private String resumo(Object dados) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(dados)));
        } catch (JsonProcessingException | NoSuchAlgorithmException erro) {
            throw new IllegalStateException("Falha ao calcular a identidade da operacao de venda.", erro);
        }
    }

    private record Operacao(int autor, String acao, String resumo, Integer idVenda, String respostaOs) {}
}
