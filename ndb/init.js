db = db.getSiblingDB('sistema_controle_equipamentos_auditoria');

db.createCollection('historico_eventos');
db.createCollection('notificacoes');
db.createCollection('dashboard_resumo');
db.createCollection('documentos_gerados');

db.historico_eventos.createIndex({ aggregateType: 1, aggregateId: 1, processadoEm: -1 });
db.notificacoes.createIndex({ status: 1, criadoEm: -1 });
db.dashboard_resumo.createIndex({ ultimaAtualizacao: -1 });
db.documentos_gerados.createIndex({ referenciaId: 1, tipo: 1, criadoEm: -1 });
