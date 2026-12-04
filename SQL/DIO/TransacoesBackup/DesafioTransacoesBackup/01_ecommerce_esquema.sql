-- Banco ecommerce: clientes, produtos com estoque, pedidos e itens.
DROP DATABASE IF EXISTS ecommerce;
CREATE DATABASE ecommerce CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce;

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
    CONSTRAINT ck_produto_estoque CHECK (estoque >= 0)
);

CREATE TABLE pedido (
    id_pedido  INT           NOT NULL AUTO_INCREMENT,
    id_cliente INT           NOT NULL,
    status     VARCHAR(20)   NOT NULL DEFAULT 'aberto',
    total      DECIMAL(10,2) NOT NULL DEFAULT 0,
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
