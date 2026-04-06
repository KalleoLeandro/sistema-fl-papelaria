CREATE TABLE IF NOT EXISTS clientes (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(120) NOT NULL,
    documento VARCHAR(20) NULL,
    documento_normalizado VARCHAR(20) NULL,
    cep VARCHAR(15),
    endereco VARCHAR(100),
    numero INT,
    complemento VARCHAR(50),
    bairro VARCHAR(100),
    cidade VARCHAR(100),
    uf VARCHAR(2),
    telefone VARCHAR(20),
    celular VARCHAR(20),
    email VARCHAR(64),
    contato VARCHAR(100),
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_clientes_documento_normalizado UNIQUE (documento_normalizado)
);

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND index_name = 'uq_clientes_documento_normalizado') = 0,
  'ALTER TABLE clientes ADD CONSTRAINT uq_clientes_documento_normalizado UNIQUE (documento_normalizado)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'documento' AND is_nullable = 'NO') > 0,
  'ALTER TABLE clientes MODIFY COLUMN documento VARCHAR(20) NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'documento_normalizado' AND is_nullable = 'NO') > 0,
  'ALTER TABLE clientes MODIFY COLUMN documento_normalizado VARCHAR(20) NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'cep') = 0,
  'ALTER TABLE clientes ADD COLUMN cep VARCHAR(15)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'endereco') = 0,
  'ALTER TABLE clientes ADD COLUMN endereco VARCHAR(100)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'numero') = 0,
  'ALTER TABLE clientes ADD COLUMN numero INT',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'complemento') = 0,
  'ALTER TABLE clientes ADD COLUMN complemento VARCHAR(50)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'bairro') = 0,
  'ALTER TABLE clientes ADD COLUMN bairro VARCHAR(100)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'cidade') = 0,
  'ALTER TABLE clientes ADD COLUMN cidade VARCHAR(100)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'uf') = 0,
  'ALTER TABLE clientes ADD COLUMN uf VARCHAR(2)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'telefone') = 0,
  'ALTER TABLE clientes ADD COLUMN telefone VARCHAR(20)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'celular') = 0,
  'ALTER TABLE clientes ADD COLUMN celular VARCHAR(20)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'email') = 0,
  'ALTER TABLE clientes ADD COLUMN email VARCHAR(64)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'clientes' AND column_name = 'contato') = 0,
  'ALTER TABLE clientes ADD COLUMN contato VARCHAR(100)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
