SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'id_venda') = 0,
  'ALTER TABLE pagamentos ADD COLUMN id_venda INT NULL AFTER codigo',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'id_parcela') > 0
  AND
  (SELECT COUNT(*) FROM information_schema.tables
   WHERE table_schema = DATABASE() AND table_name = 'parcelas') > 0,
  'UPDATE pagamentos p INNER JOIN parcelas pa ON pa.id = p.id_parcela SET p.id_venda = pa.id_venda WHERE p.id_venda IS NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.table_constraints
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND constraint_name = 'fk_pagamentos_parcela') > 0,
  'ALTER TABLE pagamentos DROP FOREIGN KEY fk_pagamentos_parcela',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'id_parcela') > 0,
  'ALTER TABLE pagamentos DROP COLUMN id_parcela',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND column_name = 'id_venda') > 0
  AND
  (SELECT COUNT(*) FROM pagamentos WHERE id_venda IS NULL) = 0,
  'ALTER TABLE pagamentos MODIFY COLUMN id_venda INT NOT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.table_constraints
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND constraint_name = 'fk_pagamentos_venda') = 0,
  'ALTER TABLE pagamentos ADD CONSTRAINT fk_pagamentos_venda FOREIGN KEY (id_venda) REFERENCES vendas(id) ON DELETE CASCADE',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND index_name = 'idx_pagamentos_venda') = 0,
  'CREATE INDEX idx_pagamentos_venda ON pagamentos(id_venda)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'pagamentos' AND index_name = 'idx_pagamentos_data') = 0,
  'CREATE INDEX idx_pagamentos_data ON pagamentos(data_pagamento, forma_pagamento)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.tables
   WHERE table_schema = DATABASE() AND table_name = 'parcelas') > 0,
  'DROP TABLE parcelas',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'vendas' AND column_name = 'quantidade_parcelas') > 0,
  'ALTER TABLE vendas DROP COLUMN quantidade_parcelas',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
