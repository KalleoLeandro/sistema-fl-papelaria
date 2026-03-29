USE sistema_controle_equipamentos;

INSERT INTO login (nome, login, senha, perfil) VALUES
('Developer User', 'dev', 'dev', 'DEV'),
('Comercial User', 'comercial', 'comercial', 'COMERCIAL'),
('Tecnico User', 'tecnico', 'tecnico', 'ADMIN');

INSERT INTO empresas (
    nome_fantasia, razao_social, cnpj, ie, inscricao, infraestrutura,
    data_inicio, data_fim, endereco, numero, complemento, bairro, cidade, uf, cep,
    telefone, celular, email, contato
) VALUES
('Alpha Tech', 'Alpha Tech Solucoes LTDA', '12.345.678/0001-10', '123456789', '001', 'Rede cabeada, wifi corporativo, firewall e 12 estacoes de trabalho.',
 '2026-01-05 08:00:00', '2027-01-05 18:00:00', 'Rua das Palmeiras', 101, 'Sala 1', 'Centro', 'Sao Paulo', 'SP', '01000-100',
 '(11) 3000-1001', '(11) 99999-1001', 'contato@alphatech.local', 'Mariana Costa'),
('Beta Office', 'Beta Office Comercio LTDA', '23.456.789/0001-21', '223456789', '002', 'ERP, impressoras em rede e backup diario em nuvem.',
 '2026-01-08 08:00:00', '2027-01-08 18:00:00', 'Avenida Central', 202, 'Conjunto 4', 'Jardins', 'Campinas', 'SP', '13000-200',
 '(19) 3000-2002', '(19) 99999-2002', 'suporte@betaoffice.local', 'Carlos Mendes'),
('Gamma Lab', 'Gamma Lab Informatica LTDA', '34.567.891/0001-32', '323456789', '003', 'Laboratorio com servidores, nobreak e monitoramento.',
 '2026-01-10 08:00:00', '2027-01-10 18:00:00', 'Rua do Comercio', 303, 'Bloco B', 'Industrial', 'Sorocaba', 'SP', '18000-300',
 '(15) 3000-3003', '(15) 99999-3003', 'atendimento@gammalab.local', 'Fernanda Lima'),
('Delta Print', 'Delta Print Servicos LTDA', '45.678.912/0001-43', '423456789', '004', 'Parque de impressoras, servidores de impressao e atendimento remoto.',
 '2026-01-12 08:00:00', '2027-01-12 18:00:00', 'Rua Azul', 404, 'Galpao 2', 'Tecnologico', 'Jundiai', 'SP', '13200-400',
 '(11) 3000-4004', '(11) 99999-4004', 'contato@deltaprint.local', 'Roberto Alves'),
('Epsilon Care', 'Epsilon Care Clinica LTDA', '56.789.123/0001-54', '523456789', '005', 'Recepcao, consultorios, impressoras e notebooks administrativos.',
 '2026-01-15 08:00:00', '2027-01-15 18:00:00', 'Rua da Saude', 505, 'Andar 3', 'Centro', 'Santos', 'SP', '11000-500',
 '(13) 3000-5005', '(13) 99999-5005', 'helpdesk@epsiloncare.local', 'Patricia Nunes'),
('Zeta Foods', 'Zeta Foods Distribuicao LTDA', '67.891.234/0001-65', '623456789', '006', 'Escritorio comercial, estoque com coletores e terminais de consulta.',
 '2026-01-18 08:00:00', '2027-01-18 18:00:00', 'Avenida do Porto', 606, 'Modulo 6', 'Logistica', 'Guarulhos', 'SP', '07000-600',
 '(11) 3000-6006', '(11) 99999-6006', 'ti@zetafoods.local', 'Lucas Ribeiro');

