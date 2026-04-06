SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'caixa_fechamentos' AND column_name = 'valor_informado') = 0,
  'ALTER TABLE caixa_fechamentos ADD COLUMN valor_informado DECIMAL(12,2) NOT NULL DEFAULT 0.00 AFTER valor_total',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'caixa_fechamentos' AND column_name = 'valor_quebra') = 0,
  'ALTER TABLE caixa_fechamentos ADD COLUMN valor_quebra DECIMAL(12,2) NOT NULL DEFAULT 0.00 AFTER valor_informado',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE caixa_fechamentos
SET valor_informado = valor_total,
    valor_quebra = 0.00
WHERE valor_informado = 0.00
  AND valor_quebra = 0.00
  AND valor_total <> 0.00;
