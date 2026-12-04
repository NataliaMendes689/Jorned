-- Banco loja_tx: e-commerce com estoque protegido por CHECK, procedures transacionais e evento de expiração.
DROP DATABASE IF EXISTS loja_tx;
CREATE DATABASE loja_tx CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE loja_tx;

CREATE TABLE cliente (
    id_cliente INT         NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60) NOT NULL,
    email      VARCHAR(80) NOT NULL,
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_email UNIQUE (email)
);

CREATE TABLE produto (
    id_produto INT           NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60)   NOT NULL,
    preco      DECIMAL(10,2) NOT NULL,
    estoque    INT           NOT NULL,
    CONSTRAINT pk_produto PRIMARY KEY (id_produto),
    CONSTRAINT ck_produto_preco CHECK (preco > 0),
    CONSTRAINT ck_produto_estoque CHECK (estoque >= 0)
);

CREATE TABLE pedido (
    id_pedido  INT           NOT NULL AUTO_INCREMENT,
    id_cliente INT           NOT NULL,
    status     ENUM('aberto', 'pago', 'expirado') NOT NULL DEFAULT 'aberto',
    total      DECIMAL(10,2) NOT NULL DEFAULT 0,
    criado_em  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_pedido PRIMARY KEY (id_pedido),
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
);

CREATE TABLE item_pedido (
    id_pedido  INT           NOT NULL,
    id_produto INT           NOT NULL,
    quantidade INT           NOT NULL,
    preco      DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_item_pedido PRIMARY KEY (id_pedido, id_produto),
    CONSTRAINT fk_item_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_item_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto),
    CONSTRAINT ck_item_quantidade CHECK (quantidade > 0)
);

-- Toda mudança de estoque deixa rastro; o gatilho roda na mesma transação e é desfeito junto com ela.
CREATE TABLE movimento_estoque (
    id_movimento INT NOT NULL AUTO_INCREMENT,
    id_produto   INT NOT NULL,
    anterior     INT NOT NULL,
    atual        INT NOT NULL,
    CONSTRAINT pk_movimento_estoque PRIMARY KEY (id_movimento)
);

INSERT INTO cliente (nome, email) VALUES
    ('Cliente Exemplo A', 'cliente.a@exemplo.com'),
    ('Cliente Exemplo B', 'cliente.b@exemplo.com'),
    ('Cliente Exemplo C', 'cliente.c@exemplo.com');

INSERT INTO produto (nome, preco, estoque) VALUES
    ('Caneca Térmica', 49.90, 10),
    ('Caderno Pontilhado', 29.90, 5),
    ('Luminária de Mesa', 119.00, 1);

DELIMITER $$
CREATE TRIGGER trg_produto_after_update
AFTER UPDATE ON produto
FOR EACH ROW
BEGIN
    IF NEW.estoque <> OLD.estoque THEN
        INSERT INTO movimento_estoque (id_produto, anterior, atual) VALUES (NEW.id_produto, OLD.estoque, NEW.estoque);
    END IF;
END$$

-- Baixa um item dentro da transação de quem chama. Ordem proposital: o estoque muda antes do INSERT,
-- então uma falha no INSERT prova que o rollback desfaz também a baixa.
CREATE PROCEDURE sp_baixar_item(IN p_pedido INT, IN p_produto INT, IN p_qtd INT)
BEGIN
    DECLARE v_estoque INT;
    SELECT estoque INTO v_estoque FROM produto WHERE id_produto = p_produto FOR UPDATE;
    IF v_estoque IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Produto inexistente';
    ELSEIF v_estoque < p_qtd THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Estoque insuficiente';
    END IF;
    UPDATE produto SET estoque = estoque - p_qtd WHERE id_produto = p_produto;
    INSERT INTO item_pedido (id_pedido, id_produto, quantidade, preco)
    SELECT p_pedido, id_produto, p_qtd, preco FROM produto WHERE id_produto = p_produto;
END$$

-- Pedido de um produto: tudo ou nada. Qualquer erro faz ROLLBACK total e é repassado (RESIGNAL).
CREATE PROCEDURE sp_registrar_pedido(IN p_cliente INT, IN p_produto INT, IN p_qtd INT, OUT p_pedido INT)
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_pedido = NULL;
        RESIGNAL;
    END;
    START TRANSACTION;
    INSERT INTO pedido (id_cliente, status) VALUES (p_cliente, 'pago');
    SET p_pedido = LAST_INSERT_ID();
    CALL sp_baixar_item(p_pedido, p_produto, p_qtd);
    UPDATE pedido SET total = (SELECT SUM(quantidade * preco) FROM item_pedido WHERE id_pedido = p_pedido)
    WHERE id_pedido = p_pedido;
    COMMIT;
