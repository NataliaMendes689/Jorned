-- Dados fictícios para testar o esquema: nomes, documentos, placas e marcas são inventados.
USE oficina;

INSERT INTO cliente (id_cliente, nome, tipo, documento, telefone, endereco) VALUES
    (1, 'Ana Lima',                  'PF', '52998224725',    '(15) 99999-0001', 'Rua das Acácias, 10 - Sorocaba/SP'),
    (2, 'Bruno Reis',                'PF', '16180339805',    '(15) 99999-0002', 'Rua dos Ipês, 22 - Votorantim/SP'),
    (3, 'Transportes Exemplo Ltda',  'PJ', '11222333000181', '(15) 3333-0003',  'Av. Industrial, 500 - Sorocaba/SP'),
    (4, 'Carla Nunes',               'PF', '39053344705',    '(15) 99999-0004', 'Rua Projetada, 7 - Itu/SP'),
    (5, 'Padaria Horizonte Ltda',    'PJ', '45099748000121', '(15) 3333-0005',  'Praça Central, 1 - Salto/SP'),
    (6, 'Diego Prado',               'PF', '71428793860',    '(15) 99999-0006', 'Rua Alta, 90 - Sorocaba/SP');

INSERT INTO veiculo (id_veiculo, id_cliente, placa, marca, modelo, ano) VALUES
    (1, 1, 'ABC1D23', 'Solara',  'Hatch 1.0',   2021),
    (2, 2, 'BRA2E19', 'Vértice', 'Sedan 1.6',   2015),
    (3, 3, 'XYZ9876', 'Atlas',   'Furgão 2.2',  2018),
    (4, 3, 'QWE4R56', 'Atlas',   'Van 2.3',     2020),
    (5, 4, 'JKL3456', 'Brisa',   'Compacto 1.4', 2012),
    (6, 5, 'MNO7P89', 'Solara',  'Utilitário 1.4', 2019),
    (7, 6, 'DEF5678', 'Vértice', 'Hatch 1.0',   2022);

INSERT INTO mecanico (codigo, nome, endereco, especialidade) VALUES
    (1, 'Carlos Souza',   'Rua A, 1 - Sorocaba/SP',   'Motor'),
    (2, 'Beatriz Alves',  'Rua B, 2 - Votorantim/SP', 'Freios e suspensão'),
    (3, 'Diego Ramos',    'Rua C, 3 - Sorocaba/SP',   'Elétrica'),
    (4, 'Elisa Moura',    'Rua D, 4 - Itu/SP',        'Injeção eletrônica'),
    (5, 'Fábio Teixeira', 'Rua E, 5 - Salto/SP',      'Funilaria');

INSERT INTO equipe (id_equipe, nome) VALUES (1, 'Equipe Leves'), (2, 'Equipe Utilitários'), (3, 'Equipe Elétrica');
INSERT INTO equipe_mecanico (id_equipe, codigo_mecanico) VALUES (1, 1), (1, 2), (1, 4), (2, 1), (2, 3), (3, 3), (3, 5);

INSERT INTO servico_referencia (codigo, descricao, valor_mao_obra) VALUES
    (1, 'Revisão periódica',           250.00),
    (2, 'Troca de pastilhas de freio', 120.00),
    (3, 'Diagnóstico elétrico',        180.00),
    (4, 'Alinhamento e balanceamento',  90.00),
    (5, 'Troca de embreagem',          400.00);

INSERT INTO peca (codigo, descricao, valor, estoque) VALUES
    (1, 'Filtro de óleo',      45.00, 20),
    (2, 'Óleo 5W30 (litro)',   52.00, 40),
    (3, 'Jogo de pastilhas',  210.00,  6),
    (4, 'Kit de embreagem',   890.00,  2),
    (5, 'Bateria 60Ah',       520.00,  3),
    (6, 'Lâmpada de farol',    35.00,  4);

-- O valor da OS é mão de obra + peças, calculado a partir dos itens abaixo.
INSERT INTO ordem_servico (numero, id_veiculo, id_equipe, tipo, data_emissao, data_conclusao, valor, status, autorizada_em) VALUES
    (1, 1, 1, 'REVISAO',  '2025-03-03', '2025-03-05',  593.00, 'CONCLUIDA',              '2025-03-03 15:00:00'),
    (2, 3, 2, 'CONSERTO', '2025-03-04', '2025-03-07',  880.00, 'AGUARDANDO_AUTORIZACAO', NULL),
    (3, 2, 1, 'CONSERTO', '2025-03-05', '2025-03-06',  330.00, 'CONCLUIDA',              '2025-03-05 11:00:00'),
    (4, 4, 2, 'CONSERTO', '2025-03-06', '2025-03-12', 1470.00, 'EM_EXECUCAO',            '2025-03-06 17:30:00'),
    (5, 5, 1, 'REVISAO',  '2025-03-08', '2025-03-09',  503.00, 'CANCELADA',              NULL),
    (6, 6, 3, 'CONSERTO', '2025-03-10', '2025-03-11',  250.00, 'AUTORIZADA',             '2025-03-10 09:15:00'),
    (7, 1, 1, 'CONSERTO', '2025-03-12', '2025-03-14',   90.00, 'ABERTA',                 NULL),
    (8, 3, 2, 'REVISAO',  '2025-03-12', '2025-03-15',  697.00, 'CONCLUIDA',              '2025-03-12 10:00:00');

INSERT INTO os_servico (numero_os, codigo_servico, quantidade, valor_unitario, executado_por, executado_em) VALUES
    (1, 1, 1, 250.00, 1,    '2025-03-04 10:00:00'),
    (1, 4, 1,  90.00, 2,    '2025-03-04 14:00:00'),
    (2, 3, 2, 180.00, NULL, NULL),
    (3, 2, 1, 120.00, 2,    '2025-03-05 16:00:00'),
    (4, 5, 1, 400.00, 1,    '2025-03-08 15:00:00'),
    (4, 3, 1, 180.00, NULL, NULL),
    (5, 1, 1, 250.00, NULL, NULL),
    (6, 3, 1, 180.00, NULL, NULL),
    (7, 4, 1,  90.00, NULL, NULL),
    (8, 1, 1, 250.00, 3,    '2025-03-13 09:00:00'),
    (8, 4, 1,  90.00, 1,    '2025-03-13 11:00:00');

INSERT INTO os_peca (numero_os, codigo_peca, quantidade, valor_unitario) VALUES
    (1, 1, 1,  45.00),
    (1, 2, 4,  52.00),
    (2, 5, 1, 520.00),
    (3, 3, 1, 210.00),
    (4, 4, 1, 890.00),
    (5, 1, 1,  45.00),
    (5, 2, 4,  52.00),
    (6, 6, 2,  35.00),
    (8, 1, 1,  45.00),
    (8, 2, 6,  52.00);
