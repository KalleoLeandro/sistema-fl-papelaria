-- Instalação limpa do Sistema FL Papelaria. Execute o arquivo inteiro em uma base vazia.
-- O esquema final já inclui as alterações de db/migracao.sql.
CREATE DATABASE IF NOT EXISTS sistema_fl_informatica CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE sistema_fl_informatica;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS tema_sistema (
    id TINYINT PRIMARY KEY CHECK (id = 1),
    configuracao JSON NOT NULL,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS textos_padrao_pdf (
    tipo_documento ENUM('ORDEM_SERVICO', 'VENDA', 'ORCAMENTO', 'EMPRESA_OS', 'GARANTIA_OS') NOT NULL,
    texto TEXT NOT NULL,
    atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (tipo_documento)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE empresas (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    nome_fantasia VARCHAR(100) NOT NULL,
    razao_social VARCHAR(100) NOT NULL,
    cnpj VARCHAR(20),
    cnpj_normalizado VARCHAR(20) GENERATED ALWAYS AS (
        NULLIF(REPLACE(REPLACE(REPLACE(REPLACE(cnpj, '.', ''), '/', ''), '-', ''), ' ', ''), '')
    ) STORED,
    ie VARCHAR(20),
    inscricao VARCHAR(10),
    infraestrutura TEXT,
    possui_contrato BOOLEAN NOT NULL DEFAULT FALSE,
    data_inicio DATETIME NULL,
    data_fim DATETIME NULL,
    endereco VARCHAR(100),
    numero INT,
    complemento VARCHAR(50),
    bairro VARCHAR(100),
    cidade VARCHAR(100),
    uf VARCHAR(2),
    cep VARCHAR(15),
    telefone VARCHAR(20),
    celular VARCHAR(20),
    email VARCHAR(64),
    contato VARCHAR(100),
    CONSTRAINT uq_empresas_cnpj_normalizado UNIQUE (cnpj_normalizado)
);

DELIMITER //
CREATE TRIGGER trg_empresas_nomes_upper_insert
BEFORE INSERT ON empresas
FOR EACH ROW
BEGIN
    SET NEW.nome_fantasia = UPPER(TRIM(NEW.nome_fantasia));
    SET NEW.razao_social = UPPER(TRIM(NEW.razao_social));
END//
CREATE TRIGGER trg_empresas_nomes_upper_update
BEFORE UPDATE ON empresas
FOR EACH ROW
BEGIN
    SET NEW.nome_fantasia = UPPER(TRIM(NEW.nome_fantasia));
    SET NEW.razao_social = UPPER(TRIM(NEW.razao_social));
END//
DELIMITER ;

CREATE TABLE equipamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    nome_maquina VARCHAR(50) NOT NULL,
    setor VARCHAR(50) NOT NULL,
    tipo_equipamento VARCHAR(20) NOT NULL,
    placa_mae VARCHAR(50),
    modelo VARCHAR(50),
    marca VARCHAR(50),
    numero_serie VARCHAR(50),
    processador VARCHAR(50),
    memoria VARCHAR(50),
    hd_ssd VARCHAR(50),
    fonte VARCHAR(50),
    gabinete VARCHAR(50),
    id_empresa INT NOT NULL,
    observacoes TEXT,
    CONSTRAINT fk_equipamentos_empresa FOREIGN KEY (id_empresa) REFERENCES empresas(id)
);

CREATE TABLE manutencao (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    id_equipamento INT NOT NULL,
    descricao TEXT NOT NULL,
    observacoes TEXT,
    data_inicio DATETIME NOT NULL,
    data_fim DATETIME NOT NULL,
    tipo_servico VARCHAR(50) NOT NULL,
    valor_servico DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    valor_orcamento DECIMAL(10,2) DEFAULT 0.00,
    executores TEXT,
    tipo_atendimento VARCHAR(20),
    status_atendimento INT DEFAULT 1,
    motivo_cancelamento TEXT,
    deslocamento INT,
    valor_deslocamento DECIMAL(10,2) DEFAULT 0.00,
    CONSTRAINT fk_manutencao_equipamento FOREIGN KEY (id_equipamento) REFERENCES equipamentos(id) ON DELETE CASCADE
);

CREATE TABLE chamados (
    titulo VARCHAR(120) NULL,
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    id_empresa INT NOT NULL,
    descricao TEXT NOT NULL,
    observacoes TEXT,
    data_inicio DATETIME NOT NULL,
    data_fim DATETIME NOT NULL,
    solicitante VARCHAR(50) NOT NULL,
    executores TEXT,
    valor_servico DECIMAL(10,2) DEFAULT 0.00,
    valor_orcamento DECIMAL(10,2) DEFAULT 0.00,
    tipo_atendimento VARCHAR(20),
    status_atendimento INT DEFAULT 1,
    motivo_cancelamento TEXT,
    deslocamento INT,
    valor_deslocamento DECIMAL(10,2) DEFAULT 0.00,
    CONSTRAINT fk_atendimentos_empresa FOREIGN KEY (id_empresa) REFERENCES empresas(id)
);

CREATE TABLE ordens_servico (
    data_entrada DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    titulo VARCHAR(120) NULL,
    recebimento_estornado_em DATETIME NULL,
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    id_cliente INT NULL,
    id_empresa INT NULL,
    data_inicio DATETIME NULL,
    data_fim DATETIME NULL,
    executores TEXT NOT NULL,
    descricao TEXT NOT NULL,
    laudo_tecnico TEXT NULL,
    solucao_problema TEXT NULL,
    observacoes_cliente TEXT NULL,
    observacoes TEXT,
    valor_servico DECIMAL(10,2) DEFAULT 0.00,
    valor_orcamento DECIMAL(10,2) DEFAULT 0.00,
    forma_pagamento VARCHAR(30),
    tipo_atendimento VARCHAR(20),
    status_atendimento INT DEFAULT 1,
    status_alterado_em DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    motivo_cancelamento TEXT,
    deslocamento INT,
    valor_deslocamento DECIMAL(10,2) DEFAULT 0.00,
    desconto_recebimento DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes_recebimento TEXT NULL,
    total DECIMAL(10,2) DEFAULT 0.00,
    KEY idx_avulsos_status_mes (status_atendimento, status_alterado_em),
    prazo_previsto DATETIME NULL,
    tma_base_segundos BIGINT NULL,
    tma_finalizado_em DATETIME NULL,
    tma_ciclo_inicio DATETIME NULL,
    tma_segundos BIGINT NULL,
    google_event_id VARCHAR(1024) CHARACTER SET ascii COLLATE ascii_bin NULL,
    UNIQUE KEY uk_os_google_event (google_event_id),
    KEY idx_os_tma_finalizacao (tma_finalizado_em DESC, id DESC)
);

CREATE TABLE ordem_servico_pagamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    codigo VARCHAR(40),
    id_ordem_servico INT NOT NULL,
    data_pagamento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    forma_pagamento VARCHAR(30) NOT NULL,
    valor_pago DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    troco DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_avulso_pagamentos_avulso FOREIGN KEY (id_ordem_servico) REFERENCES ordens_servico(id) ON DELETE CASCADE
);

