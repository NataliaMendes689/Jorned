-- Dados sintéticos.
SET search_path TO oficina;

INSERT INTO cliente (nome, documento, telefone, endereco) VALUES
    ('Ana Lima',            '52998224725',    '(15) 99999-0001', 'Rua das Acácias, 10 - Sorocaba/SP'),
    ('Transportes Exemplo', '11222333000181', '(15) 3333-0002',  'Av. Industrial, 500 - Sorocaba/SP');

INSERT INTO veiculo (id_cliente, placa, marca, modelo, ano) VALUES
    (1, 'ABC1D23', 'Fiat',       'Argo',    2021),
    (2, 'XYZ9876', 'Mercedes',   'Sprinter', 2018);

INSERT INTO mecanico (nome, endereco, especialidade) VALUES
    ('Carlos Souza', 'Rua A, 1 - Sorocaba/SP', 'Motor'),
    ('Beatriz Alves', 'Rua B, 2 - Votorantim/SP', 'Freios e suspensão'),
    ('Diego Ramos',  'Rua C, 3 - Sorocaba/SP', 'Elétrica');

INSERT INTO equipe (nome) VALUES ('Equipe Leves'), ('Equipe Utilitários');
INSERT INTO equipe_mecanico VALUES (1, 1), (1, 2), (2, 3), (2, 1);

INSERT INTO servico_referencia (descricao, valor_mao_obra) VALUES
    ('Revisão periódica 20.000 km', 250.00),
    ('Troca de pastilhas de freio',  120.00),
    ('Diagnóstico elétrico',         180.00);

INSERT INTO peca (descricao, valor) VALUES
    ('Filtro de óleo',         45.00),
    ('Óleo 5W30 (litro)',      52.00),
    ('Jogo de pastilhas',     210.00);

-- OS 1: revisão do Argo, já concluída.
INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_emissao, data_conclusao)
    VALUES (1, 1, 'REVISAO', current_date - 3, current_date - 1);
INSERT INTO os_servico (numero_os, codigo_servico, quantidade) VALUES (1, 1, 1), (1, 2, 1);
INSERT INTO os_peca (numero_os, codigo_peca, quantidade) VALUES (1, 1, 1), (1, 2, 4), (1, 3, 1);
UPDATE ordem_servico SET status = 'AGUARDANDO_AUTORIZACAO' WHERE numero = 1;
UPDATE ordem_servico SET status = 'AUTORIZADA' WHERE numero = 1;
UPDATE ordem_servico SET status = 'EM_EXECUCAO' WHERE numero = 1;
UPDATE os_servico SET executado_por = 1, executado_em = now() WHERE numero_os = 1 AND codigo_servico = 1;
UPDATE os_servico SET executado_por = 2, executado_em = now() WHERE numero_os = 1 AND codigo_servico = 2;
UPDATE ordem_servico SET status = 'CONCLUIDA' WHERE numero = 1;

-- OS 2: conserto da Sprinter aguardando o cliente.
INSERT INTO ordem_servico (id_veiculo, id_equipe, tipo, data_conclusao)
    VALUES (2, 2, 'CONSERTO', current_date + 2);
INSERT INTO os_servico (numero_os, codigo_servico, quantidade) VALUES (2, 3, 2);
UPDATE ordem_servico SET status = 'AGUARDANDO_AUTORIZACAO' WHERE numero = 2;
