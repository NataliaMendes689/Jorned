-- E-commerce: produtos e itens de pedido, com a procedure de manutenção de produtos endurecida.
DROP DATABASE IF EXISTS ecommerce_seguro;
CREATE DATABASE ecommerce_seguro CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce_seguro;

CREATE TABLE produto (
    id_produto INT           NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60)   NOT NULL,
    categoria  VARCHAR(30)   NOT NULL,
    valor      DECIMAL(10,2) NOT NULL,
    estoque    INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_produto PRIMARY KEY (id_produto),
    CONSTRAINT uq_produto_nome UNIQUE (nome),
    CONSTRAINT ck_produto_valor CHECK (valor > 0),
    CONSTRAINT ck_produto_estoque CHECK (estoque >= 0)
);

CREATE TABLE pedido (
    id_pedido INT         NOT NULL AUTO_INCREMENT,
    cliente   VARCHAR(60) NOT NULL,
    CONSTRAINT pk_pedido PRIMARY KEY (id_pedido)
);

CREATE TABLE item_pedido (
    id_pedido  INT NOT NULL,
    id_produto INT NOT NULL,
    quantidade INT NOT NULL,
    CONSTRAINT pk_item_pedido PRIMARY KEY (id_pedido, id_produto),
    CONSTRAINT fk_item_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_item_pedido_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto),
    CONSTRAINT ck_item_pedido_quantidade CHECK (quantidade > 0)
);

INSERT INTO produto (nome, categoria, valor, estoque) VALUES
    ('Caderno pautado',   'Papelaria',   18.90, 120),
    ('Fone sem fio',      'Eletrônicos', 199.00, 15),
    ('Garrafa térmica',   'Casa',         79.50, 40),
    ('Luminária de mesa', 'Casa',        129.90, 8);
INSERT INTO pedido (cliente) VALUES ('Cliente Exemplo A'), ('Cliente Exemplo B');
INSERT INTO item_pedido (id_pedido, id_produto, quantidade) VALUES (1, 1, 3), (1, 2, 1), (2, 3, 2);

-- p_acao: 1 select (p_categoria filtra, NULL lista tudo), 2 update, 3 delete, 4 insert.
-- p_linhas devolve as linhas lidas ou afetadas; erros sobem com SIGNAL e desfazem a transação.
DELIMITER $$
CREATE PROCEDURE sp_gerenciar_produto(
    IN  p_acao       INT,
    IN  p_id_produto INT,
    IN  p_nome       VARCHAR(60),
    IN  p_categoria  VARCHAR(30),
    IN  p_valor      DECIMAL(10,2),
    IN  p_estoque    INT,
    OUT p_linhas     INT
)
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    SET p_linhas = 0;
    IF p_acao IS NULL OR p_acao NOT IN (1, 2, 3, 4) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'sp_gerenciar_produto: ação inválida (1 select, 2 update, 3 delete, 4 insert)';
    END IF;
    IF p_acao IN (2, 3) AND NOT EXISTS (SELECT 1 FROM produto WHERE id_produto = p_id_produto) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'sp_gerenciar_produto: produto não encontrado';
    END IF;
    IF p_acao IN (2, 4) AND (COALESCE(TRIM(p_nome), '') = '' OR COALESCE(TRIM(p_categoria), '') = ''
                             OR COALESCE(p_valor, 0) <= 0 OR COALESCE(p_estoque, -1) < 0) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'sp_gerenciar_produto: nome, categoria, valor > 0 e estoque >= 0 são obrigatórios';
    END IF;
    IF p_acao = 3 AND EXISTS (SELECT 1 FROM item_pedido WHERE id_produto = p_id_produto) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'sp_gerenciar_produto: produto presente em pedidos';
    END IF;

    START TRANSACTION;
    IF p_acao = 1 THEN
        SELECT COUNT(*) INTO p_linhas FROM produto WHERE p_categoria IS NULL OR categoria = p_categoria;
        SELECT id_produto, nome, categoria, valor, estoque
        FROM produto
        WHERE p_categoria IS NULL OR categoria = p_categoria
        ORDER BY id_produto;
    ELSEIF p_acao = 2 THEN
        UPDATE produto
        SET nome = TRIM(p_nome), categoria = TRIM(p_categoria), valor = p_valor, estoque = p_estoque
        WHERE id_produto = p_id_produto;
        SET p_linhas = 1;
    ELSEIF p_acao = 3 THEN
        DELETE FROM produto WHERE id_produto = p_id_produto;
        SET p_linhas = ROW_COUNT();
    ELSE
        INSERT INTO produto (nome, categoria, valor, estoque)
        VALUES (TRIM(p_nome), TRIM(p_categoria), p_valor, p_estoque);
        SET p_linhas = ROW_COUNT();
    END IF;
    COMMIT;
END$$
DELIMITER ;