CREATE TABLE clientes (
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

-- Cliente padrão para vendas sem identificação.
INSERT INTO clientes (id, nome) VALUES (6, 'CONSUMIDOR FINAL');

ALTER TABLE ordens_servico
    ADD CONSTRAINT fk_avulsos_cliente FOREIGN KEY (id_cliente) REFERENCES clientes(id),
    ADD CONSTRAINT fk_avulsos_empresa FOREIGN KEY (id_empresa) REFERENCES empresas(id),
    ADD CONSTRAINT chk_avulsos_cliente CHECK (
        (id_cliente IS NOT NULL AND id_empresa IS NULL)
        OR (id_cliente IS NULL AND id_empresa IS NOT NULL)
    );

CREATE TABLE agendamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    titulo VARCHAR(150) NOT NULL,
    tipo_tarefa VARCHAR(100) NOT NULL,
    data_agendamento DATETIME NOT NULL,
    detalhes TEXT,
    concluido BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    data_fim DATETIME NULL,
    fuso_horario VARCHAR(80) NOT NULL DEFAULT 'America/Sao_Paulo',
    dia_inteiro BOOLEAN NOT NULL DEFAULT FALSE,
    local_evento VARCHAR(255) NULL,
    cor_google VARCHAR(2) NULL,
    google_event_id VARCHAR(1024) CHARACTER SET ascii COLLATE ascii_bin NULL,
    UNIQUE KEY uk_agendamentos_google_event (google_event_id)
);

CREATE TABLE login (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    login VARCHAR(64) UNIQUE NOT NULL,
    senha VARCHAR(64) NOT NULL,
    perfil VARCHAR(20) NOT NULL
);

