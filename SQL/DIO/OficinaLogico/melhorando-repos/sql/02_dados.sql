-- Os mesmos dados fictícios da primeira entrega, inseridos pelo caminho que as regras permitem.
USE oficina_segura;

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


-- Cada OS nasce ABERTA; preços e valor total vêm dos triggers, e as peças dão baixa no estoque.
INSERT INTO ordem_servico (numero, id_veiculo, id_equipe, tipo, data_emissao, data_conclusao) VALUES
    (1, 1, 1, 'REVISAO',  '2025-03-03', '2025-03-05'),
    (2, 3, 2, 'CONSERTO', '2025-03-04', '2025-03-07'),
    (3, 2, 1, 'CONSERTO', '2025-03-05', '2025-03-06'),
    (4, 4, 2, 'CONSERTO', '2025-03-06', '2025-03-12'),
    (5, 5, 1, 'REVISAO',  '2025-03-08', '2025-03-09'),
    (6, 6, 3, 'CONSERTO', '2025-03-10', '2025-03-11'),
    (7, 1, 1, 'CONSERTO', '2025-03-12', '2025-03-14'),
    (8, 3, 2, 'REVISAO',  '2025-03-12', '2025-03-15');

INSERT INTO os_servico (numero_os, codigo_servico, quantidade) VALUES
    (1, 1, 1), (1, 4, 1), (2, 3, 2), (3, 2, 1), (4, 5, 1), (4, 3, 1),
    (5, 1, 1), (6, 3, 1), (7, 4, 1), (8, 1, 1), (8, 4, 1);

INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES
    (1, 1, 1), (1, 2, 4), (2, 5, 1), (3, 3, 1), (4, 4, 1), (5, 1, 1), (5, 2, 4), (6, 6, 2), (8, 1, 1), (8, 2, 6);

-- Avaliação concluída: orçamentos enviados ao cliente (a OS 7 segue em avaliação).
UPDATE ordem_servico SET status = 'AGUARDANDO_AUTORIZACAO' WHERE numero IN (1, 2, 3, 4, 5, 6, 8);

-- Autorizações com o horário em que o cliente respondeu; a OS 5 foi recusada.
UPDATE ordem_servico SET status = 'AUTORIZADA', autorizada_em = '2025-03-03 15:00:00' WHERE numero = 1;
UPDATE ordem_servico SET status = 'AUTORIZADA', autorizada_em = '2025-03-05 11:00:00' WHERE numero = 3;
UPDATE ordem_servico SET status = 'AUTORIZADA', autorizada_em = '2025-03-06 17:30:00' WHERE numero = 4;
UPDATE ordem_servico SET status = 'AUTORIZADA', autorizada_em = '2025-03-10 09:15:00' WHERE numero = 6;
UPDATE ordem_servico SET status = 'AUTORIZADA', autorizada_em = '2025-03-12 10:00:00' WHERE numero = 8;
UPDATE ordem_servico SET status = 'CANCELADA' WHERE numero = 5;

-- Execução pela equipe designada.
UPDATE ordem_servico SET status = 'EM_EXECUCAO' WHERE numero IN (1, 3, 4, 8);
UPDATE os_servico SET executado_por = 1, executado_em = '2025-03-04 10:00:00' WHERE numero_os = 1 AND codigo_servico = 1;
UPDATE os_servico SET executado_por = 2, executado_em = '2025-03-04 14:00:00' WHERE numero_os = 1 AND codigo_servico = 4;
UPDATE os_servico SET executado_por = 2, executado_em = '2025-03-05 16:00:00' WHERE numero_os = 3 AND codigo_servico = 2;
UPDATE os_servico SET executado_por = 1, executado_em = '2025-03-08 15:00:00' WHERE numero_os = 4 AND codigo_servico = 5;
UPDATE os_servico SET executado_por = 3, executado_em = '2025-03-13 09:00:00' WHERE numero_os = 8 AND codigo_servico = 1;
UPDATE os_servico SET executado_por = 1, executado_em = '2025-03-13 11:00:00' WHERE numero_os = 8 AND codigo_servico = 4;
UPDATE ordem_servico SET status = 'CONCLUIDA' WHERE numero IN (1, 3, 8);
