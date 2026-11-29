-- @name: ranking_vendedores_comissao
WITH vendas_por_vendedor AS (
    SELECT
        v.matricula,
        v.nome,
        v.ativo,
        v.percentual_comissao,
        COUNT(DISTINCT vd.id) AS total_pedidos,
        ROUND(COALESCE(SUM(iv.quantidade * iv.preco_unitario), 0), 2) AS faturamento_total
    FROM tb_vendedores v
    LEFT JOIN tb_vendas vd ON vd.matricula_vendedor = v.matricula
    LEFT JOIN tb_itens_venda iv ON iv.venda_id = vd.id
    GROUP BY v.matricula, v.nome, v.ativo, v.percentual_comissao
)
SELECT
    RANK() OVER (ORDER BY faturamento_total DESC, matricula ASC) AS posicao,
    matricula,
    nome,
    ativo,
    total_pedidos,
    faturamento_total,
    ROUND(faturamento_total * percentual_comissao, 2) AS comissao_estimada
FROM vendas_por_vendedor
ORDER BY posicao, matricula;

-- @name: curva_abc_produtos
WITH receita_produto AS (
    SELECT
        p.produto,
        p.nome,
        p.embalagem,
        p.sabor,
        SUM(iv.quantidade) AS unidades_vendidas,
        ROUND(SUM(iv.quantidade * iv.preco_unitario), 2) AS receita
    FROM tb_produtos p
    JOIN tb_itens_venda iv ON iv.produto_codigo = p.produto
    GROUP BY p.produto, p.nome, p.embalagem, p.sabor
),
participacao AS (
    SELECT
        produto,
        nome,
        embalagem,
        sabor,
        unidades_vendidas,
        receita,
        SUM(receita) OVER () AS receita_global,
        SUM(receita) OVER (ORDER BY receita DESC, produto ASC ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS receita_acumulada
    FROM receita_produto
)
SELECT
    produto,
    nome,
    unidades_vendidas,
    receita,
    ROUND((receita * 100.0) / receita_global, 2) AS percentual_receita,
    ROUND((receita_acumulada * 100.0) / receita_global, 2) AS percentual_acumulado,
    CASE
        WHEN (receita_acumulada * 1.0) / receita_global <= 0.80 THEN 'A'
        WHEN (receita_acumulada * 1.0) / receita_global <= 0.95 THEN 'B'
        ELSE 'C'
    END AS classe_abc
FROM participacao
ORDER BY receita DESC, produto ASC;

-- @name: clientes_risco_credito
WITH consumo_cliente AS (
    SELECT
        c.cpf,
        c.nome,
        c.estado,
        c.limite_credito,
        ROUND(COALESCE(SUM(iv.quantidade * iv.preco_unitario), 0), 2) AS total_comprado
    FROM tb_clientes c
    LEFT JOIN tb_vendas vd ON vd.cpf_cliente = c.cpf
    LEFT JOIN tb_itens_venda iv ON iv.venda_id = vd.id
    GROUP BY c.cpf, c.nome, c.estado, c.limite_credito
)
SELECT
    cpf,
    nome,
    estado,
    limite_credito,
    total_comprado,
    ROUND((total_comprado * 100.0) / NULLIF(limite_credito, 0), 2) AS percentual_utilizado,
    CASE
        WHEN total_comprado >= limite_credito * 0.80 THEN 'ALTO'
        WHEN total_comprado >= limite_credito * 0.40 THEN 'MEDIO'
        ELSE 'BAIXO'
    END AS faixa_risco
FROM consumo_cliente
ORDER BY percentual_utilizado DESC, cpf ASC;

-- @name: receita_por_embalagem_sabor
SELECT
    p.embalagem,
    p.sabor,
    COUNT(DISTINCT iv.venda_id) AS pedidos_distintos,
    SUM(iv.quantidade) AS total_unidades,
    ROUND(SUM(iv.quantidade * iv.preco_unitario), 2) AS receita_total,
    ROUND(AVG(iv.quantidade * iv.preco_unitario), 2) AS ticket_medio_item
FROM tb_produtos p
JOIN tb_itens_venda iv ON iv.produto_codigo = p.produto
GROUP BY p.embalagem, p.sabor
ORDER BY receita_total DESC, p.embalagem ASC;
