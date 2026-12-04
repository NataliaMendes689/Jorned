-- Perguntas de negócio; cada consulta tem um nome (-- @name) usado pelos testes para conferir a resposta.
USE ecommerce_seguro;

-- @name: pedidos_por_cliente
-- Pergunta: quantos pedidos foram feitos por cada cliente, e quantos deles foram pagos?
SELECT c.id_cliente, c.nome, c.tipo,
       COUNT(p.id_pedido) AS pedidos,
       COALESCE(SUM(p.status = 'PAGO'), 0) AS pagos
FROM vw_cliente c
LEFT JOIN pedido p ON p.id_cliente = c.id_cliente
GROUP BY c.id_cliente, c.nome, c.tipo
ORDER BY pedidos DESC, c.nome;

-- @name: vendedor_tambem_fornecedor
-- Pergunta: algum vendedor também é fornecedor? (mesmo CNPJ, mesmo que o nome comercial seja outro)
SELECT v.razao_social AS vendedor, f.razao_social AS fornecedor, f.cnpj
FROM vendedor_terceiro v
JOIN fornecedor f ON f.cnpj = v.documento
ORDER BY v.razao_social;

-- @name: produtos_fornecedores_estoques
-- Pergunta: para cada produto, quem fornece e quanto há em estoque somando os locais?
SELECT ve.nome AS produto,
       COALESCE(GROUP_CONCAT(f.razao_social ORDER BY f.razao_social SEPARATOR ', '), '(só vendedor terceiro)') AS fornecedores,
       ve.em_estoque
FROM vw_estoque_produto ve
LEFT JOIN produto_fornecedor pf ON pf.id_produto = ve.id_produto
LEFT JOIN fornecedor f ON f.id_fornecedor = pf.id_fornecedor
GROUP BY ve.id_produto, ve.nome, ve.em_estoque
ORDER BY ve.nome;

-- @name: fornecedores_e_produtos
-- Pergunta: qual a relação de nomes dos fornecedores e nomes dos produtos?
SELECT f.razao_social AS fornecedor, pr.nome AS produto
FROM fornecedor f
JOIN produto_fornecedor pf ON pf.id_fornecedor = f.id_fornecedor
JOIN produto pr ON pr.id_produto = pf.id_produto
ORDER BY f.razao_social, pr.nome;

-- @name: ranking_clientes
-- Pergunta: quem mais gastou em pedidos pagos e qual a fatia de cada um no faturamento?
WITH gasto AS (
    SELECT id_cliente, SUM(total) AS gasto, COUNT(*) AS pedidos_pagos
    FROM pedido
    WHERE status = 'PAGO'
    GROUP BY id_cliente
)
SELECT RANK() OVER (ORDER BY g.gasto DESC) AS posicao,
       c.nome, g.pedidos_pagos, g.gasto,
       ROUND(100 * g.gasto / SUM(g.gasto) OVER (), 2) AS percentual
FROM gasto g
JOIN vw_cliente c ON c.id_cliente = g.id_cliente
ORDER BY posicao;

-- @name: faturamento_acumulado
-- Pergunta: como o faturamento pago cresce pedido a pedido, e quantos dias separam cada venda da anterior?
SELECT id_pedido, DATE(criado_em) AS dia, total,
       SUM(total) OVER (ORDER BY criado_em) AS acumulado,
       DATEDIFF(criado_em, LAG(criado_em) OVER (ORDER BY criado_em)) AS dias_desde_anterior
FROM pedido
WHERE status = 'PAGO'
ORDER BY criado_em;

-- @name: participacao_categoria
-- Pergunta: quais categorias respondem por pelo menos 5% do valor vendido em pedidos pagos?
WITH vendas AS (
    SELECT pr.categoria, SUM(pp.quantidade * pp.preco_unitario) AS valor
    FROM produto_pedido pp
    JOIN pedido p ON p.id_pedido = pp.id_pedido AND p.status = 'PAGO'
    JOIN produto pr ON pr.id_produto = pp.id_produto
    GROUP BY pr.categoria
), fatias AS (
    SELECT categoria, valor, ROUND(100 * valor / SUM(valor) OVER (), 2) AS percentual
    FROM vendas
)
SELECT categoria, valor, percentual
FROM fatias
WHERE percentual >= 5
ORDER BY valor DESC;

