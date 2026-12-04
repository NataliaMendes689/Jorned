-- Consultas do desafio: cada uma responde a uma pergunta de negócio e indica as cláusulas usadas.
USE ecommerce;

-- @name: catalogo
-- Pergunta: quais produtos a loja vende e por quanto?
-- Cláusulas: SELECT simples.
SELECT id_produto, nome, categoria, valor
FROM produto;

-- @name: produtos_baratos_eletronicos
-- Pergunta: quais eletrônicos custam menos de R$ 150?
-- Cláusulas: WHERE com duas condições.
SELECT nome, valor
FROM produto
WHERE categoria = 'Eletrônicos' AND valor < 150;

-- @name: produtos_por_preco
-- Pergunta: qual o ranking de produtos do mais caro ao mais barato?
-- Cláusulas: ORDER BY decrescente com desempate.
SELECT nome, categoria, valor
FROM produto
ORDER BY valor DESC, nome;

-- @name: total_dos_pedidos
-- Pergunta: quanto vale cada pedido (itens + frete) e quanto já foi pago?
-- Cláusulas: atributos derivados por expressão (SUM(qtd * preço) + frete, saldo), subconsultas, JOIN, ORDER BY.
SELECT p.id_pedido,
       p.status,
       SUM(pp.quantidade * pp.preco_unitario) AS valor_itens,
       p.frete,
       SUM(pp.quantidade * pp.preco_unitario) + p.frete AS total,
       COALESCE((SELECT SUM(pg.valor) FROM pagamento_pedido pg WHERE pg.id_pedido = p.id_pedido), 0) AS pago,
       SUM(pp.quantidade * pp.preco_unitario) + p.frete
           - COALESCE((SELECT SUM(pg.valor) FROM pagamento_pedido pg WHERE pg.id_pedido = p.id_pedido), 0) AS saldo
FROM pedido p
JOIN produto_pedido pp ON pp.id_pedido = p.id_pedido
GROUP BY p.id_pedido, p.status, p.frete
ORDER BY p.id_pedido;

-- @name: pedidos_por_cliente
-- Pergunta: quantos pedidos foram feitos por cada cliente?
-- Cláusulas: LEFT JOIN (inclui quem nunca comprou), COALESCE para o nome PF ou PJ, GROUP BY, ORDER BY.
SELECT c.id_cliente,
       COALESCE(pf.nome, pj.razao_social) AS cliente,
       c.tipo,
       COUNT(p.id_pedido) AS pedidos
FROM cliente c
LEFT JOIN cliente_pf pf ON pf.id_cliente = c.id_cliente
LEFT JOIN cliente_pj pj ON pj.id_cliente = c.id_cliente
LEFT JOIN pedido p ON p.id_cliente = c.id_cliente
GROUP BY c.id_cliente, pf.nome, pj.razao_social, c.tipo
ORDER BY pedidos DESC, cliente;

-- @name: vendedor_tambem_fornecedor
-- Pergunta: algum vendedor também é fornecedor?
-- Cláusulas: JOIN pelo documento (CNPJ), que identifica a empresa mesmo com nomes diferentes.
SELECT v.razao_social AS vendedor, f.razao_social AS fornecedor, f.cnpj
FROM vendedor_terceiro v
JOIN fornecedor f ON f.cnpj = v.documento;

-- @name: produtos_fornecedores_estoques
-- Pergunta: qual a relação de produtos, fornecedores e estoques?
-- Cláusulas: JOIN entre cinco tabelas, ORDER BY.
SELECT pr.nome AS produto, f.razao_social AS fornecedor, e.local AS estoque, pe.quantidade AS em_estoque
FROM produto pr
JOIN produto_fornecedor pf ON pf.id_produto = pr.id_produto
JOIN fornecedor f ON f.id_fornecedor = pf.id_fornecedor
JOIN produto_estoque pe ON pe.id_produto = pr.id_produto
JOIN estoque e ON e.id_estoque = pe.id_estoque
ORDER BY pr.nome, e.local;

-- @name: fornecedores_e_produtos
-- Pergunta: qual a relação de nomes dos fornecedores e nomes dos produtos?
-- Cláusulas: JOIN, GROUP BY, GROUP_CONCAT ordenado.
SELECT f.razao_social AS fornecedor,
       GROUP_CONCAT(pr.nome ORDER BY pr.nome SEPARATOR ', ') AS produtos
FROM fornecedor f
JOIN produto_fornecedor pf ON pf.id_fornecedor = f.id_fornecedor
JOIN produto pr ON pr.id_produto = pf.id_produto
GROUP BY f.id_fornecedor, f.razao_social
ORDER BY f.razao_social;