-- Ordem do menu lateral escolhida por cada usuário.
CREATE TABLE IF NOT EXISTS usuario_menu (
    id_usuario INT NOT NULL PRIMARY KEY,
    ordem VARCHAR(2000) NOT NULL,
    CONSTRAINT fk_usuario_menu_login FOREIGN KEY (id_usuario) REFERENCES login(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE historico_alteracoes (
    id INT PRIMARY KEY AUTO_INCREMENT,
    tabela VARCHAR(50) NOT NULL,
    nome_usuario VARCHAR(100) NOT NULL,
    tipo_alteracao VARCHAR(50) NOT NULL,
    data_alteracao DATETIME NOT NULL,
    id_tabela INT NOT NULL
);

CREATE TABLE produtos (
    codigo INT PRIMARY KEY AUTO_INCREMENT,
    ncm CHAR(8) NULL,
    categoria VARCHAR(100) NULL,
    marca VARCHAR(100) NULL,
    fornecedor_principal VARCHAR(200) NULL,
    codigo_ref VARCHAR(60) NULL,
    cest VARCHAR(7) NULL,
    id_usuario_criacao INT NULL,

    nome VARCHAR(120) NOT NULL,
    descricao TEXT,
    unidade_medida VARCHAR(20) NOT NULL DEFAULT 'UN',
    valor_venda DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    estoque_atual DECIMAL(12,3) NOT NULL DEFAULT 0.000,
    estoque_minimo DECIMAL(12,3) NOT NULL DEFAULT 0.000,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    valor_custo DECIMAL(12,2) NOT NULL DEFAULT 0.00
);


CREATE TABLE IF NOT EXISTS produto_codigos (
    codigo VARCHAR(40) NOT NULL,
    id_produto INT NOT NULL,
    PRIMARY KEY (codigo, id_produto),
    CONSTRAINT fl_produto_codigos_codigo FOREIGN KEY (id_produto) REFERENCES produtos(codigo) ON UPDATE CASCADE ON DELETE CASCADE
);

-- Categorias e marcas incluídas pelo cadastro de produtos.
CREATE TABLE IF NOT EXISTS produto_opcoes (
    tipo ENUM('CATEGORIA','MARCA') NOT NULL,
    nome VARCHAR(100) NOT NULL,
    PRIMARY KEY (tipo, nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE servicos (
    codigo INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    nome VARCHAR(120) NOT NULL,
    descricao TEXT,
    valor_padrao DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE orcamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    codigo VARCHAR(40),
    origem_tipo VARCHAR(20) NOT NULL,
    id_chamado INT NULL,
    id_manutencao INT NULL,
    id_ordem_servico INT NULL,
    cliente_nome VARCHAR(120) NOT NULL,
    cliente_documento VARCHAR(20),
    status VARCHAR(30) NOT NULL DEFAULT 'ABERTO',
    validade_em DATE NULL,
    aprovado_em DATETIME NULL,
    desconto_financeiro DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    acrescimo_financeiro DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    subtotal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_desconto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_acrescimo DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_geral DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orcamentos_atendimento FOREIGN KEY (id_chamado) REFERENCES chamados(id) ON DELETE CASCADE,
    CONSTRAINT fk_orcamentos_manutencao FOREIGN KEY (id_manutencao) REFERENCES manutencao(id) ON DELETE CASCADE,
    CONSTRAINT fk_orcamentos_avulso FOREIGN KEY (id_ordem_servico) REFERENCES ordens_servico(id) ON DELETE CASCADE
);

CREATE TABLE orcamento_itens (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_orcamento INT NULL,
    tipo_item VARCHAR(20) NOT NULL,
    id_produto INT NULL,
    codigo_servico INT NULL,
    descricao VARCHAR(255) NOT NULL,
    quantidade DECIMAL(12,3) NOT NULL DEFAULT 0.000,
    valor_unitario DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    percentual_desconto DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    valor_desconto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    valor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    ordem INT NOT NULL DEFAULT 1,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orcamento_itens_orcamento FOREIGN KEY (id_orcamento) REFERENCES orcamentos(id) ON DELETE CASCADE,
    CONSTRAINT fl_orcamento_itens_codigo FOREIGN KEY (id_produto) REFERENCES produtos(codigo) ON UPDATE CASCADE,
    CONSTRAINT fk_orcamento_itens_servico FOREIGN KEY (codigo_servico) REFERENCES servicos(codigo) ON UPDATE CASCADE
);

CREATE TABLE vendas (
    estoque_baixado BOOLEAN NULL DEFAULT NULL,
    cancelado_em DATETIME NULL,
    motivo_cancelamento TEXT NULL,
    id_ordem_servico INT NULL,
    CONSTRAINT fk_vendas_os FOREIGN KEY (id_ordem_servico) REFERENCES ordens_servico(id),
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_usuario_criacao INT NULL,
    codigo VARCHAR(40),
    id_orcamento INT NULL,
    origem_tipo VARCHAR(20) NOT NULL,
    cliente_nome VARCHAR(120) NOT NULL,
    cliente_documento VARCHAR(20),
    status VARCHAR(30) NOT NULL DEFAULT 'FINALIZADA',
    data_venda DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    forma_pagamento VARCHAR(30),
    subtotal DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_desconto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_acrescimo DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_geral DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vendas_orcamento FOREIGN KEY (id_orcamento) REFERENCES orcamentos(id)
);

ALTER TABLE vendas
    ADD COLUMN id_os_venda_ativa INT GENERATED ALWAYS AS
        (CASE WHEN status IN ('RASCUNHO','FINALIZADA') THEN id_ordem_servico ELSE NULL END) STORED,
    ADD UNIQUE KEY uk_vendas_os_ativa (id_os_venda_ativa),
    ADD UNIQUE KEY uk_vendas_orcamento (id_orcamento);

CREATE TABLE IF NOT EXISTS venda_operacoes (
    chave_operacao CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    id_usuario INT NOT NULL,
    acao VARCHAR(48) NOT NULL,
    resumo_requisicao CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    id_venda INT NULL,
    resposta_os JSON NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_venda_operacao_venda FOREIGN KEY (id_venda) REFERENCES vendas(id)
);

CREATE TABLE IF NOT EXISTS os_preparacoes (
    id_os INT PRIMARY KEY,
    dados JSON NOT NULL,
    CONSTRAINT fk_os_preparacao FOREIGN KEY (id_os) REFERENCES ordens_servico(id) ON DELETE CASCADE
);

CREATE TABLE venda_itens (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_venda INT NOT NULL,
    tipo_item VARCHAR(20) NOT NULL,
    id_produto INT NULL,
    codigo_servico INT NULL,
    descricao VARCHAR(255) NOT NULL,
    quantidade DECIMAL(12,3) NOT NULL DEFAULT 0.000,
    valor_unitario DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    percentual_desconto DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    valor_desconto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    valor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_venda_itens_venda FOREIGN KEY (id_venda) REFERENCES vendas(id) ON DELETE CASCADE,
    CONSTRAINT fl_venda_itens_codigo FOREIGN KEY (id_produto) REFERENCES produtos(codigo) ON UPDATE CASCADE,
    CONSTRAINT fk_venda_itens_servico FOREIGN KEY (codigo_servico) REFERENCES servicos(codigo) ON UPDATE CASCADE
);

CREATE TABLE pagamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    codigo VARCHAR(40),
    id_venda INT NOT NULL,
    data_pagamento DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    forma_pagamento VARCHAR(30) NOT NULL,
    valor_pago DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    troco DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    observacoes TEXT,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pagamentos_venda FOREIGN KEY (id_venda) REFERENCES vendas(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS caixa_contagem (
    tipo ENUM('MOEDA','CEDULA') NOT NULL,
    centavos INT UNSIGNED NOT NULL,
    quantidade INT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (tipo, centavos),
    CHECK (quantidade <= 999999999),
    CHECK ((tipo='MOEDA' AND centavos IN (1,5,10,25,50,100))
        OR (tipo='CEDULA' AND centavos IN (100,200,500,1000,2000,5000,10000,20000)))
);

INSERT INTO caixa_contagem (tipo, centavos) VALUES
    ('MOEDA',1),('MOEDA',5),('MOEDA',10),('MOEDA',25),('MOEDA',50),('MOEDA',100),
    ('CEDULA',100),('CEDULA',200),('CEDULA',500),('CEDULA',1000),
    ('CEDULA',2000),('CEDULA',5000),('CEDULA',10000),('CEDULA',20000)
ON DUPLICATE KEY UPDATE quantidade=quantidade;

CREATE TABLE caixa_fechamentos (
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

CREATE TABLE caixa_fechamento_itens (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_caixa_fechamento INT NOT NULL,
    forma_pagamento VARCHAR(30) NOT NULL,
    valor_total DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    valor_troco DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    quantidade_lancamentos INT NOT NULL DEFAULT 0,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_caixa_fechamento_itens_fechamento FOREIGN KEY (id_caixa_fechamento) REFERENCES caixa_fechamentos(id) ON DELETE CASCADE
);

CREATE TABLE outbox_eventos (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id BIGINT NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    tentativas INT NOT NULL DEFAULT 0,
    disponivel_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processado_em DATETIME NULL,
    erro TEXT NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE INDEX idx_produtos_nome ON produtos(nome);
CREATE INDEX idx_servicos_nome ON servicos(nome);
CREATE INDEX idx_orcamentos_status ON orcamentos(status, origem_tipo);
CREATE INDEX idx_orcamentos_cliente ON orcamentos(cliente_nome);
CREATE INDEX idx_orcamento_itens_orcamento ON orcamento_itens(id_orcamento, ordem);
CREATE INDEX idx_orcamentos_atendimento ON orcamentos(id_chamado, id);
CREATE INDEX idx_orcamentos_manutencao ON orcamentos(id_manutencao, id);
CREATE INDEX idx_orcamentos_avulso ON orcamentos(id_ordem_servico, id);
CREATE INDEX idx_vendas_orcamento ON vendas(id_orcamento, id);
CREATE INDEX idx_vendas_status ON vendas(status, data_venda);
CREATE INDEX idx_venda_itens_venda ON venda_itens(id_venda);
CREATE INDEX idx_pagamentos_data ON pagamentos(data_pagamento, forma_pagamento);
CREATE INDEX idx_pagamentos_venda ON pagamentos(id_venda);
CREATE INDEX idx_avulso_pagamentos_data ON ordem_servico_pagamentos(data_pagamento, forma_pagamento);
CREATE INDEX idx_caixa_fechamentos_data ON caixa_fechamentos(data_referencia, status);
CREATE INDEX idx_outbox_eventos_status ON outbox_eventos(status, disponivel_em);
CREATE INDEX idx_outbox_eventos_aggregate ON outbox_eventos(aggregate_type, aggregate_id);

INSERT INTO login (nome, login, senha, perfil)
SELECT 'Master User', 'admin', 'admin', 'ADMIN'
WHERE NOT EXISTS (
    SELECT 1 FROM login WHERE login = 'admin'
);

CREATE TABLE IF NOT EXISTS fornecedores (
    id INT PRIMARY KEY AUTO_INCREMENT,
    tipo_pessoa VARCHAR(1) NOT NULL,
    documento VARCHAR(18) NULL,
    nome_fantasia VARCHAR(120) NULL,
    razao_social VARCHAR(120) NOT NULL,
    inscricao_estadual VARCHAR(14) NULL,
    inscricao_municipal VARCHAR(15) NULL,
    cep VARCHAR(8) NULL,
    endereco VARCHAR(120) NULL,
    numero VARCHAR(60) NULL,
    complemento VARCHAR(120) NULL,
    bairro VARCHAR(60) NULL,
    cidade VARCHAR(60) NULL,
    uf VARCHAR(2) NULL,
    telefone VARCHAR(20) NULL,
    celular VARCHAR(20) NULL,
    email VARCHAR(254) NULL,
    contato VARCHAR(120) NULL,
    criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_fornecedores_documento UNIQUE (documento),
    INDEX idx_fornecedores_nome (razao_social)
);

CREATE TRIGGER trg_clientes_nomes_upper_insert
BEFORE INSERT ON clientes FOR EACH ROW
    SET NEW.nome = UPPER(TRIM(NEW.nome));

CREATE TRIGGER trg_clientes_nomes_upper_update
BEFORE UPDATE ON clientes FOR EACH ROW
    SET NEW.nome = UPPER(TRIM(NEW.nome));

CREATE TRIGGER trg_fornecedores_nomes_upper_insert
BEFORE INSERT ON fornecedores FOR EACH ROW
    SET NEW.nome_fantasia = UPPER(TRIM(NEW.nome_fantasia)),
        NEW.razao_social = UPPER(TRIM(NEW.razao_social));

CREATE TRIGGER trg_fornecedores_nomes_upper_update
BEFORE UPDATE ON fornecedores FOR EACH ROW
    SET NEW.nome_fantasia = UPPER(TRIM(NEW.nome_fantasia)),
        NEW.razao_social = UPPER(TRIM(NEW.razao_social));

CREATE TRIGGER trg_chamados_titulo_upper_insert
BEFORE INSERT ON chamados FOR EACH ROW
    SET NEW.titulo = UPPER(TRIM(NEW.titulo));

CREATE TRIGGER trg_chamados_titulo_upper_update
BEFORE UPDATE ON chamados FOR EACH ROW
    SET NEW.titulo = UPPER(TRIM(NEW.titulo));

CREATE TRIGGER trg_os_titulo_upper_insert
BEFORE INSERT ON ordens_servico FOR EACH ROW
    SET NEW.titulo = UPPER(TRIM(NEW.titulo));

CREATE TRIGGER trg_os_titulo_upper_update
BEFORE UPDATE ON ordens_servico FOR EACH ROW
    SET NEW.titulo = UPPER(TRIM(NEW.titulo));

CREATE TABLE IF NOT EXISTS financeiro_titulos (
 id INT PRIMARY KEY AUTO_INCREMENT,
 tipo VARCHAR(7) NOT NULL,
 descricao VARCHAR(255) NOT NULL,
 entidade_nome VARCHAR(120) NOT NULL,
 id_fornecedor INT NULL,
 categoria VARCHAR(40) NOT NULL,
 competencia DATE NOT NULL,
 vencimento DATE NOT NULL,
 valor DECIMAL(12,2) NOT NULL,
 observacoes VARCHAR(2000) NULL,
 cancelado BOOLEAN NOT NULL DEFAULT FALSE,
 id_usuario_criacao INT NULL,
 criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 CONSTRAINT fk_financeiro_fornecedor FOREIGN KEY(id_fornecedor) REFERENCES fornecedores(id),
 INDEX idx_financeiro_titulos_periodo(tipo,vencimento), INDEX idx_financeiro_competencia(competencia,categoria)
);
CREATE TABLE IF NOT EXISTS financeiro_baixas (
 id INT PRIMARY KEY AUTO_INCREMENT,
 id_titulo INT NOT NULL,
 data_pagamento DATE NOT NULL,
 valor DECIMAL(12,2) NOT NULL,
 forma_pagamento VARCHAR(30) NOT NULL,
 observacoes VARCHAR(1000) NULL,
 estornado BOOLEAN NOT NULL DEFAULT FALSE,
 motivo_estorno VARCHAR(500) NULL,
 id_usuario_criacao INT NULL,
 criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 estornado_em DATETIME NULL,
 CONSTRAINT fk_financeiro_baixa_titulo FOREIGN KEY(id_titulo) REFERENCES financeiro_titulos(id),
 INDEX idx_financeiro_baixas_data(data_pagamento), INDEX idx_financeiro_baixas_titulo(id_titulo,estornado)
);
CREATE TABLE IF NOT EXISTS financeiro_vencimentos (
 origem_tipo VARCHAR(8) NOT NULL,
 origem_id INT NOT NULL,
 vencimento DATE NOT NULL,
 atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 PRIMARY KEY(origem_tipo,origem_id)
);
SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='venda_itens' AND COLUMN_NAME='valor_custo_unitario'), 'SELECT 1', 'ALTER TABLE venda_itens ADD COLUMN valor_custo_unitario DECIMAL(12,2) NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Uma venda gerada a partir de OS substitui a OS no financeiro: nao somar duas receitas.
CREATE OR REPLACE VIEW financeiro_documentos AS
 SELECT 'VENDA' AS origem_tipo,v.id AS origem_id,'RECEBER' AS tipo,CONCAT('Venda #',COALESCE(v.codigo,v.id)) AS descricao,
 v.cliente_nome AS entidade_nome,NULL AS id_fornecedor,'RECEITA_VENDAS' AS categoria,
 DATE(v.data_venda) AS competencia,COALESCE(p.vencimento,DATE(v.data_venda)) AS vencimento,
 v.total_geral AS valor,v.total_geral+v.total_desconto AS valor_bruto,v.total_desconto AS desconto,
 FALSE AS cancelado,COALESCE(v.id_ordem_servico,o.id_ordem_servico) AS id_os
 FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento
 LEFT JOIN financeiro_vencimentos p ON p.origem_tipo='VENDA' AND p.origem_id=v.id
 WHERE v.status='FINALIZADA'
 UNION ALL
 SELECT 'OS',a.id,'RECEBER',CONCAT('OS #',a.id),COALESCE(c.nome,e.nome_fantasia,'Cliente nao informado'),NULL,'RECEITA_OS',
 DATE(COALESCE(a.data_fim,a.status_alterado_em,a.data_inicio)),
 COALESCE(p.vencimento,DATE(COALESCE(a.data_fim,a.status_alterado_em,a.data_inicio))),
 GREATEST(a.total-a.desconto_recebimento,0),a.total,a.desconto_recebimento,FALSE,a.id
 FROM ordens_servico a LEFT JOIN clientes c ON c.id=a.id_cliente LEFT JOIN empresas e ON e.id=a.id_empresa
 LEFT JOIN financeiro_vencimentos p ON p.origem_tipo='OS' AND p.origem_id=a.id
 WHERE a.status_atendimento IN (3,6) AND (a.total>0 OR EXISTS (SELECT 1 FROM ordem_servico_pagamentos hist WHERE hist.id_ordem_servico=a.id)) AND NOT EXISTS
 (SELECT 1 FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_ordem_servico=a.id OR o.id_ordem_servico=a.id) AND v.status='FINALIZADA')
 UNION ALL
 SELECT 'MANUAL',t.id,t.tipo,t.descricao,t.entidade_nome,t.id_fornecedor,t.categoria,t.competencia,t.vencimento,t.valor,t.valor,0,t.cancelado,NULL
 FROM financeiro_titulos t;

CREATE OR REPLACE VIEW financeiro_movimentos AS
 SELECT 'VENDA' AS origem_tipo,d.origem_id,'RECEBER' AS tipo,d.descricao,d.entidade_nome,d.categoria,
 DATE(p.data_pagamento) AS data_movimento,p.valor_pago AS valor,p.forma_pagamento,FALSE AS legado,NULL AS id_baixa
 FROM financeiro_documentos d JOIN pagamentos p ON p.id_venda=d.origem_id WHERE d.origem_tipo='VENDA'
 UNION ALL
 -- Usar pagamentos da OS vinculada somente se nenhuma venda vinculada possui recebimentos.
 SELECT 'VENDA',d.origem_id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(p.data_pagamento),p.valor_pago,p.forma_pagamento,FALSE,NULL
 FROM financeiro_documentos d JOIN ordem_servico_pagamentos p ON p.id_ordem_servico=d.id_os
 WHERE d.origem_tipo='VENDA'
 AND d.origem_id=(SELECT MIN(v.id) FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_ordem_servico=d.id_os OR o.id_ordem_servico=d.id_os) AND v.status='FINALIZADA')
 AND NOT EXISTS(SELECT 1 FROM pagamentos pg JOIN vendas v ON v.id=pg.id_venda LEFT JOIN orcamentos o ON o.id=v.id_orcamento WHERE (v.id_ordem_servico=d.id_os OR o.id_ordem_servico=d.id_os) AND v.status='FINALIZADA')
 UNION ALL
 -- Legados explicitamente identificados como pagos, sem gerar lancamentos ficticios.
 SELECT 'VENDA',v.id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(v.data_venda),v.total_geral,v.forma_pagamento,TRUE,NULL
 FROM vendas v JOIN financeiro_documentos d ON d.origem_tipo='VENDA' AND d.origem_id=v.id
 WHERE v.origem_tipo='PDV' AND d.id_os IS NULL
 AND UPPER(TRIM(v.forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO')
 AND NOT EXISTS(SELECT 1 FROM pagamentos p WHERE p.id_venda=v.id)
 UNION ALL
 SELECT 'OS',a.id,'RECEBER',CONCAT('OS #',a.id),COALESCE(c.nome,e.nome_fantasia,'Cliente nao informado'),'RECEITA_OS',DATE(p.data_pagamento),p.valor_pago,p.forma_pagamento,FALSE,NULL
 FROM ordem_servico_pagamentos p JOIN ordens_servico a ON a.id=p.id_ordem_servico LEFT JOIN clientes c ON c.id=a.id_cliente LEFT JOIN empresas e ON e.id=a.id_empresa
 WHERE a.recebimento_estornado_em IS NULL AND NOT EXISTS(
  SELECT 1 FROM vendas v LEFT JOIN orcamentos o ON o.id=v.id_orcamento
  WHERE (v.id_ordem_servico=a.id OR o.id_ordem_servico=a.id) AND v.status='FINALIZADA')
 UNION ALL
 SELECT 'OS',a.id,'RECEBER',d.descricao,d.entidade_nome,d.categoria,DATE(COALESCE(a.data_fim,a.status_alterado_em)),d.valor,a.forma_pagamento,TRUE,NULL
 FROM ordens_servico a JOIN financeiro_documentos d ON d.origem_tipo='OS' AND d.origem_id=a.id
 WHERE UPPER(TRIM(a.forma_pagamento)) IN ('PIX','BOLETO','CARTAO','CARTAO_CREDITO','CARTAO_DEBITO','DINHEIRO')
 AND NOT EXISTS(SELECT 1 FROM ordem_servico_pagamentos p WHERE p.id_ordem_servico=a.id)
 UNION ALL
 SELECT 'MANUAL',t.id,t.tipo,t.descricao,t.entidade_nome,t.categoria,b.data_pagamento,b.valor,b.forma_pagamento,FALSE,b.id
 FROM financeiro_baixas b JOIN financeiro_titulos t ON t.id=b.id_titulo WHERE b.estornado=FALSE;

CREATE OR REPLACE VIEW financeiro_contas AS
 SELECT d.*,COALESCE(m.valor_baixado,0) AS valor_baixado,GREATEST(d.valor-COALESCE(m.valor_baixado,0),0) AS saldo,
 CASE WHEN d.cancelado THEN 'CANCELADO' WHEN COALESCE(m.valor_baixado,0)>=d.valor THEN 'QUITADO'
 WHEN COALESCE(m.valor_baixado,0)>0 THEN 'PARCIAL' ELSE 'ABERTO' END AS situacao
 FROM financeiro_documentos d LEFT JOIN
 (SELECT origem_tipo,origem_id,SUM(valor) AS valor_baixado FROM financeiro_movimentos GROUP BY origem_tipo,origem_id) m
 ON m.origem_tipo=d.origem_tipo AND m.origem_id=d.origem_id;

CREATE TABLE IF NOT EXISTS compras (
 id INT PRIMARY KEY AUTO_INCREMENT, id_fornecedor INT NULL, fornecedor_nome VARCHAR(120) NOT NULL,
 data_compra DATE NOT NULL, vencimento DATE NOT NULL, numero_documento VARCHAR(60) NULL, chave_nfe VARCHAR(44) NULL,
 origem VARCHAR(10) NOT NULL DEFAULT 'MANUAL', chave_operacao VARCHAR(36) NOT NULL, resumo_requisicao CHAR(64) NOT NULL,
 subtotal DECIMAL(12,2) NOT NULL, desconto DECIMAL(12,2) NOT NULL DEFAULT 0,
 frete DECIMAL(12,2) NOT NULL DEFAULT 0, outras_despesas DECIMAL(12,2) NOT NULL DEFAULT 0,
 total DECIMAL(12,2) NOT NULL, observacoes VARCHAR(2000) NULL, status VARCHAR(12) NOT NULL DEFAULT 'CONFIRMADA',
 id_titulo_financeiro INT NULL, id_usuario_criacao INT NOT NULL, criado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
 cancelado_em DATETIME NULL, id_usuario_cancelamento INT NULL, motivo_cancelamento VARCHAR(500) NULL,
 UNIQUE KEY uk_compra_operacao(chave_operacao), UNIQUE KEY uk_compra_nfe(chave_nfe), UNIQUE KEY uk_compra_titulo(id_titulo_financeiro), INDEX idx_compra_data(data_compra,id),
 CONSTRAINT fk_compra_fornecedor FOREIGN KEY(id_fornecedor) REFERENCES fornecedores(id),
 CONSTRAINT fk_compra_titulo FOREIGN KEY(id_titulo_financeiro) REFERENCES financeiro_titulos(id)
);
CREATE TABLE IF NOT EXISTS compra_itens (
 id INT PRIMARY KEY AUTO_INCREMENT, id_compra INT NOT NULL, id_produto INT NOT NULL,
 codigo VARCHAR(40) NULL, nome VARCHAR(120) NOT NULL, unidade_medida VARCHAR(20) NOT NULL,
 quantidade DECIMAL(12,3) NOT NULL, valor_unitario DECIMAL(12,2) NOT NULL, valor_total DECIMAL(12,2) NOT NULL,
 CONSTRAINT fk_compra_item_compra FOREIGN KEY(id_compra) REFERENCES compras(id),
 CONSTRAINT fl_compra_itens_codigo FOREIGN KEY(id_produto) REFERENCES produtos(codigo) ON UPDATE CASCADE, INDEX idx_compra_item_produto(id_produto,id_compra)
);
-- Serializa a resolucao de codigo/nome, inclusive criacao concorrente de produtos.
CREATE TABLE IF NOT EXISTS compras_catalogo_lock (id INT PRIMARY KEY);
INSERT IGNORE INTO compras_catalogo_lock(id) VALUES(1);

SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='login' AND COLUMN_NAME='id_empresa'),'SELECT 1','ALTER TABLE login ADD COLUMN id_empresa INT NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ordens_servico' AND COLUMN_NAME='id_chamado'),'SELECT 1','ALTER TABLE ordens_servico ADD COLUMN id_chamado INT NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ordens_servico' AND COLUMN_NAME='prioridade'),'SELECT 1','ALTER TABLE ordens_servico ADD COLUMN prioridade VARCHAR(5) NOT NULL DEFAULT ''MEDIA''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='ordens_servico' AND COLUMN_NAME='atualizado_em'),'SELECT 1','ALTER TABLE ordens_servico ADD COLUMN atualizado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='chamados' AND COLUMN_NAME='chave_abertura'),'SELECT 1','ALTER TABLE chamados ADD COLUMN chave_abertura CHAR(36) NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='chamados' AND COLUMN_NAME='aberto_em'),'SELECT 1','ALTER TABLE chamados ADD COLUMN aberto_em DATETIME NULL');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
ALTER TABLE chamados MODIFY data_fim DATETIME NULL;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME='login' AND CONSTRAINT_NAME='fk_login_empresa'),'SELECT 1','ALTER TABLE login ADD CONSTRAINT fk_login_empresa FOREIGN KEY (id_empresa) REFERENCES empresas(id)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME='ordens_servico' AND CONSTRAINT_NAME='fk_os_atendimento'),'SELECT 1','ALTER TABLE ordens_servico ADD CONSTRAINT fk_os_atendimento FOREIGN KEY (id_chamado) REFERENCES chamados(id)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME='ordens_servico' AND CONSTRAINT_NAME='uk_os_atendimento'),'SELECT 1','ALTER TABLE ordens_servico ADD CONSTRAINT uk_os_atendimento UNIQUE (id_chamado)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl=IF(EXISTS(SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA=DATABASE() AND TABLE_NAME='chamados' AND CONSTRAINT_NAME='uk_atendimento_abertura'),'SELECT 1','ALTER TABLE chamados ADD CONSTRAINT uk_atendimento_abertura UNIQUE (chave_abertura)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
DROP TRIGGER IF EXISTS trg_os_sincronizar_atendimento;
DELIMITER //
CREATE TRIGGER trg_os_sincronizar_atendimento AFTER UPDATE ON ordens_servico FOR EACH ROW
BEGIN
 IF NEW.id_chamado IS NOT NULL THEN
  UPDATE chamados SET status_atendimento=NEW.status_atendimento,executores=NEW.executores,
   data_inicio=NEW.data_inicio,data_fim=NEW.data_fim,tipo_atendimento=NEW.tipo_atendimento,
   motivo_cancelamento=NEW.motivo_cancelamento
  WHERE id=NEW.id_chamado;
 END IF;
