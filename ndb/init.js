db = db.getSiblingDB('sistema_controle_equipamentos_auditoria');

db.createCollection('historico_eventos');
db.createCollection('notificacoes');
db.createCollection('dashboard_resumo');

db.historico_eventos.createIndex({ usuarioChave: 1, tipoRegistroAlterado: 1, dataHora: -1 });
db.historico_eventos.createIndex({ lido: 1, lidoEm: -1, dataHora: -1 });
db.notificacoes.createIndex({ usuarioDestinoId: 1, lida: 1, criadoEm: -1 });
db.notificacoes.createIndex({ usuarioDestinoId: 1, criadoEm: -1 });
db.notificacoes.createIndex({ criadoEm: 1 });
db.dashboard_resumo.createIndex({ ultimaAtualizacao: -1 });
