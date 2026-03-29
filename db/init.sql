CREATE DATABASE IF NOT EXISTS sistema_controle_equipamentos;
USE sistema_controle_equipamentos;

CREATE TABLE empresas (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome_fantasia VARCHAR(100) NOT NULL,
    razao_social VARCHAR(100) NOT NULL,
    cnpj VARCHAR(20),
    ie varchar(20),
    inscricao VARCHAR(10),
    infraestrutura TEXT,
    data_inicio DATETIME null,
    data_fim DATETIME null,    
    endereco varchar(100),
    numero int,
    complemento varchar(50),
    bairro varchar(100),
    cidade varchar(100),
    uf varchar(2),
    cep varchar(15),    
    telefone varchar(20),
    celular varchar(20),
    email varchar(64),
    contato varchar(100)
);

create table equipamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome_maquina varchar(50) not null,
    setor varchar(50) not null,
    tipo_equipamento varchar(20) not null,
    placa_mae varchar(50),
    modelo varchar(50),
    marca varchar(50),
    numero_serie varchar(50),
    processador varchar(50),
    memoria varchar(50),    
    hd_ssd varchar(50),    
    fonte varchar(50),
    gabinete varchar(50),
    id_empresa int not null,
    observacoes text
);

alter table equipamentos add foreign key (id_empresa) references empresas(id);

CREATE TABLE manutencao (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_equipamento int not null,   
    descricao TEXT NOT NULL,
    observacoes TEXT,
    data_inicio DATETIME not null,
    data_fim DATETIME not null,
    tipo_servico varchar(50) not null,
    valor_servico decimal(10,2) not null,
    valor_orcamento decimal(10,2),
    executores text,
    tipo_atendimento varchar(20),
    status_atendimento int default 1,
    motivo_cancelamento text,
    deslocamento int,
    valor_deslocamento decimal(10,2)
);

ALTER TABLE manutencao 
ADD CONSTRAINT fk_historico_manutencao_equipamento
FOREIGN KEY (id_equipamento) REFERENCES equipamentos(id)
ON DELETE CASCADE;


CREATE TABLE atendimentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_empresa int not null,   
    descricao TEXT NOT NULL,
    observacoes TEXT,
    data_inicio DATETIME not null,
    data_fim DATETIME not null,
    solicitante varchar(50) not null,    
    executores text,
    valor_servico decimal(10,2),
    valor_orcamento decimal(10,2),
    tipo_atendimento varchar(20),
    status_atendimento int default 1,
    motivo_cancelamento text,
    deslocamento int,
    valor_deslocamento decimal(10,2)
);

alter table atendimentos add foreign key (id_empresa) references empresas(id);

CREATE TABLE avulsos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome_cliente varchar(100) not null,
    razao_social varchar(100) not null,
    data_inicio DATETIME null,
    data_fim DATETIME null,
    tipo_pessoa char not null,
    cpf_cnpj varchar(20) not null,
    ie varchar(20),
    executores text not null,
    descricao TEXT not null,
    observacoes TEXT,
    valor_servico decimal(10,2),
    valor_orcamento decimal(10,2),
    endereco varchar(100),
    numero int,
    complemento varchar(50),
    bairro varchar(100),
    cidade varchar(100),
    uf varchar(2),
    cep varchar(15),
    telefone varchar(20),
    celular varchar(20),
    email varchar(64),
    contato varchar(100),
    tipo_atendimento varchar(20),
    status_atendimento int default 1,
    motivo_cancelamento text,
    deslocamento int,
    valor_deslocamento decimal(10,2),
    total decimal(10,2)
);

CREATE TABLE login (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome varchar(100) not null,
    login varchar(64) unique not null,
    senha varchar(64) not null,
    perfil varchar(20) not null
);

create table historico_alteracoes(
    id INT PRIMARY KEY AUTO_INCREMENT,
    tabela varchar(50) not null,
    nome_usuario varchar(100) not null,
    tipo_alteracao varchar(50) not null,
    data_alteracao DATETIME not null,
    id_tabela int not null
);


