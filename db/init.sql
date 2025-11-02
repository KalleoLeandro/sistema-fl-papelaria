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
    id_equipamento INT NOT NULL,
    descricao TEXT NOT NULL,
    data_criacao DATETIME DEFAULT CURRENT_TIMESTAMP,
    tipo_servico int not null,
    usuario_chave int
);

alter table historico_manutencao add foreign key (id_equipamento) references equipamentos(id);

CREATE table historico_observacoes_empresa(

    id int PRIMARY key AUTO_INCREMENT,
    descricao text not null,
    data_criacao DATETIME DEFAULT CURRENT_TIMESTAMP,
    usuario_chave int,
    id_empresa int not null
);

alter table historico_observacoes_empresa add foreign key (id_empresa) references empresas(id);

CREATE table historico_observacoes_equipamento(

    id int PRIMARY key AUTO_INCREMENT,
    descricao text not null,
    data_criacao DATETIME DEFAULT CURRENT_TIMESTAMP,
    usuario_chave int not null,
    id_equipamento int not null
);

alter table historico_observacoes_equipamento add foreign key (id_equipamento) references equipamentos(id);

