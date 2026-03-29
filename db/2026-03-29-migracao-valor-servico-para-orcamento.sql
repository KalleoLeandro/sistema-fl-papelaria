USE sistema_controle_equipamentos;

START TRANSACTION;

/*
    0. Garante o servico contratual padrao para atendimentos e manutencoes.
       Ele fica com valor 0.00 e deve existir apenas uma vez no cadastro.
*/

INSERT INTO servicos (
    codigo,
    nome,
    descricao,
    valor_padrao,
    ativo
)
SELECT
    'SRV-MAO-OBRA-ATEND',
    'Mão de Obra Atendimento',
    'Servico contratual padrao para atendimentos e manutencoes de empresas com contrato.',
    0.00,
    TRUE
WHERE NOT EXISTS (
    SELECT 1
    FROM servicos
    WHERE nome = 'Mão de Obra Atendimento'
);

/*
    1. Garante um orcamento vinculado para cada atendimento e manutencao,
       pois ambos passam a concentrar o valor no fluxo comercial.
       Para avulsos, continua criando apenas quando havia valor legado.
*/

INSERT INTO orcamentos (
    codigo,
    origem_tipo,
    id_atendimento,
    id_manutencao,
    id_avulso,
    cliente_nome,
    cliente_documento,
    status,
    observacoes
)
SELECT
    NULL,
    'ATENDIMENTO',
    a.id,
    NULL,
    NULL,
    e.nome_fantasia,
    e.cnpj,
    'ABERTO',
    CONCAT('Orcamento criado por migracao do atendimento #', a.id, '.')
FROM atendimentos a
INNER JOIN empresas e ON e.id = a.id_empresa
LEFT JOIN orcamentos o ON o.id_atendimento = a.id
WHERE o.id IS NULL;

INSERT INTO orcamentos (
    codigo,
    origem_tipo,
    id_atendimento,
    id_manutencao,
    id_avulso,
    cliente_nome,
    cliente_documento,
    status,
    observacoes
)
SELECT
    NULL,
    'MANUTENCAO',
    NULL,
    m.id,
    NULL,
    e.nome_fantasia,
    e.cnpj,
    'ABERTO',
    CONCAT('Orcamento criado por migracao da manutencao #', m.id, '.')
FROM manutencao m
INNER JOIN equipamentos eq ON eq.id = m.id_equipamento
INNER JOIN empresas e ON e.id = eq.id_empresa
LEFT JOIN orcamentos o ON o.id_manutencao = m.id
WHERE o.id IS NULL;

INSERT INTO orcamentos (
    codigo,
    origem_tipo,
    id_atendimento,
    id_manutencao,
    id_avulso,
    cliente_nome,
    cliente_documento,
    status,
    observacoes
)
SELECT
    NULL,
    'AVULSO',
    NULL,
    NULL,
    av.id,
    av.nome_cliente,
    av.cpf_cnpj,
    'ABERTO',
    CONCAT('Orcamento criado por migracao do valor_servico do avulso #', av.id, '.')
FROM avulsos av
LEFT JOIN orcamentos o ON o.id_avulso = av.id
WHERE COALESCE(av.valor_servico, 0) > 0
  AND o.id IS NULL;

/*
    2. Garante o item padrao "Mão de Obra Atendimento" em todos os orcamentos
       de atendimento e manutencao. O valor dele permanece zerado.
*/

INSERT INTO orcamento_itens (
    id_orcamento,
    tipo_item,
    id_produto,
    id_servico,
    descricao,
    quantidade,
    valor_unitario,
    percentual_desconto,
    valor_desconto,
    valor_total,
    ordem
)
SELECT
    o.id,
    'SERVICO',
    NULL,
    (
        SELECT s.id
        FROM servicos s
        WHERE s.nome = 'Mão de Obra Atendimento'
        ORDER BY s.id
        LIMIT 1
    ),
    'Mão de Obra Atendimento',
    1.000,
    0.00,
    0.00,
    0.00,
    0.00,
    COALESCE((SELECT MAX(oi.ordem) FROM orcamento_itens oi WHERE oi.id_orcamento = o.id), 0) + 1
FROM orcamentos o
WHERE o.origem_tipo IN ('ATENDIMENTO', 'MANUTENCAO')
  AND NOT EXISTS (
      SELECT 1
      FROM orcamento_itens oi
      WHERE oi.id_orcamento = o.id
        AND (
            oi.id_servico = (
                SELECT s.id
                FROM servicos s
                WHERE s.nome = 'Mão de Obra Atendimento'
                ORDER BY s.id
                LIMIT 1
            )
            OR oi.descricao = 'Mão de Obra Atendimento'
        )
  );

/*
    3. Move o valor legado para um item generico de servico apenas quando ja
       existia valor cadastrado anteriormente. A descricao fixa torna o script
       idempotente.
*/

INSERT INTO orcamento_itens (
    id_orcamento,
    tipo_item,
    id_produto,
    id_servico,
    descricao,
    quantidade,
    valor_unitario,
    percentual_desconto,
    valor_desconto,
    valor_total,
    ordem
)
SELECT
    o.id,
    'SERVICO',
    NULL,
    NULL,
    CONCAT('[MIGRACAO] Servico generico do atendimento #', a.id),
    1.000,
    a.valor_servico,
    0.00,
    0.00,
    a.valor_servico,
    COALESCE((SELECT MAX(oi.ordem) FROM orcamento_itens oi WHERE oi.id_orcamento = o.id), 0) + 1
