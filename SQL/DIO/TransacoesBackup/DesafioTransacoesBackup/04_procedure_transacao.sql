-- Parte 2: transação dentro de procedure com verificação de erro, ROLLBACK total e ROLLBACK TO SAVEPOINT.
USE ecommerce;
DROP PROCEDURE IF EXISTS sp_finalizar_pedido;

DELIMITER $$
-- Cria o pedido com dois itens. Qualquer erro desfaz tudo (ROLLBACK total); se só o segundo item
-- falhar, volta ao savepoint e mantém o pedido com o primeiro item (ROLLBACK parcial).
CREATE PROCEDURE sp_finalizar_pedido(
    IN p_cliente INT,
    IN p_produto1 INT, IN p_qtd1 INT,
    IN p_produto2 INT, IN p_qtd2 INT,
    OUT p_resultado VARCHAR(40))
BEGIN
    DECLARE v_pedido INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_resultado = 'erro: rollback total';
    END;

    START TRANSACTION;
    INSERT INTO pedido (id_cliente, status) VALUES (p_cliente, 'pago');
    SET v_pedido = LAST_INSERT_ID();
    INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco)
    SELECT v_pedido, id_produto, p_qtd1, preco FROM produto WHERE id_produto = p_produto1;
    UPDATE produto SET estoque = estoque - p_qtd1 WHERE id_produto = p_produto1;

    SAVEPOINT segundo_item;
    BEGIN
        DECLARE EXIT HANDLER FOR SQLEXCEPTION
        BEGIN
            ROLLBACK TO SAVEPOINT segundo_item;
            SET p_resultado = 'parcial: segundo item desfeito';
        END;
        INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco)
        SELECT v_pedido, id_produto, p_qtd2, preco FROM produto WHERE id_produto = p_produto2;
        UPDATE produto SET estoque = estoque - p_qtd2 WHERE id_produto = p_produto2;
        SET p_resultado = 'ok';
    END;

    UPDATE pedido SET total = (SELECT SUM(quantidade * preco) FROM item_pedido WHERE id_pedido = v_pedido)
    WHERE id_pedido = v_pedido;
    COMMIT;
END$$
DELIMITER ;

-- Tudo certo: 1 caderno e 1 luminária.
CALL sp_finalizar_pedido(3, 2, 1, 3, 1, @r1);
-- Segundo item pede 5 luminárias, mais do que o estoque (CHECK estoque >= 0): só ele é desfeito.
CALL sp_finalizar_pedido(2, 1, 1, 3, 5, @r2);
-- Cliente inexistente (FK): rollback total.
CALL sp_finalizar_pedido(99, 1, 1, 2, 1, @r3);
SELECT @r1 AS chamada1, @r2 AS chamada2, @r3 AS chamada3;
SELECT id_pedido, id_cliente, status, total FROM pedido ORDER BY id_pedido;
SELECT id_produto, nome, estoque FROM produto;
