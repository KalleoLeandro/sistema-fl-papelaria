/*
    Adiciona autoria de criacao para os principais registros do sistema.
    Essas colunas permitem notificar o criador quando outro usuario alterar o registro.
*/

ALTER TABLE empresas ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE equipamentos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE manutencao ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE atendimentos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE avulsos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE agendamentos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE produtos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE servicos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE orcamentos ADD COLUMN id_usuario_criacao INT NULL;
ALTER TABLE vendas ADD COLUMN id_usuario_criacao INT NULL;

CREATE INDEX idx_empresas_usuario_criacao ON empresas(id_usuario_criacao);
CREATE INDEX idx_equipamentos_usuario_criacao ON equipamentos(id_usuario_criacao);
CREATE INDEX idx_manutencao_usuario_criacao ON manutencao(id_usuario_criacao);
CREATE INDEX idx_atendimentos_usuario_criacao ON atendimentos(id_usuario_criacao);
CREATE INDEX idx_avulsos_usuario_criacao ON avulsos(id_usuario_criacao);
CREATE INDEX idx_agendamentos_usuario_criacao ON agendamentos(id_usuario_criacao);
CREATE INDEX idx_produtos_usuario_criacao ON produtos(id_usuario_criacao);
CREATE INDEX idx_servicos_usuario_criacao ON servicos(id_usuario_criacao);
CREATE INDEX idx_orcamentos_usuario_criacao ON orcamentos(id_usuario_criacao);
CREATE INDEX idx_vendas_usuario_criacao ON vendas(id_usuario_criacao);