INSERT INTO equipamentos (
    nome_maquina, setor, tipo_equipamento, placa_mae, modelo, marca, numero_serie,
    processador, memoria, hd_ssd, fonte, gabinete, id_empresa, observacoes
) VALUES
('ALPHA-WS-01', 'Financeiro', 'Desktop', 'B560M', 'OptiPlex 7010', 'Dell', 'ALP-DESK-001', 'Intel i5', '16GB', '512GB SSD', '500W', 'Mid Tower', 1, 'Estacao principal do financeiro.'),
('BETA-NB-01', 'Comercial', 'Notebook', 'Integrada', 'ThinkPad E14', 'Lenovo', 'BET-NOTE-001', 'Intel i7', '16GB', '512GB SSD', '65W', 'Notebook', 2, 'Notebook utilizado em visitas externas.'),
('GAMMA-SRV-01', 'Infraestrutura', 'Servidor', 'X570 Server', 'PowerEdge T150', 'Dell', 'GAM-SRV-001', 'Xeon E', '32GB', '2TB SSD', '650W', 'Rack 2U', 3, 'Servidor de aplicacoes e backup.'),
('DELTA-IMP-01', 'Operacoes', 'Impressora', 'Mainboard Print', 'LaserJet Pro', 'HP', 'DEL-PRT-001', 'Controladora', '2GB', '32GB Flash', 'Interna', 'Impressora', 4, 'Impressora de alto volume.'),
('EPSILON-WS-01', 'Recepcao', 'Desktop', 'H510M', 'EliteDesk 800', 'HP', 'EPS-DESK-001', 'Intel i5', '8GB', '256GB SSD', '400W', 'Mini Tower', 5, 'Estacao da recepcao principal.'),
('ZETA-NB-01', 'Diretoria', 'Notebook', 'Integrada', 'Aspire 5', 'Acer', 'ZET-NOTE-001', 'Ryzen 7', '16GB', '1TB SSD', '90W', 'Notebook', 6, 'Notebook da diretoria comercial.');

INSERT INTO manutencao (
    id_equipamento, descricao, observacoes, data_inicio, data_fim, tipo_servico,
    valor_servico, valor_orcamento, executores, tipo_atendimento, status_atendimento,
    motivo_cancelamento, deslocamento, valor_deslocamento
) VALUES
(1, 'Troca preventiva de pasta termica e limpeza interna.', 'Equipamento entregue limpo e validado.', '2026-03-10 08:00:00', '2026-03-10 10:30:00', 'Preventiva',
 220.00, 380.00, JSON_ARRAY(JSON_OBJECT('id',1,'nome','Tecnico 1')), 'PRESENCIAL', 3, NULL, 1, 35.00),
(2, 'Upgrade de memoria e revisao de desempenho.', 'Cliente aprovou upgrade para 16GB.', '2026-03-12 09:00:00', '2026-03-12 11:00:00', 'Upgrade',
 310.00, 520.00, JSON_ARRAY(JSON_OBJECT('id',2,'nome','Tecnico 2')), 'PRESENCIAL', 2, NULL, 1, 42.00),
(3, 'Analise de lentidao no servidor principal.', 'Aguardando aprovacao do cliente para substituicao de disco.', '2026-03-14 13:00:00', '2026-03-14 16:00:00', 'Corretiva',
 450.00, 980.00, JSON_ARRAY(JSON_OBJECT('id',3,'nome','Tecnico 3')), 'REMOTO', 1, NULL, 0, 0.00),
(4, 'Calibracao e limpeza de impressora departamental.', 'Necessario monitorar desgaste do fusor.', '2026-03-16 10:00:00', '2026-03-16 11:30:00', 'Inspecao',
 180.00, 280.00, JSON_ARRAY(JSON_OBJECT('id',4,'nome','Tecnico 4')), 'PRESENCIAL', 4, 'Cliente cancelou visita complementar.', 1, 25.00);

INSERT INTO atendimentos (
    id_empresa, descricao, observacoes, data_inicio, data_fim, solicitante, executores,
    valor_servico, valor_orcamento, tipo_atendimento, status_atendimento, motivo_cancelamento,
    deslocamento, valor_deslocamento
) VALUES
(1, 'Suporte para falha de impressao no setor financeiro.', 'Usuario relatou fila travada na rede.', '2026-03-18 09:00:00', '2026-03-18 10:30:00',
 'Mariana Costa', JSON_ARRAY(JSON_OBJECT('id',1,'nome','Executor 1')), 180.00, 420.00, 'Suporte', 3, NULL, 0, 0.00),
