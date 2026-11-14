db = db.getSiblingDB('sistema_controle_equipamentos_auditoria');

db.createCollection('historico_eventos');
db.createCollection('notificacoes');
db.createCollection('dashboard_resumo');
db.createCollection('imagens');

db.historico_eventos.createIndex({ usuarioChave: 1, tipoRegistroAlterado: 1, dataHora: -1 });
db.historico_eventos.createIndex({ lido: 1, lidoEm: -1, dataHora: -1 });
db.notificacoes.createIndex({ usuarioDestinoId: 1, lida: 1, criadoEm: -1 });
db.notificacoes.createIndex({ usuarioDestinoId: 1, criadoEm: -1 });
db.notificacoes.createIndex({ criadoEm: 1 });
db.dashboard_resumo.createIndex({ ultimaAtualizacao: -1 });
db.imagens.createIndex(
  { entityType: 1, entityId: 1, categoria: 1, principal: -1, criadoEm: 1 },
  { name: 'idx_imagens_entidade_categoria' }
);
db.imagens.createIndex(
  { criadoEm: 1 },
  { name: 'idx_imagens_criado_em' }
);
