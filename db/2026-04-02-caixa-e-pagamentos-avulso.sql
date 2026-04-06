SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.columns
   WHERE table_schema = DATABASE() AND table_name = 'avulsos' AND column_name = 'forma_pagamento') = 0,
  'ALTER TABLE avulsos ADD COLUMN forma_pagamento VARCHAR(30)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS avulso_pagamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    codigo VARCHAR(40),
    id_avulso INT NOT NULL,
    data_pagamento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    forma_pagamento VARCHAR(30) NOT NULL,
    valor_pago DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_avulso_pagamentos_avulso FOREIGN KEY (id_avulso) REFERENCES avulsos(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS caixa_fechamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    data_referencia DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ABERTO',
    aberto_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fechado_em DATETIME NULL,
    valor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    valor_informado DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    valor_quebra DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    id_usuario_abertura INT NULL,
    id_usuario_fechamento INT NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_caixa_fechamentos_data UNIQUE (data_referencia)
);

CREATE TABLE IF NOT EXISTS caixa_fechamento_itens (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_caixa_fechamento INT NOT NULL,
    forma_pagamento VARCHAR(30) NOT NULL,
    valor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    quantidade_lancamentos INT NOT NULL DEFAULT 0,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_caixa_fechamento_itens_fechamento FOREIGN KEY (id_caixa_fechamento) REFERENCES caixa_fechamentos(id) ON DELETE CASCADE
);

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

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'avulso_pagamentos' AND index_name = 'idx_avulso_pagamentos_data') = 0,
  'CREATE INDEX idx_avulso_pagamentos_data ON avulso_pagamentos(data_pagamento, forma_pagamento)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = IF(
  (SELECT COUNT(*) FROM information_schema.statistics
   WHERE table_schema = DATABASE() AND table_name = 'caixa_fechamentos' AND index_name = 'idx_caixa_fechamentos_data') = 0,
  'CREATE INDEX idx_caixa_fechamentos_data ON caixa_fechamentos(data_referencia, status)',
  'SELECT 1'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
