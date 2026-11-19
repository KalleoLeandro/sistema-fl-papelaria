USE sistema_controle_equipamentos;

SET @ddl=IF(EXISTS(
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='avulsos' AND COLUMN_NAME='recebimento_estornado_em'
),'SELECT 1','ALTER TABLE avulsos ADD COLUMN recebimento_estornado_em DATETIME NULL');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

START TRANSACTION;
UPDATE orcamentos o JOIN avulsos a ON a.id_atendimento=o.id_atendimento
SET o.id_avulso=a.id
WHERE o.id_atendimento IS NOT NULL AND o.id_avulso IS NULL;

UPDATE vendas v JOIN orcamentos o ON o.id=v.id_orcamento
SET v.id_avulso=o.id_avulso
WHERE v.id_avulso IS NULL AND o.id_avulso IS NOT NULL;
COMMIT;

CREATE OR REPLACE VIEW financeiro_movimentos AS
 SELECT 'VENDA' AS origem_tipo,d.origem_id,'RECEBER' AS tipo,d.descricao,d.entidade_nome,d.categoria,
 DATE(p.data_pagamento) AS data_movimento,p.valor_pago AS valor,p.forma_pagamento,FALSE AS legado,NULL AS id_baixa
 FROM financeiro_documentos d JOIN pagamentos p ON p.id_venda=d.origem_id WHERE d.origem_tipo='VENDA'
 UNION ALL
 -- Usar pagamentos da OS vinculada somente se nenhuma venda vinculada possui recebimentos.
 SELECT 'VENDA',d.origem_id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(p.data_pagamento),p.valor_pago,p.forma_pagamento,FALSE,NULL
 FROM financeiro_documentos d JOIN avulso_pagamentos p ON p.id_avulso=d.id_os
 WHERE d.origem_tipo='VENDA'
 AND d.origem_id=(SELECT MIN(v.id) FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_avulso=d.id_os OR o.id_avulso=d.id_os) AND v.status='FINALIZADA')
 AND NOT EXISTS(SELECT 1 FROM pagamentos pg JOIN vendas v ON v.id=pg.id_venda LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_avulso=d.id_os OR o.id_avulso=d.id_os) AND v.status='FINALIZADA')
 UNION ALL
 -- Legados explicitamente identificados como pagos, sem gerar lancamentos ficticios.
 SELECT 'VENDA',v.id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(v.data_venda),v.total_geral,v.forma_pagamento,TRUE,NULL
 FROM vendas v JOIN financeiro_documentos d ON d.origem_tipo='VENDA' AND d.origem_id=v.id
 WHERE v.origem_tipo='PDV' AND d.id_os IS NULL
 AND UPPER(TRIM(v.forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO')
 AND NOT EXISTS(SELECT 1 FROM pagamentos p WHERE p.id_venda=v.id)
 UNION ALL
 SELECT 'OS',a.id,'RECEBER',CONCAT('OS #',a.id),COALESCE(c.nome,e.nome_fantasia,'Cliente nao informado'),'RECEITA_OS',DATE(p.data_pagamento),p.valor_pago,p.forma_pagamento,FALSE,NULL
 FROM avulso_pagamentos p JOIN avulsos a ON a.id=p.id_avulso LEFT JOIN clientes c ON c.id=a.id_cliente LEFT JOIN empresas e ON e.id=a.id_empresa
 WHERE a.recebimento_estornado_em IS NULL AND NOT EXISTS(
  SELECT 1 FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento
  WHERE (v.id_avulso=a.id OR o.id_avulso=a.id) AND v.status='FINALIZADA')
 UNION ALL
 SELECT 'OS',a.id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(COALESCE(a.data_fim,a.status_alterado_em)),d.valor,a.forma_pagamento,TRUE,NULL
 FROM avulsos a JOIN financeiro_documentos d ON d.origem_tipo='OS' AND d.origem_id=a.id
 WHERE UPPER(TRIM(a.forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO')
 AND NOT EXISTS(SELECT 1 FROM avulso_pagamentos p WHERE p.id_avulso=a.id)
 UNION ALL
 SELECT 'MANUAL',t.id,t.tipo,t.descricao,t.entidade_nome,t.categoria,b.data_pagamento,b.valor,b.forma_pagamento,FALSE,b.id
 FROM financeiro_baixas b JOIN financeiro_titulos t ON t.id=b.id_titulo WHERE b.estornado=FALSE;

