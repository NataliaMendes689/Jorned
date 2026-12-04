-- Dados de teste 100% fictícios. CPFs e CNPJs são números sintéticos com dígitos verificadores válidos.
USE ecommerce;

INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES
    (1, 'PF', 'ana.lima@exemplo.com',          'Rua das Acácias, 10 - Sorocaba/SP'),
    (2, 'PF', 'bruno.reis@exemplo.com',        'Av. Central, 200 - Campinas/SP'),
    (3, 'PJ', 'compras@grafica.exemplo.com',   'Rua do Comércio, 45 - Itu/SP'),
    (4, 'PF', 'carla.nunes@exemplo.com',       'Rua Sete, 77 - Jundiaí/SP'),
    (5, 'PJ', 'contato@horizonte.exemplo.com', 'Av. das Indústrias, 900 - Salto/SP'),
    (6, 'PF', 'diego.prado@exemplo.com',       'Rua do Lago, 3 - Sorocaba/SP');

INSERT INTO cliente_pf (id_cliente, nome, cpf, data_nascimento) VALUES
    (1, 'Ana Lima',    '52998224725', '1994-03-12'),
    (2, 'Bruno Reis',  '12345678909', '1988-11-30'),
    (4, 'Carla Nunes', '31415926590', '2001-07-21'),
    (6, 'Diego Prado', '27182818205', '1979-01-05');

INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES
    (3, 'Gráfica Exemplo Ltda',      '11222333000181'),
    (5, 'Papelaria Horizonte Ltda',  '33221100000105');

INSERT INTO forma_pagamento (id_forma_pagamento, id_cliente, tipo, apelido, final_cartao) VALUES
    (1, 1, 'CARTAO', 'Cartão pessoal',  '4321'),
    (2, 1, 'PIX',    'Pix',             NULL),
    (3, 2, 'BOLETO', 'Boleto',          NULL),
    (4, 3, 'CARTAO', 'Cartão empresa',  '9876'),
    (5, 3, 'BOLETO', 'Boleto faturado', NULL),
    (6, 4, 'CARTAO', 'Cartão virtual',  '2468'),
    (7, 5, 'PIX',    'Pix da empresa',  NULL),
    (8, 6, 'PIX',    'Pix',             NULL);

INSERT INTO produto (id_produto, nome, categoria, descricao, valor) VALUES
    (1, 'Fone sem fio',       'Eletrônicos', 'Bluetooth, estojo de recarga', 199.90),
    (2, 'Carregador USB-C',   'Eletrônicos', '30 W',                          89.90),
    (3, 'Camiseta algodão',   'Vestuário',   'Tamanho M',                     59.90),
    (4, 'Moletom com capuz',  'Vestuário',   'Tamanho G',                    149.90),
    (5, 'Caneca térmica',     'Casa',        '450 ml',                        79.00),
    (6, 'Luminária de mesa',  'Casa',        'LED articulada',               129.00),
    (7, 'Resma papel A4',     'Papelaria',   '500 folhas',                    32.50),
    (8, 'Caderno espiral',    'Papelaria',   '96 folhas',                     24.90);

INSERT INTO estoque (id_estoque, local) VALUES
    (1, 'CD Sorocaba'), (2, 'CD Campinas'), (3, 'Loja Jundiaí');

INSERT INTO produto_estoque (id_produto, id_estoque, quantidade) VALUES
    (1, 1, 30), (1, 2, 12), (2, 1, 45), (3, 1, 80), (4, 2, 8),
    (5, 2, 15), (6, 3, 4), (7, 2, 400), (7, 3, 60), (8, 3, 120);

-- O fornecedor 2 e o vendedor 1 são a mesma empresa: mesmo CNPJ, nomes comerciais diferentes.
INSERT INTO fornecedor (id_fornecedor, razao_social, cnpj, contato) VALUES
    (1, 'Distribuidora Aurora Ltda', '45099748000121', '(15) 3000-0001'),
    (2, 'Têxtil Ponto Fino Ltda',    '20203040000148', '(11) 3000-0002'),
    (3, 'Papéis Serra Azul S.A.',    '77889900000166', '(19) 3000-0003');

INSERT INTO produto_fornecedor (id_fornecedor, id_produto, quantidade) VALUES
    (1, 1, 100), (1, 2, 200), (1, 6, 20), (2, 3, 300), (2, 4, 60), (3, 7, 1000), (3, 8, 500);

INSERT INTO vendedor_terceiro (id_vendedor, razao_social, documento, local) VALUES
    (1, 'Ponto Fino Loja Virtual', '20203040000148', 'São Paulo'),
    (2, 'Carlos Artesão',          '98765432100',    'Itu'),
    (3, 'Eletro Vale Comércio ME', '12131400000115', 'Campinas');

INSERT INTO produto_vendedor (id_vendedor, id_produto, quantidade) VALUES
    (1, 3, 40), (1, 4, 10), (2, 5, 10), (2, 6, 3), (3, 1, 25), (3, 2, 60);

INSERT INTO pedido (id_pedido, id_cliente, status, descricao, frete, criado_em) VALUES
    (1, 1, 'PAGO',             'Presente',        30.00, '2025-03-02 10:00:00'),
    (2, 3, 'PAGO',             'Reposição',        0.00, '2025-03-03 09:30:00'),
    (3, 2, 'EM_PROCESSAMENTO', NULL,              15.00, '2025-03-05 14:00:00'),
    (4, 1, 'PAGO',             'Escritório',      20.00, '2025-03-08 19:45:00'),
    (5, 4, 'PAGO',             NULL,              25.00, '2025-03-10 11:15:00'),
    (6, 5, 'PAGO',             'Revenda',          0.00, '2025-03-12 08:00:00'),
    (7, 3, 'CANCELADO',        'Brindes',         40.00, '2025-03-15 16:20:00'),
    (8, 2, 'EM_PROCESSAMENTO', NULL,              15.00, '2025-03-18 13:10:00');

INSERT INTO produto_pedido (id_pedido, id_produto, quantidade, preco_unitario) VALUES
    (1, 1, 1, 199.90), (1, 3, 1, 59.90),
    (2, 7, 10, 32.50), (2, 8, 20, 24.90),
    (3, 5, 2, 79.00),
    (4, 2, 1, 89.90), (4, 6, 1, 129.00),
    (5, 4, 2, 149.90),
    (6, 7, 40, 32.50),
    (7, 1, 2, 199.90),
    (8, 3, 3, 59.90);

-- O pedido 1 foi dividido entre cartão e Pix; o pedido 8 tem só uma parte paga.
INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES
    (1, 1, 200.00), (1, 2, 89.80),
    (2, 5, 823.00),
    (4, 2, 238.90),
    (5, 6, 324.80),
    (6, 7, 1300.00),
    (8, 3, 100.00);

INSERT INTO entrega (id_pedido, status, codigo_rastreio) VALUES
    (1, 'ENTREGUE',         'BR123456789SP'),
    (2, 'AGUARDANDO_ENVIO', NULL),
    (4, 'EM_TRANSITO',      'BR987654321SP'),
    (5, 'ENVIADO',          'BR555666777SP'),
    (6, 'ENTREGUE',         'BR111222333SP');