FROM atendimentos a
INNER JOIN orcamentos o ON o.id_atendimento = a.id
WHERE COALESCE(a.valor_servico, 0) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM orcamento_itens oi
      WHERE oi.id_orcamento = o.id
        AND oi.descricao = CONCAT('[MIGRACAO] Servico generico do atendimento #', a.id)
  );

INSERT INTO orcamento_itens (
    id_orcamento,
    tipo_item,
    id_produto,
    id_servico,
    descricao,
    quantidade,
    valor_unitario,
    percentual_desconto,
    valor_desconto,
    valor_total,
    ordem
)
SELECT
    o.id,
    'SERVICO',
    NULL,
    NULL,
    CONCAT('[MIGRACAO] Servico generico da manutencao #', m.id),
    1.000,
    m.valor_servico,
    0.00,
    0.00,
    m.valor_servico,
    COALESCE((SELECT MAX(oi.ordem) FROM orcamento_itens oi WHERE oi.id_orcamento = o.id), 0) + 1
FROM manutencao m
INNER JOIN orcamentos o ON o.id_manutencao = m.id
WHERE COALESCE(m.valor_servico, 0) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM orcamento_itens oi
      WHERE oi.id_orcamento = o.id
        AND oi.descricao = CONCAT('[MIGRACAO] Servico generico da manutencao #', m.id)
  );

INSERT INTO orcamento_itens (
    id_orcamento,
    tipo_item,
    id_produto,
    id_servico,
    descricao,
    quantidade,
    valor_unitario,
    percentual_desconto,
    valor_desconto,
    valor_total,
    ordem
)
SELECT
    o.id,
    'SERVICO',
    NULL,
    NULL,
    CONCAT('[MIGRACAO] Valor de servico do avulso #', av.id),
    1.000,
    av.valor_servico,
    0.00,
    0.00,
    av.valor_servico,
    COALESCE((SELECT MAX(oi.ordem) FROM orcamento_itens oi WHERE oi.id_orcamento = o.id), 0) + 1
FROM avulsos av
INNER JOIN orcamentos o ON o.id_avulso = av.id
WHERE COALESCE(av.valor_servico, 0) > 0
  AND NOT EXISTS (
      SELECT 1
      FROM orcamento_itens oi
      WHERE oi.id_orcamento = o.id
        AND oi.descricao = CONCAT('[MIGRACAO] Valor de servico do avulso #', av.id)
  );

/*
    4. Recalcula totais do orcamento com base nos itens.
*/

UPDATE orcamentos o
INNER JOIN (
    SELECT
        oi.id_orcamento,
        ROUND(COALESCE(SUM(oi.valor_total), 0), 2) AS subtotal_itens,
        ROUND(COALESCE(SUM(oi.valor_desconto), 0), 2) AS desconto_itens,
        COUNT(*) AS quantidade_itens
    FROM orcamento_itens oi
    GROUP BY oi.id_orcamento
) itens ON itens.id_orcamento = o.id
SET
    o.subtotal = itens.subtotal_itens,
    o.total_desconto = ROUND(itens.desconto_itens + COALESCE(o.desconto_financeiro, 0), 2),
    o.total_acrescimo = ROUND(COALESCE(o.acrescimo_financeiro, 0), 2),
    o.total_geral = ROUND(itens.subtotal_itens - COALESCE(o.desconto_financeiro, 0) + COALESCE(o.acrescimo_financeiro, 0), 2),
    o.status = CASE
        WHEN o.status IN ('APROVADO', 'REJEITADO') THEN o.status
        WHEN itens.quantidade_itens > 0 THEN 'EM_ANALISE'
        ELSE 'ABERTO'
    END
WHERE o.origem_tipo IN ('ATENDIMENTO', 'MANUTENCAO', 'AVULSO');

/*
    5. Sincroniza valor_orcamento na origem com o total do orcamento.
*/

UPDATE atendimentos a
INNER JOIN orcamentos o ON o.id_atendimento = a.id
SET a.valor_orcamento = COALESCE(o.total_geral, 0)
WHERE o.origem_tipo = 'ATENDIMENTO';

UPDATE manutencao m
INNER JOIN orcamentos o ON o.id_manutencao = m.id
SET m.valor_orcamento = COALESCE(o.total_geral, 0)
WHERE o.origem_tipo = 'MANUTENCAO';

UPDATE avulsos av
INNER JOIN orcamentos o ON o.id_avulso = av.id
SET av.valor_orcamento = COALESCE(o.total_geral, 0)
WHERE o.origem_tipo = 'AVULSO';

/*
    6. Zera o campo legado, concluindo a migracao.
*/

UPDATE atendimentos a
INNER JOIN orcamentos o ON o.id_atendimento = a.id
SET a.valor_servico = 0.00
WHERE COALESCE(a.valor_servico, 0) > 0;

UPDATE manutencao m
INNER JOIN orcamentos o ON o.id_manutencao = m.id
SET m.valor_servico = 0.00
WHERE COALESCE(m.valor_servico, 0) > 0;

UPDATE avulsos av
INNER JOIN orcamentos o ON o.id_avulso = av.id
SET av.valor_servico = 0.00
WHERE COALESCE(av.valor_servico, 0) > 0;

COMMIT;