(2, 'Configuracao de notebook para equipe comercial.', 'Solicitada instalacao do ambiente padrao.', '2026-03-19 14:00:00', '2026-03-19 16:00:00',
 'Carlos Mendes', JSON_ARRAY(JSON_OBJECT('id',2,'nome','Executor 2')), 260.00, 560.00, 'Visita tecnica', 2, NULL, 1, 30.00),
(5, 'Treinamento operacional da recepcao.', 'Equipe pediu material complementar.', '2026-03-20 10:00:00', '2026-03-20 12:00:00',
 'Patricia Nunes', JSON_ARRAY(JSON_OBJECT('id',3,'nome','Executor 3')), 300.00, 700.00, 'Treinamento', 1, NULL, 1, 45.00);

INSERT INTO avulsos (
    nome_cliente, razao_social, data_inicio, data_fim, tipo_pessoa, cpf_cnpj, ie,
    executores, descricao, observacoes, valor_servico, valor_orcamento, endereco, numero,
    complemento, bairro, cidade, uf, cep, telefone, celular, email, contato,
    tipo_atendimento, status_atendimento, motivo_cancelamento, deslocamento,
    valor_deslocamento, total
) VALUES
('Cliente Avulso A', NULL, '2026-03-21 08:30:00', '2026-03-21 11:00:00', 'f', '123.456.789-10', NULL,
 JSON_ARRAY(JSON_OBJECT('id',1,'nome','Executor 1')), 'Diagnostico e formatacao de notebook pessoal.',
 'Cliente pediu backup antes da formatacao.', 190.00, 360.00, 'Rua do Cliente', 10, 'Casa', 'Centro', 'Sao Paulo', 'SP', '04000-010',
 '(11) 4000-1000', '(11) 98888-1000', 'cliente.a@teste.local', 'Andre Silva', 'Consultoria', 2, NULL, 1, 20.00, 210.00),
('Cliente Avulso B', 'Cliente Avulso B LTDA', '2026-03-22 09:00:00', '2026-03-22 12:00:00', 'j', '45.987.654/0001-11', 'ISENTO',
 JSON_ARRAY(JSON_OBJECT('id',2,'nome','Executor 2')), 'Instalacao de impressora e configuracao em rede.',
 'Retorno previsto para validacao final.', 240.00, 480.00, 'Avenida Norte', 220, 'Sala 5', 'Jardim', 'Osasco', 'SP', '06000-220',
 '(11) 4000-2000', '(11) 97777-2000', 'cliente.b@teste.local', 'Bianca Souza', 'Instalacao', 1, NULL, 1, 35.00, 275.00);

INSERT INTO agendamentos (titulo, tipo_tarefa, data_agendamento, detalhes, concluido) VALUES
('Visita Alpha Tech', 'Visita tecnica', '2026-04-01 09:00:00', 'Visita para revisar equipamentos do financeiro.', FALSE),
('Entrega Beta Office', 'Entrega', '2026-04-02 11:00:00', 'Entrega de notebook configurado para equipe comercial.', TRUE),
('Reuniao Gamma Lab', 'Reuniao', '2026-04-03 14:00:00', 'Reuniao para alinhamento do cronograma de infraestrutura.', FALSE),
('Compra de materiais', 'Compra de material', '2026-04-04 10:00:00', 'Compra de SSDs, memoria e toners.', TRUE),
('Retorno Epsilon Care', 'Retorno ao cliente', '2026-04-05 16:00:00', 'Contato para validar treinamento realizado.', FALSE),
('Instalacao Delta Print', 'Instalacao', '2026-04-06 08:30:00', 'Instalacao complementar de impressora em rede.', FALSE);

INSERT INTO historico_alteracoes (tabela, nome_usuario, tipo_alteracao, data_alteracao, id_tabela) VALUES
('empresas', 'admin', 'CADASTRO', '2026-03-01 08:00:00', 1),
('equipamentos', 'dev', 'ATUALIZACAO', '2026-03-02 09:00:00', 2),
('manutencao', 'comercial', 'CONSULTA', '2026-03-03 10:00:00', 3),
('atendimentos', 'admin', 'ATUALIZACAO', '2026-03-04 11:00:00', 2),
('avulsos', 'dev', 'CADASTRO', '2026-03-05 12:00:00', 1);

