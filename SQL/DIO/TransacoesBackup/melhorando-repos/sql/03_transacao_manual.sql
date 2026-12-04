-- Parte 1 sem procedure: pedido de 2 canecas com bloqueio da linha do produto e COMMIT.
USE loja_tx;
SET autocommit = 0;
START TRANSACTION;
SELECT estoque FROM produto WHERE id_produto = 1 FOR UPDATE;
INSERT INTO pedido (id_cliente, status) VALUES (1, 'pago');
SET @pedido = LAST_INSERT_ID();
UPDATE produto SET estoque = estoque - 2 WHERE id_produto = 1 AND estoque >= 2;
INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco)
SELECT @pedido, id_produto, 2, preco FROM produto WHERE id_produto = 1;
UPDATE pedido SET total = (SELECT SUM(quantidade * preco) FROM item_pedido WHERE id_pedido = @pedido)
WHERE id_pedido = @pedido;
COMMIT;

-- Desistência: as mudanças existem só dentro da transação e o ROLLBACK as descarta.
START TRANSACTION;
INSERT INTO pedido (id_cliente, status) VALUES (2, 'aberto');
UPDATE produto SET estoque = estoque - 1 WHERE id_produto = 3;
ROLLBACK;
SET autocommit = 1;