-- @name: categorias_relevantes
-- Pergunta: quais categorias venderam mais de R$ 300 em pedidos pagos, e com quantas unidades?
SELECT pr.categoria, SUM(pp.quantidade) AS unidades, SUM(pp.quantidade * pp.preco_unitario) AS valor
FROM produto_pedido pp
JOIN pedido p ON p.id_pedido = pp.id_pedido
JOIN produto pr ON pr.id_produto = pp.id_produto
WHERE p.status = 'PAGO'
GROUP BY pr.categoria
HAVING SUM(pp.quantidade * pp.preco_unitario) > 300
ORDER BY valor DESC;

-- @name: ultimo_pedido_por_cliente
-- Pergunta: qual foi o pedido mais recente de cada cliente?
WITH ordenados AS (
    SELECT p.*, ROW_NUMBER() OVER (PARTITION BY p.id_cliente ORDER BY p.criado_em DESC) AS ordem
    FROM pedido p
)
SELECT c.nome, o.id_pedido, o.status, o.total
FROM ordenados o
JOIN vw_cliente c ON c.id_cliente = o.id_cliente
WHERE o.ordem = 1
ORDER BY c.nome;

-- @name: ticket_medio_por_tipo
-- Pergunta: qual o ticket médio de PF e de PJ nos pedidos pagos?
SELECT c.tipo, COUNT(*) AS pedidos, ROUND(AVG(p.total), 2) AS ticket_medio, MAX(p.total) AS maior_pedido
FROM pedido p
JOIN cliente c ON c.id_cliente = p.id_cliente
WHERE p.status = 'PAGO'
GROUP BY c.tipo
ORDER BY ticket_medio DESC;

-- @name: pedidos_com_saldo
-- Pergunta: quais pedidos abertos ainda têm saldo a pagar?
SELECT id_pedido, cliente, total, pago, saldo
FROM vw_pedido_resumo
WHERE status = 'EM_PROCESSAMENTO' AND saldo > 0
ORDER BY saldo DESC;

-- @name: entregas_em_andamento
-- Pergunta: quais entregas ainda não terminaram, há quantos passos estão no fluxo e qual o rastreio?
SELECT e.id_pedido, e.status, COALESCE(e.codigo_rastreio, '(aguardando postagem)') AS rastreio,
       (SELECT COUNT(*) FROM entrega_evento ev WHERE ev.id_entrega = e.id_entrega) AS eventos
FROM entrega e
WHERE e.status IN ('AGUARDANDO_ENVIO', 'ENVIADO', 'EM_TRANSITO')
ORDER BY e.id_pedido;

-- @name: clientes_com_varias_formas
-- Pergunta: quais clientes têm mais de uma forma de pagamento cadastrada?
SELECT c.nome, COUNT(*) AS formas, GROUP_CONCAT(fp.tipo ORDER BY fp.tipo SEPARATOR ', ') AS tipos
FROM forma_pagamento fp
JOIN vw_cliente c ON c.id_cliente = fp.id_cliente
GROUP BY c.id_cliente, c.nome
HAVING COUNT(*) > 1
ORDER BY c.nome;

-- @name: estoque_para_repor
-- Pergunta: quais produtos têm menos de 20 unidades somando todos os estoques?
SELECT nome, categoria, em_estoque, fornecedores, vendedores
FROM vw_estoque_produto
WHERE em_estoque < 20
ORDER BY em_estoque, nome;

-- @name: produtos_eletronicos_por_preco
-- Pergunta: quais produtos de eletrônicos existem, do mais caro ao mais barato, e quanto custam com 10% de desconto?
SELECT nome, valor, ROUND(valor * 0.9, 2) AS valor_com_desconto
FROM produto
WHERE categoria = 'Eletrônicos'
ORDER BY valor DESC;