INSERT INTO produtos (
    codigo, nome, descricao, unidade_medida, valor_custo, valor_venda,
    estoque_atual, estoque_minimo, ativo
) VALUES
('PRD-0001', 'SSD 512GB', 'SSD SATA para upgrades e substituicoes.', 'UN', 180.00, 320.00, 12.000, 2.000, TRUE),
('PRD-0002', 'Memoria DDR4 8GB', 'Modulo de memoria para desktops e notebooks.', 'UN', 95.00, 180.00, 18.000, 4.000, TRUE),
('PRD-0003', 'Fonte 500W', 'Fonte certificada para desktops corporativos.', 'UN', 150.00, 260.00, 7.000, 2.000, TRUE),
('PRD-0004', 'Kit Teclado e Mouse', 'Perifericos para reposicao rapida.', 'KIT', 45.00, 89.90, 25.000, 5.000, TRUE),
('PRD-0005', 'Toner Impressora Laser', 'Suprimento para impressoras HP e similares.', 'UN', 120.00, 210.00, 14.000, 3.000, TRUE),
('PRD-0006', 'Cabo de Rede Cat6', 'Cabo para instalacoes e manutencoes de rede.', 'CX', 210.00, 380.00, 6.000, 1.000, TRUE);

INSERT INTO servicos (
    codigo, nome, descricao, valor_padrao, ativo
) VALUES
('SRV-0001', 'Formatacao e backup', 'Formatacao com backup e restauracao basica.', 250.00, TRUE),
('SRV-0002', 'Instalacao em rede', 'Instalacao e configuracao de equipamento na rede.', 180.00, TRUE),
('SRV-0003', 'Visita tecnica', 'Atendimento presencial com diagnostico no local.', 320.00, TRUE),
('SRV-0004', 'Treinamento operacional', 'Treinamento para usuarios finais e equipes.', 450.00, TRUE),
('SRV-0005', 'Diagnostico de servidor', 'Analise de desempenho, disco e logs.', 590.00, TRUE),
('SRV-0006', 'Limpeza preventiva', 'Limpeza fisica e revisao de componentes.', 160.00, TRUE);

INSERT INTO orcamentos (
    codigo, origem_tipo, id_atendimento, id_manutencao, id_avulso,
    cliente_nome, cliente_documento, status, validade_em, aprovado_em,
    desconto_financeiro, acrescimo_financeiro, subtotal, total_desconto,
    total_acrescimo, total_geral, observacoes
) VALUES
('ORC-000001', 'ATENDIMENTO', 1, NULL, NULL, 'Alpha Tech', '12.345.678/0001-10', 'EM_ANALISE', '2026-04-30', NULL, 20.00, 0.00, 500.00, 20.00, 0.00, 480.00, 'Orcamento vinculado ao atendimento Alpha Tech.'),
('ORC-000002', 'MANUTENCAO', NULL, 2, NULL, 'Beta Office', '23.456.789/0001-21', 'APROVADO', '2026-05-05', '2026-03-25 10:00:00', 30.00, 15.00, 780.00, 30.00, 15.00, 765.00, 'Orcamento aprovado vinculado a manutencao do notebook comercial.'),
('ORC-000003', 'AVULSO', NULL, NULL, 1, 'Cliente Avulso A', '123.456.789-10', 'EM_ANALISE', '2026-05-10', NULL, 10.00, 0.00, 460.00, 10.00, 0.00, 450.00, 'Orcamento vinculado a atendimento avulso.'),
('PDV-000001', 'PDV', NULL, NULL, NULL, 'Consumidor final', NULL, 'EM_ANALISE', '2026-05-15', NULL, 0.00, 0.00, 499.90, 0.00, 0.00, 499.90, 'PDV em aberto para validacao do caixa.'),
('PDV-000002', 'PDV', NULL, NULL, NULL, 'Cliente PDV Aprovado', '111.222.333-44', 'APROVADO', '2026-05-20', '2026-03-26 15:30:00', 0.00, 0.00, 820.00, 0.00, 0.00, 820.00, 'PDV finalizado para consulta da tela de vendas.');

