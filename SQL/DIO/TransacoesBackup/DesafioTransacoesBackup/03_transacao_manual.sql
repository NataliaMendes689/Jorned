-- Parte 1: transações sem procedure. Com autocommit desligado, nada é gravado até o COMMIT.
USE ecommerce;
SET autocommit = 0;

-- Transação confirmada: pedido de 2 canecas para o cliente 1 com baixa de estoque.
START TRANSACTION;
SELECT id_produto, nome, estoque FROM produto WHERE id_produto = 1 FOR UPDATE;
INSERT INTO pedido (id_cliente, status) VALUES (1, 'pago');
SET @pedido = LAST_INSERT_ID();
INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco)
SELECT @pedido, id_produto, 2, preco FROM produto WHERE id_produto = 1;
UPDATE produto SET estoque = estoque - 2 WHERE id_produto = 1;
UPDATE pedido SET total = (SELECT SUM(quantidade * preco) FROM item_pedido WHERE id_pedido = @pedido)
WHERE id_pedido = @pedido;
COMMIT;

-- Transação desfeita: o cliente 2 desiste e o ROLLBACK devolve tudo ao estado anterior.
START TRANSACTION;
INSERT INTO pedido (id_cliente, status) VALUES (2, 'aberto');
UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 3;
SELECT id_produto, estoque FROM produto WHERE id_produto = 3;
ROLLBACK;

SET autocommit = 1;
SELECT id_pedido, id_cliente, status, total FROM pedido;
SELECT id_produto, nome, estoque FROM produto;