-- @name: clientes_recorrentes
-- Pergunta: quais clientes fizeram mais de um pedido e quanto somam?
-- Cláusulas: JOIN, GROUP BY, HAVING, atributo derivado, ORDER BY.
SELECT COALESCE(pf.nome, pj.razao_social) AS cliente,
       COUNT(DISTINCT p.id_pedido) AS pedidos,
       SUM(pp.quantidade * pp.preco_unitario) AS valor_itens
FROM pedido p
JOIN produto_pedido pp ON pp.id_pedido = p.id_pedido
LEFT JOIN cliente_pf pf ON pf.id_cliente = p.id_cliente
LEFT JOIN cliente_pj pj ON pj.id_cliente = p.id_cliente
GROUP BY p.id_cliente, pf.nome, pj.razao_social
HAVING COUNT(DISTINCT p.id_pedido) > 1
ORDER BY cliente;

-- @name: faturamento_por_categoria
-- Pergunta: quais categorias faturaram mais de R$ 300 em pedidos pagos?
-- Cláusulas: JOIN, WHERE, GROUP BY, HAVING, ORDER BY.
SELECT pr.categoria,
       SUM(pp.quantidade) AS unidades,
       SUM(pp.quantidade * pp.preco_unitario) AS faturamento
FROM produto_pedido pp
JOIN pedido p ON p.id_pedido = pp.id_pedido
JOIN produto pr ON pr.id_produto = pp.id_produto
WHERE p.status = 'PAGO'
GROUP BY pr.categoria
HAVING SUM(pp.quantidade * pp.preco_unitario) > 300
ORDER BY faturamento DESC;

-- @name: pagamentos_divididos
-- Pergunta: quais pedidos foram pagos com mais de uma forma de pagamento?
-- Cláusulas: JOIN, GROUP BY, HAVING, GROUP_CONCAT.
SELECT pg.id_pedido,
       COUNT(*) AS formas,
       GROUP_CONCAT(fp.tipo ORDER BY fp.tipo SEPARATOR ' + ') AS combinacao,
       SUM(pg.valor) AS total_pago
FROM pagamento_pedido pg
JOIN forma_pagamento fp ON fp.id_forma_pagamento = pg.id_forma_pagamento
GROUP BY pg.id_pedido
HAVING COUNT(*) > 1;

-- @name: rastreio_das_entregas
-- Pergunta: em que situação está cada entrega e qual o código para rastrear?
-- Cláusulas: JOIN, atributo derivado com CASE, ORDER BY.
SELECT e.id_pedido,
       COALESCE(pf.nome, pj.razao_social) AS cliente,
       e.status,
       COALESCE(e.codigo_rastreio, '(aguardando postagem)') AS rastreio,
       CASE WHEN e.status IN ('ENTREGUE', 'DEVOLVIDO') THEN 'finalizada' ELSE 'em andamento' END AS situacao
FROM entrega e
JOIN pedido p ON p.id_pedido = e.id_pedido
LEFT JOIN cliente_pf pf ON pf.id_cliente = p.id_cliente
LEFT JOIN cliente_pj pj ON pj.id_cliente = p.id_cliente
ORDER BY e.id_pedido;

-- @name: estoque_por_produto
-- Pergunta: quanto há de cada produto somando todos os estoques, e quais estão abaixo de 20 unidades?
-- Cláusulas: LEFT JOIN, GROUP BY, atributo derivado com CASE, ORDER BY.
SELECT pr.nome,
       COALESCE(SUM(pe.quantidade), 0) AS total_em_estoque,
       COUNT(pe.id_estoque) AS locais,
       CASE WHEN COALESCE(SUM(pe.quantidade), 0) < 20 THEN 'repor' ELSE 'ok' END AS situacao
FROM produto pr
LEFT JOIN produto_estoque pe ON pe.id_produto = pr.id_produto
GROUP BY pr.id_produto, pr.nome
ORDER BY total_em_estoque, pr.nome;

-- @name: produtos_sem_fornecedor
-- Pergunta: que produtos dependem só de vendedores terceiros (sem fornecedor próprio)?
-- Cláusulas: JOIN, WHERE com NOT EXISTS.
SELECT pr.nome AS produto, v.razao_social AS vendedor, pv.quantidade
FROM produto pr
JOIN produto_vendedor pv ON pv.id_produto = pr.id_produto
JOIN vendedor_terceiro v ON v.id_vendedor = pv.id_vendedor
WHERE NOT EXISTS (SELECT 1 FROM produto_fornecedor pf WHERE pf.id_produto = pr.id_produto);