END//
DELIMITER ;

-- Estruturas de compatibilidade para executores e importacao de XML.
CREATE TABLE executores_legado_backup (
    origem VARCHAR(20) NOT NULL,
    origem_id INT NOT NULL,
    executores LONGTEXT,
    migrado_em DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (origem, origem_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE importacoes_xml (
    id_compra INT NOT NULL,
    id_cliente INT DEFAULT NULL,
    id_empresa INT DEFAULT NULL,
    cliente_nome VARCHAR(120) NOT NULL,
    cliente_documento VARCHAR(20) NOT NULL,
    PRIMARY KEY (id_compra),
    KEY fk_importacao_xml_cliente (id_cliente),
    KEY fk_importacao_xml_empresa (id_empresa),
    CONSTRAINT fk_importacao_xml_cliente FOREIGN KEY (id_cliente) REFERENCES clientes (id) ON DELETE SET NULL,
    CONSTRAINT fk_importacao_xml_compra FOREIGN KEY (id_compra) REFERENCES compras (id),
    CONSTRAINT fk_importacao_xml_empresa FOREIGN KEY (id_empresa) REFERENCES empresas (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE xml_produtos_fornecedor (
    id_fornecedor INT NOT NULL,
    codigo_fornecedor VARCHAR(60) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    id_produto INT NOT NULL,
    PRIMARY KEY (id_fornecedor, codigo_fornecedor),
    KEY fk_xml_produto_catalogo (id_produto),
    CONSTRAINT fl_xml_produtos_fornecedor_codigo FOREIGN KEY (id_produto) REFERENCES produtos(codigo) ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_xml_produto_fornecedor FOREIGN KEY (id_fornecedor) REFERENCES fornecedores (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Google Calendar
CREATE TABLE agenda_google_pendencias (
    google_event_id VARCHAR(1024) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    versao CHAR(36) NOT NULL,
    excluir BOOLEAN NOT NULL,
    tentar_em DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    tentativas INT NOT NULL DEFAULT 0
);

CREATE TABLE agenda_google_conexao (
    id INT PRIMARY KEY,
    calendario VARCHAR(255) NOT NULL,
    tokens TEXT NOT NULL,
    sincronizado_em DATETIME NULL
);

-- TMA e bloqueios de ordens de servico
CREATE TABLE ordem_servico_bloqueios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    id_ordem_servico INT NOT NULL,
    motivo VARCHAR(500) NOT NULL,
    inicio DATETIME NOT NULL,
    fim DATETIME NULL,
    bloqueado_por INT NOT NULL,
    desbloqueado_por INT NULL,
    ativo TINYINT GENERATED ALWAYS AS (CASE WHEN fim IS NULL THEN 1 END) STORED,
    UNIQUE KEY uk_os_bloqueio_ativo (id_ordem_servico, ativo),
    KEY idx_os_bloqueios (id_ordem_servico, inicio),
    FOREIGN KEY (id_ordem_servico) REFERENCES ordens_servico(id) ON DELETE CASCADE
);

DELIMITER $$
CREATE FUNCTION os_tma_base() RETURNS BIGINT
READS SQL DATA
BEGIN
    DECLARE base BIGINT;
    WITH amostra AS (
        SELECT tma_segundos
        FROM ordens_servico
        WHERE status_atendimento IN (3,6) AND tma_finalizado_em IS NOT NULL AND tma_segundos >= 0
        ORDER BY tma_finalizado_em DESC, id DESC
        LIMIT 100
    ), resumo AS (
        SELECT COUNT(*) AS quantidade, AVG(tma_segundos) AS media FROM amostra
    )
    SELECT CASE WHEN MAX(r.quantidade) < 100 THEN 259200
           ELSE ROUND(AVG(CASE WHEN a.tma_segundos <= r.media + 259200 THEN a.tma_segundos END))
           END INTO base
    FROM resumo r LEFT JOIN amostra a ON TRUE;
    RETURN base;
END$$

CREATE FUNCTION os_horario_local() RETURNS DATETIME
NOT DETERMINISTIC NO SQL
RETURN COALESCE(CONVERT_TZ(UTC_TIMESTAMP(), '+00:00', 'America/Sao_Paulo'),
                TIMESTAMPADD(HOUR, -3, UTC_TIMESTAMP()))$$
DELIMITER ;

DELIMITER $$
CREATE TRIGGER os_tma_abertura_com_agendamento BEFORE INSERT ON ordens_servico
FOR EACH ROW
BEGIN
    DECLARE abertura DATETIME;
    SET abertura = os_horario_local();
    IF NEW.status_atendimento = 5 THEN
        SET NEW.tma_base_segundos = NULL;
        SET NEW.prazo_previsto = NULL;
    ELSE
        SET NEW.tma_base_segundos = os_tma_base();
        SET NEW.prazo_previsto = TIMESTAMPADD(SECOND, NEW.tma_base_segundos, abertura);
    END IF;
    IF NEW.status_atendimento IN (3,6) THEN
        SET NEW.tma_finalizado_em = abertura;
        SET NEW.tma_segundos = 0;
    ELSEIF NEW.status_atendimento <> 4 THEN
        SET NEW.tma_ciclo_inicio = abertura;
    END IF;
END$$

CREATE TRIGGER os_tma_movimento_com_agendamento BEFORE UPDATE ON ordens_servico
FOR EACH ROW
BEGIN
    DECLARE momento DATETIME;
    DECLARE inicio_ciclo DATETIME;
    DECLARE pausas BIGINT DEFAULT 0;
    IF NOT (OLD.status_atendimento <=> NEW.status_atendimento) THEN
        SET momento = os_horario_local();
        IF OLD.status_atendimento = 5 AND OLD.prazo_previsto IS NULL THEN
            SET NEW.tma_base_segundos = os_tma_base();
            SET NEW.prazo_previsto = TIMESTAMPADD(SECOND, NEW.tma_base_segundos, momento);
        END IF;
        IF OLD.status_atendimento NOT IN (3,4,6) AND NEW.status_atendimento IN (3,4,6) THEN
            SET inicio_ciclo = COALESCE(OLD.tma_ciclo_inicio, OLD.data_inicio, momento);
            UPDATE ordem_servico_bloqueios SET fim = GREATEST(inicio, momento)
            WHERE id_ordem_servico = OLD.id AND ativo = 1;
            SELECT COALESCE(SUM(GREATEST(0, TIMESTAMPDIFF(SECOND, GREATEST(inicio, inicio_ciclo), LEAST(fim, momento)))),0)
            INTO pausas FROM ordem_servico_bloqueios WHERE id_ordem_servico = OLD.id AND fim > inicio_ciclo;
            SET NEW.tma_segundos = COALESCE(OLD.tma_segundos, 0)
                + GREATEST(0, TIMESTAMPDIFF(SECOND, inicio_ciclo, momento) - pausas);
            SET NEW.tma_ciclo_inicio = NULL;
            IF NEW.status_atendimento IN (3,6) THEN
                SET NEW.tma_finalizado_em = momento;
            END IF;
        ELSEIF OLD.status_atendimento IN (3,4,6) AND NEW.status_atendimento NOT IN (3,4,6) THEN
            SET NEW.tma_ciclo_inicio = momento;
        ELSEIF OLD.status_atendimento = 4 AND NEW.status_atendimento IN (3,6) THEN
            SET NEW.tma_finalizado_em = momento;
            SET NEW.tma_segundos = COALESCE(OLD.tma_segundos, 0);
        END IF;
    END IF;
END$$
DELIMITER ;

-- Sincronizacao das ordens de servico com o Google Calendar.
DELIMITER $$
CREATE PROCEDURE enfileirar_os_google(IN evento VARCHAR(1024), IN remover BOOLEAN)
BEGIN
    INSERT INTO agenda_google_pendencias (google_event_id, versao, excluir)
    VALUES (evento, UUID(), remover)
    ON DUPLICATE KEY UPDATE versao = UUID(), excluir = remover,
        tentar_em = CURRENT_TIMESTAMP(6), tentativas = 0;
END$$

CREATE TRIGGER os_google_identificar BEFORE INSERT ON ordens_servico
FOR EACH ROW
SET NEW.google_event_id = CONCAT('sceos', REPLACE(UUID(), '-', ''))$$

CREATE TRIGGER os_google_reabrir BEFORE UPDATE ON ordens_servico
FOR EACH ROW FOLLOWS os_tma_movimento_com_agendamento
BEGIN
    IF OLD.google_event_id IS NOT NULL
       AND (OLD.status_atendimento = 4 OR NOT COALESCE(OLD.prazo_previsto > OLD.data_inicio, FALSE))
       AND NEW.status_atendimento <> 4 AND NEW.prazo_previsto > NEW.data_inicio THEN
        SET NEW.google_event_id = CONCAT('sceos', REPLACE(UUID(), '-', ''));
    END IF;
END$$

CREATE TRIGGER os_google_inserir AFTER INSERT ON ordens_servico
FOR EACH ROW
BEGIN
    IF NEW.status_atendimento <> 4 AND NEW.prazo_previsto > NEW.data_inicio THEN
        CALL enfileirar_os_google(NEW.google_event_id, FALSE);
    END IF;
END$$

CREATE TRIGGER os_google_atualizar AFTER UPDATE ON ordens_servico
FOR EACH ROW
BEGIN
    IF NEW.google_event_id IS NOT NULL AND NEW.status_atendimento <> 4 AND NEW.prazo_previsto > NEW.data_inicio THEN
        IF NOT (OLD.google_event_id <=> NEW.google_event_id)
           OR NOT (OLD.titulo <=> NEW.titulo)
           OR NOT (OLD.data_inicio <=> NEW.data_inicio)
           OR NOT (OLD.prazo_previsto <=> NEW.prazo_previsto)
           OR (NEW.status_atendimento IN (3, 6) AND NOT (OLD.data_fim <=> NEW.data_fim))
           OR (OLD.status_atendimento IN (3, 6)) <> (NEW.status_atendimento IN (3, 6)) THEN
            CALL enfileirar_os_google(NEW.google_event_id, FALSE);
        END IF;
    ELSEIF OLD.google_event_id IS NOT NULL AND OLD.status_atendimento <> 4 AND OLD.prazo_previsto > OLD.data_inicio THEN
        CALL enfileirar_os_google(OLD.google_event_id, TRUE);
    END IF;
END$$

CREATE TRIGGER os_google_excluir AFTER DELETE ON ordens_servico
FOR EACH ROW
BEGIN
    IF OLD.google_event_id IS NOT NULL AND OLD.status_atendimento <> 4 AND OLD.prazo_previsto > OLD.data_inicio THEN
        CALL enfileirar_os_google(OLD.google_event_id, TRUE);
    END IF;
END$$
DELIMITER ;

CREATE TABLE IF NOT EXISTS financeiro_categorias (
    codigo VARCHAR(40) PRIMARY KEY,
    tipo ENUM('PAGAR','RECEBER') NOT NULL,
    nome VARCHAR(100) NOT NULL,
    grupo VARCHAR(40) NOT NULL,
    UNIQUE KEY uk_categoria_tipo_nome (tipo, nome)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS tipos_agendamento (
    nome VARCHAR(100) NOT NULL PRIMARY KEY,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

INSERT IGNORE INTO tipos_agendamento (nome) VALUES
    ('Visita técnica'), ('Compra de material'), ('Entrega'), ('Coleta'),
    ('Reunião'), ('Instalação'), ('Retorno ao cliente');

-- Datas de atendimento das OS sem chamado
DROP TRIGGER IF EXISTS os_datas_abertura;
DROP TRIGGER IF EXISTS os_datas_movimento;
DELIMITER $
CREATE TRIGGER os_datas_abertura BEFORE INSERT ON ordens_servico
FOR EACH ROW PRECEDES os_google_identificar
BEGIN
    DECLARE momento DATETIME;
    IF NEW.id_chamado IS NULL THEN
        SET momento = os_horario_local();
        SET NEW.status_alterado_em = momento;
        IF NEW.status_atendimento IN (1,4) THEN
            SET NEW.data_inicio = NULL, NEW.data_fim = NULL, NEW.tma_ciclo_inicio = NULL;
        ELSEIF NEW.status_atendimento = 5 THEN
            SET NEW.data_fim = NULL, NEW.tma_ciclo_inicio = NULL;
        ELSEIF NEW.status_atendimento = 2 THEN
            SET NEW.data_inicio = COALESCE(NEW.data_inicio,momento), NEW.data_fim = NULL;
            SET NEW.tma_ciclo_inicio = NEW.data_inicio;
        ELSEIF NEW.status_atendimento = 3 THEN
            SET NEW.data_fim = COALESCE(NEW.data_fim,momento);
            SET NEW.data_inicio = COALESCE(NEW.data_inicio,NEW.data_fim);
            SET NEW.tma_finalizado_em = NEW.data_fim;
            SET NEW.tma_segundos = TIMESTAMPDIFF(SECOND,NEW.data_inicio,NEW.data_fim);
        END IF;
    END IF;
END$

CREATE TRIGGER os_datas_movimento BEFORE UPDATE ON ordens_servico
FOR EACH ROW PRECEDES os_google_reabrir
BEGIN
    DECLARE momento DATETIME;
    IF NEW.id_chamado IS NULL AND OLD.status_atendimento <> NEW.status_atendimento THEN
        SET momento = os_horario_local();
        IF NEW.status_atendimento = 2 THEN
            SET NEW.data_inicio = momento, NEW.data_fim = NULL, NEW.tma_ciclo_inicio = momento;
        ELSEIF NEW.status_atendimento = 3 THEN
            IF OLD.status_atendimento <> 2 THEN
                SET NEW.data_inicio = NULL, NEW.tma_segundos = COALESCE(OLD.tma_segundos,0);
            END IF;
            SET NEW.data_fim = momento;
        ELSEIF NEW.status_atendimento IN (1,5) THEN
            SET NEW.data_inicio = NULL, NEW.data_fim = NULL, NEW.tma_ciclo_inicio = NULL;
        END IF;
    END IF;
END$
DELIMITER ;

-- Resumo visível no cliente MySQL e nos logs da primeira inicialização do volume.
SELECT DATABASE() AS banco_inicializado,
       (SELECT COUNT(*) FROM information_schema.tables
         WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE') AS tabelas,
       (SELECT COUNT(*) FROM information_schema.key_column_usage
         WHERE table_schema = DATABASE() AND referenced_table_name = 'produtos'
           AND referenced_column_name = 'codigo') AS referencias_ao_codigo_produto,
       (SELECT COUNT(*) FROM produtos) AS produtos,
       (SELECT COUNT(*) FROM produto_codigos) AS codigos_de_barras,
       (SELECT COUNT(*) FROM servicos) AS servicos;
