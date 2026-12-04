-- Dados fictícios.
USE ecommerce;

INSERT INTO cliente (nome, email) VALUES
    ('Cliente Exemplo A', 'cliente.a@exemplo.com'),
    ('Cliente Exemplo B', 'cliente.b@exemplo.com'),
    ('Cliente Exemplo C', 'cliente.c@exemplo.com');

INSERT INTO produto (nome, preco, estoque) VALUES
    ('Caneca Térmica', 49.90, 10),
    ('Caderno Pontilhado', 29.90, 5),
    ('Luminária de Mesa', 119.00, 2);
