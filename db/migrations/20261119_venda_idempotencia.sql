USE sistema_controle_equipamentos;

-- As restricoes preservam todas as vendas e falham se houver duplicatas historicas.
SET @ddl=IF(EXISTS(
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='vendas' AND INDEX_NAME='uk_vendas_os_ativa'
),'SELECT 1',
'ALTER TABLE vendas ADD COLUMN id_os_venda_ativa INT GENERATED ALWAYS AS (CASE WHEN status IN (''RASCUNHO'',''FINALIZADA'') THEN id_avulso ELSE NULL END) STORED, ADD UNIQUE KEY uk_vendas_os_ativa (id_os_venda_ativa)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl=IF(EXISTS(
    SELECT 1 FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='vendas' AND INDEX_NAME='uk_vendas_orcamento'
),'SELECT 1','ALTER TABLE vendas ADD UNIQUE KEY uk_vendas_orcamento (id_orcamento)');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS venda_operacoes (
    chave_operacao CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    id_usuario INT NOT NULL,
    acao VARCHAR(48) NOT NULL,
    resumo_requisicao CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    id_venda INT NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_venda_operacao_venda FOREIGN KEY (id_venda) REFERENCES vendas(id)
);
