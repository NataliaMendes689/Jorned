-- Consultas nomeadas sobre o banco endurecido: as do desafio e outras com CTE e window functions.
USE oficina_segura;

-- @name: os_por_cliente
-- Pergunta: quantas OS cada cliente abriu e quanto já faturou em OS concluídas?
SELECT c.id_cliente, c.nome, COUNT(os.numero) AS ordens,
       COALESCE(SUM(CASE WHEN os.status = 'CONCLUIDA' THEN os.valor END), 0) AS faturado
FROM cliente c
LEFT JOIN veiculo v ON v.id_cliente = c.id_cliente
LEFT JOIN ordem_servico os ON os.id_veiculo = v.id_veiculo
GROUP BY c.id_cliente, c.nome
ORDER BY ordens DESC, c.nome;

-- @name: composicao_do_valor
-- Pergunta: como o valor de cada OS se divide entre mão de obra e peças?
SELECT numero, mao_obra, pecas, valor, ROUND(100 * pecas / valor, 1) AS pct_pecas
FROM vw_os_resumo
ORDER BY numero;

-- @name: os_aguardando_cliente
-- Pergunta: que orçamentos esperam a autorização do cliente?
SELECT numero, cliente, placa, equipe, valor
FROM vw_os_resumo
WHERE status = 'AGUARDANDO_AUTORIZACAO';

-- @name: servicos_pendentes
-- Pergunta: nas OS autorizadas ou em execução, que serviços faltam executar?
SELECT os.numero, os.status, sr.descricao
FROM os_servico s
JOIN ordem_servico os ON os.numero = s.numero_os
JOIN servico_referencia sr ON sr.codigo = s.codigo_servico
WHERE os.status IN ('AUTORIZADA', 'EM_EXECUCAO') AND s.executado_por IS NULL
ORDER BY os.numero;

-- @name: equipes_e_mecanicos
-- Pergunta: quem faz parte de cada equipe?
SELECT e.nome AS equipe, GROUP_CONCAT(m.nome ORDER BY m.nome SEPARATOR ', ') AS mecanicos
FROM equipe e
JOIN equipe_mecanico em ON em.id_equipe = e.id_equipe
JOIN mecanico m ON m.codigo = em.codigo_mecanico
GROUP BY e.nome
ORDER BY e.nome;

-- @name: mecanicos_produtivos
-- Pergunta: quais mecânicos executaram dois ou mais serviços?
SELECT nome, servicos_executados, mao_obra
FROM vw_produtividade_mecanico
WHERE servicos_executados >= 2
ORDER BY servicos_executados DESC, nome;

-- @name: estoque_critico
-- Pergunta: que peças têm menos de 3 unidades livres, e quantas estão presas em OS em andamento?
SELECT descricao, disponivel, reservado
FROM vw_estoque_peca
WHERE disponivel < 3
ORDER BY disponivel, descricao;

-- @name: ranking_clientes
-- Pergunta: quais clientes mais faturaram em OS concluídas, e qual a fatia de cada um?
WITH faturamento AS (
    SELECT cliente, SUM(valor) AS total
    FROM vw_os_resumo
    WHERE status = 'CONCLUIDA'
    GROUP BY cliente
)
SELECT RANK() OVER (ORDER BY total DESC) AS posicao, cliente, total,
       ROUND(100 * total / SUM(total) OVER (), 2) AS pct
FROM faturamento
ORDER BY posicao, cliente;

-- @name: faturamento_acumulado
-- Pergunta: como o faturamento das OS concluídas acumula, e quantos dias separam uma entrega da anterior?
SELECT numero, data_conclusao, valor,
       SUM(valor) OVER (ORDER BY data_conclusao, numero) AS acumulado,
       DATEDIFF(data_conclusao, LAG(data_conclusao) OVER (ORDER BY data_conclusao, numero)) AS dias_desde_anterior
FROM ordem_servico
WHERE status = 'CONCLUIDA'
ORDER BY data_conclusao, numero;

-- @name: ultima_os_por_veiculo
-- Pergunta: qual foi a última OS de cada veículo atendido?
WITH ordenadas AS (
    SELECT v.placa, os.numero, os.data_emissao, os.status,
           ROW_NUMBER() OVER (PARTITION BY os.id_veiculo ORDER BY os.data_emissao DESC, os.numero DESC) AS n
    FROM ordem_servico os
    JOIN veiculo v ON v.id_veiculo = os.id_veiculo
)
SELECT placa, numero, data_emissao, status
FROM ordenadas
WHERE n = 1
ORDER BY placa;

-- @name: participacao_servicos
-- Pergunta: que serviços respondem por mais de 20% da mão de obra executada?
WITH executado AS (
    SELECT sr.descricao, SUM(s.quantidade * s.valor_unitario) AS mao_obra
    FROM os_servico s
    JOIN servico_referencia sr ON sr.codigo = s.codigo_servico
    WHERE s.executado_por IS NOT NULL
    GROUP BY sr.descricao
),
participacao AS (
    SELECT descricao, mao_obra, ROUND(100 * mao_obra / SUM(mao_obra) OVER (), 2) AS pct
    FROM executado
)
SELECT descricao, mao_obra, pct
FROM participacao
WHERE pct > 20
ORDER BY pct DESC;

-- @name: tempo_ate_autorizacao
-- Pergunta: quantas horas cada cliente levou para autorizar, comparado à média da equipe?
SELECT os.numero, e.nome AS equipe,
       TIMESTAMPDIFF(HOUR, os.data_emissao, os.autorizada_em) AS horas,
       ROUND(AVG(TIMESTAMPDIFF(HOUR, os.data_emissao, os.autorizada_em)) OVER (PARTITION BY os.id_equipe), 1) AS media_equipe
FROM ordem_servico os
JOIN equipe e ON e.id_equipe = os.id_equipe
WHERE os.autorizada_em IS NOT NULL
ORDER BY os.numero;
