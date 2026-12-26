package br.com.flinformatica.sistema_controle_equipamentos.repositories;

import java.util.HashMap;
import java.util.Map;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Apenas expressões definidas aqui podem entrar no ORDER BY. O sinal - indica ordem decrescente. */
public enum OrdenacaoPagina {
    PRODUTOS("nome, codigo", "nome categoria codigo ncm unidade_medida valor_venda estoque_atual ativo",
            Map.of("imagem", "IF(codigo IN (:comImagem), 0, 1)")),
    SERVICOS("nome, codigo", "nome codigo valor_padrao ativo"),
    CLIENTES("nome_fantasia, tipo_pessoa, id", "id nome_fantasia razao_social tipo_pessoa data_inicio data_fim"),
    CONTRATOS("nome_fantasia, id", "nome_fantasia razao_social data_inicio data_fim"),
    FORNECEDORES("razao_social, id", "documento tipo_pessoa",
            Map.of("nome_fantasia", "COALESCE(NULLIF(nome_fantasia,''),razao_social)")),
    USUARIOS("nome DESC, id", "nome login"),
    EQUIPAMENTOS("id DESC", "nome_maquina setor"),
    CHAMADOS("chamados.id DESC", "id data_inicio data_fim solicitante status_atendimento",
            Map.of("executores", "IF(JSON_VALID(executores), JSON_UNQUOTE(JSON_EXTRACT(executores, '$[0].nome')), executores)")),
    PORTAL("t.id DESC", "", Map.of("id","t.id","descricao","t.descricao","status_atendimento","a.status_atendimento")),
    OS("ordens_servico.id DESC", "nome_cliente cpf_cnpj", Map.of(
            "id", "ordens_servico.id", "data_inicio", "ordens_servico.data_inicio",
            "data_fim", "ordens_servico.data_fim", "status_atendimento", "ordens_servico.status_atendimento",
            "prioridade", "FIELD(ordens_servico.prioridade, 'BAIXA','MEDIA','ALTA')",
            "executor", """
                (SELECT e.nome FROM JSON_TABLE(IF(JSON_VALID(ordens_servico.executores),ordens_servico.executores,'[]'),
                    '$[*]' COLUMNS (pos FOR ORDINALITY, nome VARCHAR(200) PATH '$.nome', principal INT PATH '$.principal')) e
                    ORDER BY e.principal DESC, e.pos LIMIT 1)
                """)),
    ORCAMENTOS("id DESC", "id cliente_nome origem_tipo total_geral criado_em"),
    VENDAS("id DESC", "id cliente_nome data_venda forma_pagamento status total_geral", Map.of(
            "origem_tipo","origem_listagem",
            "itens.length","(SELECT COUNT(*) FROM venda_itens vi WHERE vi.id_venda=vendas.id)")),
    COMPRAS("c.id DESC", "fornecedor_nome numero_documento total valor_pago", Map.of(
            "id","c.id","data_compra","c.data_compra",
            "vencimento","COALESCE((SELECT t.vencimento FROM financeiro_titulos t WHERE t.id=c.id_titulo_financeiro),c.vencimento)",
            "status","CASE WHEN c.status='CANCELADA' THEN 'Cancelada' WHEN valor_pago>=c.total THEN 'Paga' WHEN valor_pago>0 THEN 'Parcial' ELSE 'A pagar' END")),
    CONTAS("vencimento, origem_tipo, origem_id", "descricao entidade_nome vencimento valor valor_baixado saldo",
            Map.of("situacao", "CASE WHEN NOT cancelado AND saldo>0 AND vencimento<:hoje THEN 'VENCIDO' WHEN NOT cancelado AND saldo>0 AND vencimento=:hoje THEN 'VENCE HOJE' ELSE situacao END")),
    MOVIMENTOS("data_movimento DESC, origem_tipo, origem_id, id_baixa, valor, forma_pagamento",
            "data_movimento descricao entidade_nome forma_pagamento origem_tipo",
            Map.of("valor","IF(tipo='PAGAR',-valor,valor)"));

    private final String padrao;
    private final Map<String,String> expressoes = new HashMap<>();

    OrdenacaoPagina(String padrao, String campos) {
        this(padrao, campos, Map.of());
    }

    OrdenacaoPagina(String padrao, String campos, Map<String,String> calculados) {
        this.padrao = padrao;
        for (String campo : campos.split(" ")) {
            if (!campo.isBlank()) expressoes.put(campo, campo);
        }
        expressoes.putAll(calculados);
    }

    private String parametro() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            String valor = atributos.getRequest().getParameter("ordem");
            if (valor != null) return valor;
        }
        return "";
    }

    public boolean porImagem() {
        String ordem = parametro();
        return this == PRODUTOS && ("imagem".equals(ordem) || "-imagem".equals(ordem));
    }

    public String sql() {
        String ordem = parametro();
        boolean desc = ordem.startsWith("-");
        String coluna = expressoes.get(desc ? ordem.substring(1) : ordem);
        if (coluna == null) return " ORDER BY " + padrao;
        // Mantém ausentes no fim e desempata sempre da mesma forma entre páginas.
        return " ORDER BY (" + coluna + ") IS NULL, " + coluna + (desc ? " DESC, " : " ASC, ") + padrao;
    }
}