INSERT INTO orcamento_itens (
    id_orcamento, tipo_item, id_produto, id_servico, descricao, quantidade,
    valor_unitario, percentual_desconto, valor_desconto, valor_total, ordem
) VALUES
(1, 'PRODUTO', 1, NULL, 'SSD 512GB', 1.000, 320.00, 0.00, 0.00, 320.00, 1),
(1, 'SERVICO', NULL, 2, 'Instalacao em rede', 1.000, 180.00, 11.11, 20.00, 160.00, 2),
(2, 'PRODUTO', 2, NULL, 'Memoria DDR4 8GB', 2.000, 180.00, 0.00, 0.00, 360.00, 1),
(2, 'PRODUTO', 1, NULL, 'SSD 512GB', 1.000, 320.00, 0.00, 0.00, 320.00, 2),
(2, 'SERVICO', NULL, 3, 'Visita tecnica', 1.000, 115.00, 0.00, 0.00, 115.00, 3),
(3, 'SERVICO', NULL, 1, 'Formatacao e backup', 1.000, 250.00, 0.00, 0.00, 250.00, 1),
(3, 'PRODUTO', 4, NULL, 'Kit Teclado e Mouse', 1.000, 89.90, 0.00, 0.00, 89.90, 2),
(3, 'SERVICO', NULL, 2, 'Instalacao em rede', 1.000, 120.10, 0.00, 0.00, 120.10, 3),
(4, 'PRODUTO', 5, NULL, 'Toner Impressora Laser', 1.000, 210.00, 0.00, 0.00, 210.00, 1),
(4, 'SERVICO', NULL, 2, 'Instalacao em rede', 1.000, 180.00, 0.00, 0.00, 180.00, 2),
(4, 'PRODUTO', 4, NULL, 'Kit Teclado e Mouse', 1.000, 89.90, 0.00, 0.00, 89.90, 3),
(4, 'SERVICO', NULL, 6, 'Limpeza preventiva', 1.000, 20.00, 0.00, 0.00, 20.00, 4),
(5, 'PRODUTO', 3, NULL, 'Fonte 500W', 1.000, 260.00, 0.00, 0.00, 260.00, 1),
(5, 'PRODUTO', 2, NULL, 'Memoria DDR4 8GB', 1.000, 180.00, 0.00, 0.00, 180.00, 2),
(5, 'SERVICO', NULL, 3, 'Visita tecnica', 1.000, 320.00, 0.00, 0.00, 320.00, 3),
(5, 'SERVICO', NULL, 6, 'Limpeza preventiva', 1.000, 60.00, 0.00, 0.00, 60.00, 4);

INSERT INTO vendas (
    codigo, id_orcamento, origem_tipo, cliente_nome, cliente_documento, status,
    data_venda, forma_pagamento, quantidade_parcelas, subtotal, total_desconto,
    total_acrescimo, total_geral, observacoes
) VALUES
('VEN-000001', 2, 'MANUTENCAO', 'Beta Office', '23.456.789/0001-21', 'ABERTA', '2026-03-25 10:30:00', 'BOLETO', 2, 780.00, 30.00, 15.00, 765.00, 'Venda gerada a partir do orcamento de manutencao.'),
('VEN-000002', 5, 'PDV', 'Cliente PDV Aprovado', '111.222.333-44', 'ABERTA', '2026-03-26 15:35:00', 'PIX', 1, 820.00, 0.00, 0.00, 820.00, 'Venda direta PDV aprovada.');

INSERT INTO venda_itens (
    id_venda, tipo_item, id_produto, id_servico, descricao, quantidade,
    valor_unitario, percentual_desconto, valor_desconto, valor_total
) VALUES
(1, 'PRODUTO', 2, NULL, 'Memoria DDR4 8GB', 2.000, 180.00, 0.00, 0.00, 360.00),
(1, 'PRODUTO', 1, NULL, 'SSD 512GB', 1.000, 320.00, 0.00, 0.00, 320.00),
(1, 'SERVICO', NULL, 3, 'Visita tecnica', 1.000, 115.00, 0.00, 0.00, 115.00),
(2, 'PRODUTO', 3, NULL, 'Fonte 500W', 1.000, 260.00, 0.00, 0.00, 260.00),
(2, 'PRODUTO', 2, NULL, 'Memoria DDR4 8GB', 1.000, 180.00, 0.00, 0.00, 180.00),
(2, 'SERVICO', NULL, 3, 'Visita tecnica', 1.000, 320.00, 0.00, 0.00, 320.00),
(2, 'SERVICO', NULL, 6, 'Limpeza preventiva', 1.000, 60.00, 0.00, 0.00, 60.00);

