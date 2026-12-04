-- Parte 2 (e-commerce): uma procedure que seleciona, atualiza, remove ou insere produtos conforme a variável de controle.
DROP DATABASE IF EXISTS ecommerce;
CREATE DATABASE ecommerce CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce;

CREATE TABLE produto (
    id_produto INT           NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60)   NOT NULL,
    categoria  VARCHAR(30)   NOT NULL,
    valor      DECIMAL(10,2) NOT NULL,
    estoque    INT           NOT NULL DEFAULT 0,
    CONSTRAINT pk_produto PRIMARY KEY (id_produto),
    CONSTRAINT ck_produto_valor CHECK (valor > 0),
    CONSTRAINT ck_produto_estoque CHECK (estoque >= 0)
);

INSERT INTO produto (nome, categoria, valor, estoque) VALUES
    ('Caderno pautado',      'Papelaria',   18.90, 120),
    ('Fone sem fio',         'Eletrônicos', 199.00, 15),
    ('Garrafa térmica',      'Casa',         79.50, 40),
    ('Luminária de mesa',    'Casa',        129.90, 8);

-- Variável de controle p_acao: 1 = select, 2 = update, 3 = delete, 4 = insert.
DELIMITER $$
CREATE PROCEDURE sp_gerenciar_produto(
    IN p_acao       INT,
    IN p_id_produto INT,
    IN p_nome       VARCHAR(60),
    IN p_categoria  VARCHAR(30),
    IN p_valor      DECIMAL(10,2),
    IN p_estoque    INT
)
BEGIN
    IF p_acao = 1 THEN
        SELECT id_produto, nome, categoria, valor, estoque
        FROM produto
        WHERE p_id_produto IS NULL OR id_produto = p_id_produto
        ORDER BY id_produto;
    ELSEIF p_acao = 2 THEN
        UPDATE produto
        SET nome = p_nome, categoria = p_categoria, valor = p_valor, estoque = p_estoque
        WHERE id_produto = p_id_produto;
    ELSEIF p_acao = 3 THEN
        DELETE FROM produto WHERE id_produto = p_id_produto;
    ELSEIF p_acao = 4 THEN
        INSERT INTO produto (nome, categoria, valor, estoque) VALUES (p_nome, p_categoria, p_valor, p_estoque);
    ELSE
        SELECT 'Ação inválida: use 1 (select), 2 (update), 3 (delete) ou 4 (insert)' AS mensagem;
    END IF;
END$$
DELIMITER ;

-- Chamadas de exemplo, uma por ação.
CALL sp_gerenciar_produto(4, NULL, 'Mochila urbana', 'Acessórios', 149.00, 25);
CALL sp_gerenciar_produto(2, 2, 'Fone sem fio', 'Eletrônicos', 179.00, 12);
CALL sp_gerenciar_produto(3, 4, NULL, NULL, NULL, NULL);
CALL sp_gerenciar_produto(1, NULL, NULL, NULL, NULL, NULL);
CALL sp_gerenciar_produto(0, NULL, NULL, NULL, NULL, NULL);
