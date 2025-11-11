CREATE DATABASE IF NOT EXISTS sistema_controle_equipamentos;
USE sistema_controle_equipamentos;

CREATE TABLE empresas (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome VARCHAR(100) NOT NULL,
    cnpj VARCHAR(20),
    inscricao VARCHAR(10),
    infraestrutura TEXT    
);

create table equipamentos (
    id INT PRIMARY KEY AUTO_INCREMENT,
    nome_maquina varchar(50) not null,
    setor varchar(50) not null,
    placa_mae varchar(50) not null,
    processador varchar(50) not null,
    memoria varchar(50) not null,    
    hd_ssd varchar(50) not null,    
    fonte varchar(50) not null,
    gabinete varchar(50),
    id_empresa int not null
);

alter table equipamentos add foreign key (id_empresa) references empresas(id);

CREATE TABLE historico_manutencao (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_equipamento int not null,   
    descricao TEXT NOT NULL,
    data_inicio DATETIME,
    data_fim DATETIME,
    tipo_servico varchar(50) not null,
    usuario_chave int
);

ALTER TABLE historico_manutencao 
ADD CONSTRAINT fk_historico_manutencao_equipamento
FOREIGN KEY (id_equipamento) REFERENCES equipamentos(id)
ON DELETE CASCADE;


CREATE TABLE historico_atendimento (
    id INT PRIMARY KEY AUTO_INCREMENT,
    id_empresa int not null,   
    descricao TEXT NOT NULL,
    data_inicio DATETIME,
    data_fim DATETIME,
    solicitante varchar(50) not null,
    executor varchar(50) not null,
    usuario_chave int
);

alter table historico_atendimento add foreign key (id_empresa) references empresas(id);