INSERT INTO parcelas (
    id_venda, numero_parcela, data_vencimento, status, valor_previsto, valor_pago,
    saldo_aberto, data_ultimo_pagamento, observacoes
) VALUES
(1, 1, '2026-04-25', 'PARCIAL', 382.50, 150.00, 232.50, '2026-03-28 10:00:00', 'Primeira parcela parcialmente paga.'),
(1, 2, '2026-05-25', 'ABERTA', 382.50, 0.00, 382.50, NULL, 'Segunda parcela em aberto.'),
(2, 1, '2026-03-26', 'PAGA', 820.00, 820.00, 0.00, '2026-03-26 15:40:00', 'Pagamento integral no PDV.');

INSERT INTO pagamentos (
    codigo, id_parcela, data_pagamento, forma_pagamento, valor_pago, observacoes
) VALUES
('PAG-000001', 1, '2026-03-28 10:00:00', 'BOLETO', 150.00, 'Pagamento parcial de teste.'),
('PAG-000002', 3, '2026-03-26 15:40:00', 'PIX', 820.00, 'Pagamento integral do PDV.');

INSERT INTO outbox_eventos (
    aggregate_type, aggregate_id, event_type, payload, status, tentativas,
    disponivel_em, processado_em, erro
) VALUES
('ORCAMENTO', 1, 'ORCAMENTO_ATUALIZADO', JSON_OBJECT('orcamentoId', 1, 'codigo', 'ORC-000001', 'origemTipo', 'ATENDIMENTO', 'status', 'EM_ANALISE', 'totalGeral', 480.00), 'PROCESSADO', 1, '2026-03-18 10:40:00', '2026-03-18 10:41:00', NULL),
('ORCAMENTO', 2, 'ORCAMENTO_APROVADO', JSON_OBJECT('orcamentoId', 2, 'codigo', 'ORC-000002', 'origemTipo', 'MANUTENCAO', 'status', 'APROVADO', 'totalGeral', 765.00), 'PROCESSADO', 1, '2026-03-25 10:31:00', '2026-03-25 10:32:00', NULL),
('ORCAMENTO', 4, 'ORCAMENTO_ATUALIZADO', JSON_OBJECT('orcamentoId', 4, 'codigo', 'PDV-000001', 'origemTipo', 'PDV', 'status', 'EM_ANALISE', 'totalGeral', 499.90), 'PENDENTE', 0, '2026-03-29 09:00:00', NULL, NULL),
('VENDA', 1, 'VENDA_GERADA', JSON_OBJECT('vendaId', 1, 'codigo', 'VEN-000001', 'orcamentoId', 2, 'origemTipo', 'MANUTENCAO', 'totalGeral', 765.00), 'PROCESSADO', 1, '2026-03-25 10:33:00', '2026-03-25 10:34:00', NULL),
('VENDA', 2, 'VENDA_GERADA', JSON_OBJECT('vendaId', 2, 'codigo', 'VEN-000002', 'orcamentoId', 5, 'origemTipo', 'PDV', 'totalGeral', 820.00), 'PROCESSADO', 1, '2026-03-26 15:41:00', '2026-03-26 15:42:00', NULL),
('PAGAMENTO', 1, 'PAGAMENTO_REGISTRADO', JSON_OBJECT('pagamentoId', 1, 'parcelaId', 1, 'codigo', 'PAG-000001', 'formaPagamento', 'BOLETO', 'valorPago', 150.00), 'PROCESSADO', 1, '2026-03-28 10:01:00', '2026-03-28 10:02:00', NULL),
('PAGAMENTO', 2, 'PAGAMENTO_REGISTRADO', JSON_OBJECT('pagamentoId', 2, 'parcelaId', 3, 'codigo', 'PAG-000002', 'formaPagamento', 'PIX', 'valorPago', 820.00), 'PROCESSADO', 1, '2026-03-26 15:41:30', '2026-03-26 15:42:00', NULL);
