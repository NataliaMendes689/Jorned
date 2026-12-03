-- Perguntas de negócio sobre o esquema; cada consulta tem um nome usado pelos testes.
SET search_path TO ecommerce;

-- @name: pedidos_por_cliente
SELECT c.id_cliente,
       coalesce(pf.nome, pj.razao_social) AS cliente,
       c.tipo,
       count(p.id_pedido) AS pedidos
FROM cliente c
LEFT JOIN cliente_pf pf USING (id_cliente)
LEFT JOIN cliente_pj pj USING (id_cliente)
LEFT JOIN pedido p USING (id_cliente)
GROUP BY c.id_cliente, pf.nome, pj.razao_social, c.tipo
ORDER BY c.id_cliente;

-- @name: vendedores_que_tambem_fornecem
SELECT v.razao_social
FROM vendedor_terceiro v
JOIN fornecedor f ON f.cnpj = v.documento OR f.razao_social = v.razao_social
ORDER BY 1;

-- @name: produto_fornecedor_estoque
SELECT pr.nome AS produto, f.razao_social AS fornecedor, e.local, pe.quantidade AS em_estoque
FROM produto pr
JOIN produto_fornecedor pf ON pf.id_produto = pr.id_produto
JOIN fornecedor f ON f.id_fornecedor = pf.id_fornecedor
JOIN produto_estoque pe ON pe.id_produto = pr.id_produto
JOIN estoque e ON e.id_estoque = pe.id_estoque
ORDER BY pr.nome;

-- @name: pagamentos_divididos
SELECT id_pedido, count(*) AS formas, sum(valor) AS total_pago
FROM pagamento_pedido
GROUP BY id_pedido
HAVING count(*) > 1;

-- @name: rastreio_de_entregas
SELECT p.id_pedido, en.status, en.codigo_rastreio,
       (SELECT count(*) FROM entrega_evento ev WHERE ev.id_entrega = en.id_entrega) AS eventos
FROM pedido p
JOIN entrega en USING (id_pedido)
ORDER BY p.id_pedido;

-- @name: pedidos_sem_pagamento_completo
SELECT id_pedido, total, valor_pago, total - valor_pago AS falta
FROM pedido_resumo
WHERE valor_pago < total
ORDER BY id_pedido;