END$$

-- Pedido em lote ([{"produto": 1, "qtd": 2}, ...]): cada item tem um SAVEPOINT. Item com erro volta ao
-- savepoint (ROLLBACK parcial) e os demais seguem; sem nenhum item aceito, ROLLBACK total.
-- Os itens são processados em ordem de id_produto, a mesma ordem de bloqueio em todas as chamadas, o que
-- evita deadlock entre lotes concorrentes.
CREATE PROCEDURE sp_registrar_lote(IN p_cliente INT, IN p_itens JSON,
                                   OUT p_pedido INT, OUT p_aceitos INT, OUT p_recusados INT)
BEGIN
    DECLARE v_fim BOOLEAN DEFAULT FALSE;
    DECLARE v_falhou BOOLEAN;
    DECLARE v_produto, v_qtd INT;
    DECLARE c_itens CURSOR FOR
        SELECT produto, qtd FROM JSON_TABLE(p_itens, '$[*]' COLUMNS (
            produto INT PATH '$.produto', qtd INT PATH '$.qtd')) AS itens
        ORDER BY produto;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_fim = TRUE;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_pedido = NULL;
        RESIGNAL;
    END;

    SET p_aceitos = 0, p_recusados = 0;
    START TRANSACTION;
    INSERT INTO pedido (id_cliente, status) VALUES (p_cliente, 'pago');
    SET p_pedido = LAST_INSERT_ID();
    OPEN c_itens;
    itens: LOOP
        FETCH c_itens INTO v_produto, v_qtd;
        IF v_fim THEN
            LEAVE itens;
        END IF;
        SAVEPOINT antes_do_item;
        SET v_falhou = FALSE;
        BEGIN
            DECLARE CONTINUE HANDLER FOR SQLEXCEPTION SET v_falhou = TRUE;
            CALL sp_baixar_item(p_pedido, v_produto, v_qtd);
        END;
        IF v_falhou THEN
            ROLLBACK TO SAVEPOINT antes_do_item;
            SET p_recusados = p_recusados + 1;
        ELSE
            SET p_aceitos = p_aceitos + 1;
        END IF;
    END LOOP;
    CLOSE c_itens;

    IF p_aceitos = 0 THEN
        ROLLBACK;
        SET p_pedido = NULL;
    ELSE
        UPDATE pedido SET total = (SELECT SUM(quantidade * preco) FROM item_pedido WHERE id_pedido = p_pedido)
        WHERE id_pedido = p_pedido;
        COMMIT;
    END IF;
END$$

-- Pedidos abertos há mais de um dia expiram e devolvem o estoque, numa única transação.
CREATE PROCEDURE sp_expirar_pedidos(OUT p_expirados INT)
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    START TRANSACTION;
    CREATE TEMPORARY TABLE IF NOT EXISTS tmp_expirar (id_pedido INT PRIMARY KEY);
    DELETE FROM tmp_expirar;
    INSERT INTO tmp_expirar
    SELECT id_pedido FROM pedido WHERE status = 'aberto' AND criado_em < NOW() - INTERVAL 1 DAY FOR UPDATE;
    UPDATE produto p
    JOIN (SELECT i.id_produto, SUM(i.quantidade) AS qtd FROM item_pedido i JOIN tmp_expirar t USING (id_pedido)
          GROUP BY i.id_produto) d USING (id_produto)
    SET p.estoque = p.estoque + d.qtd;
    UPDATE pedido SET status = 'expirado' WHERE id_pedido IN (SELECT id_pedido FROM tmp_expirar);
    SELECT COUNT(*) INTO p_expirados FROM tmp_expirar;
    COMMIT;
    DROP TEMPORARY TABLE tmp_expirar;
END$$

CREATE EVENT ev_expirar_pedidos
ON SCHEDULE EVERY 1 HOUR STARTS '2030-01-01 00:00:00'
DO CALL sp_expirar_pedidos(@expirados)$$
DELIMITER ;
