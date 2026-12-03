-- Dados sintéticos; CPFs e CNPJs são números de teste com dígitos verificadores válidos.
SET search_path TO ecommerce;

BEGIN;
INSERT INTO cliente (id_cliente, tipo, email, endereco) OVERRIDING SYSTEM VALUE VALUES
    (1, 'PF', 'ana.lima@exemplo.com',        'Rua das Acácias, 10 - Sorocaba/SP'),
    (2, 'PF', 'bruno.reis@exemplo.com',      'Av. Central, 200 - Campinas/SP'),
    (3, 'PJ', 'compras@grafica.exemplo.com', 'Rua do Comércio, 45 - Itu/SP');
INSERT INTO cliente_pf (id_cliente, nome, cpf, data_nascimento) VALUES
    (1, 'Ana Lima',   '52998224725', '1994-03-12'),
    (2, 'Bruno Reis', '12345678909', '1988-11-30');
INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES
    (3, 'Gráfica Exemplo Ltda', '11222333000181');
COMMIT;
SELECT setval(pg_get_serial_sequence('ecommerce.cliente', 'id_cliente'), 3);

INSERT INTO forma_pagamento (id_cliente, tipo, apelido, final_cartao) VALUES
    (1, 'CARTAO', 'Cartão pessoal', '4321'),
    (1, 'PIX',    'Pix',            NULL),
    (2, 'BOLETO', 'Boleto',         NULL),
    (3, 'CARTAO', 'Cartão empresa', '9876');

INSERT INTO produto (nome, categoria, descricao, valor) VALUES
    ('Fone sem fio',        'Eletrônicos', 'Bluetooth 5.3',        199.90),
    ('Camiseta algodão',    'Vestuário',   'Tamanho M',             59.90),
    ('Caneca térmica',      'Casa',        '450 ml',                79.00),
    ('Resma papel A4',      'Papelaria',   '500 folhas',            32.50);

INSERT INTO estoque (local) VALUES ('Sorocaba'), ('Campinas');
INSERT INTO produto_estoque VALUES (1, 1, 30), (2, 1, 80), (3, 2, 15), (4, 2, 400);

INSERT INTO fornecedor (razao_social, cnpj, contato) VALUES
    ('Distribuidora Aurora', '45099748000121', '(15) 3000-0000');
INSERT INTO produto_fornecedor VALUES (1, 1, 100), (1, 3, 50);

INSERT INTO vendedor_terceiro (razao_social, documento, local) VALUES
    ('Loja Ponto Têxtil', '20203040000148', 'São Paulo'),
    ('Carlos Artesão',    '98765432100',    'Itu');
INSERT INTO produto_vendedor VALUES (1, 2, 40), (2, 3, 10);

-- Pedido 1: Ana divide 289,80 entre cartão e Pix e o pedido é entregue.
BEGIN;
INSERT INTO pedido (id_cliente, descricao, frete) VALUES (1, 'Presente', 30.00);
INSERT INTO produto_pedido VALUES (1, 1, 1, 199.90), (2, 1, 1, 59.90);
INSERT INTO pagamento_pedido VALUES (1, 1, 1, 200.00), (1, 2, 1, 89.80);
UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 1;
COMMIT;
INSERT INTO entrega (id_pedido) VALUES (1);
UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'BR123456789SP' WHERE id_pedido = 1;
UPDATE entrega SET status = 'EM_TRANSITO' WHERE id_pedido = 1;
UPDATE entrega SET status = 'ENTREGUE' WHERE id_pedido = 1;

-- Pedido 2: a gráfica compra papel no cartão da empresa; aguardando envio.
BEGIN;
INSERT INTO pedido (id_cliente, frete) VALUES (3, 0);
INSERT INTO produto_pedido VALUES (4, 2, 10, 32.50);
INSERT INTO pagamento_pedido VALUES (2, 4, 3, 325.00);
UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 2;
COMMIT;
INSERT INTO entrega (id_pedido) VALUES (2);

-- Pedido 3: Bruno ainda não pagou.
INSERT INTO pedido (id_cliente, frete) VALUES (2, 15.00);
INSERT INTO produto_pedido VALUES (3, 3, 2, 79.00);
