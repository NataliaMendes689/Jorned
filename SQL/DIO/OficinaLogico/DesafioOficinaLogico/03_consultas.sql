-- Consultas do desafio: cada uma responde a uma pergunta da oficina e indica as cláusulas usadas.
USE oficina;

-- @name: clientes
-- Pergunta: quem são os clientes da oficina?
-- Cláusulas: SELECT simples.
SELECT id_cliente, nome, tipo, documento
FROM cliente;

-- @name: servicos_acima_de_150
-- Pergunta: quais serviços da tabela de referência custam mais de R$ 150 de mão de obra?
-- Cláusulas: WHERE.
SELECT descricao, valor_mao_obra
FROM servico_referencia
WHERE valor_mao_obra > 150;

-- @name: pecas_para_repor
-- Pergunta: quais peças estão com menos de 5 unidades em estoque, da mais crítica para a menos crítica?
-- Cláusulas: WHERE, ORDER BY com desempate.
SELECT descricao, estoque
FROM peca
WHERE estoque < 5
ORDER BY estoque, descricao;

-- @name: ordens_por_prazo
-- Pergunta: qual a fila de OS por data de entrega prevista, e quantos dias cada uma tem de prazo?
-- Cláusulas: atributo derivado (DATEDIFF), ORDER BY.
SELECT numero, status, data_emissao, data_conclusao,
       DATEDIFF(data_conclusao, data_emissao) AS dias_de_prazo
FROM ordem_servico
ORDER BY data_conclusao, numero;

-- @name: valor_derivado_da_os
-- Pergunta: quanto cada OS soma de mão de obra e de peças, e o valor registrado bate com essa soma?
-- Cláusulas: atributos derivados (quantidade * valor, soma, CASE), subconsultas agregadas, LEFT JOIN, ORDER BY.
SELECT os.numero,
       COALESCE(s.mao_obra, 0) AS mao_obra,
       COALESCE(p.pecas, 0) AS pecas,
       COALESCE(s.mao_obra, 0) + COALESCE(p.pecas, 0) AS total_calculado,
       os.valor AS valor_registrado,
       CASE WHEN os.valor = COALESCE(s.mao_obra, 0) + COALESCE(p.pecas, 0) THEN 'OK' ELSE 'DIVERGENTE' END AS conferencia
FROM ordem_servico os
LEFT JOIN (SELECT numero_os, SUM(quantidade * valor_unitario) AS mao_obra FROM os_servico GROUP BY numero_os) s
       ON s.numero_os = os.numero
LEFT JOIN (SELECT numero_os, SUM(quantidade * valor_unitario) AS pecas FROM os_peca GROUP BY numero_os) p
       ON p.numero_os = os.numero
ORDER BY os.numero;

-- @name: os_por_cliente
-- Pergunta: quantas OS cada cliente já abriu, contando todos os veículos dele?
-- Cláusulas: LEFT JOIN de três tabelas (inclui quem nunca abriu OS), GROUP BY, ORDER BY.
SELECT c.id_cliente, c.nome, COUNT(DISTINCT v.id_veiculo) AS veiculos, COUNT(os.numero) AS ordens
FROM cliente c
LEFT JOIN veiculo v ON v.id_cliente = c.id_cliente
LEFT JOIN ordem_servico os ON os.id_veiculo = v.id_veiculo
GROUP BY c.id_cliente, c.nome
ORDER BY ordens DESC, c.nome;

-- @name: clientes_recorrentes
-- Pergunta: quais clientes voltaram à oficina (mais de uma OS)?
-- Cláusulas: JOIN, GROUP BY, HAVING.
SELECT c.nome, COUNT(*) AS ordens
FROM cliente c
JOIN veiculo v ON v.id_cliente = c.id_cliente
JOIN ordem_servico os ON os.id_veiculo = v.id_veiculo
GROUP BY c.nome
HAVING COUNT(*) > 1
ORDER BY c.nome;

-- @name: faturamento_por_tipo
-- Pergunta: entre as OS concluídas, que tipo de atendimento faturou mais de R$ 500?
-- Cláusulas: WHERE + GROUP BY + HAVING, atributo derivado (ticket médio).
SELECT tipo, COUNT(*) AS ordens, SUM(valor) AS faturamento, ROUND(AVG(valor), 2) AS ticket_medio
FROM ordem_servico
WHERE status = 'CONCLUIDA'
GROUP BY tipo
HAVING SUM(valor) > 500;

-- @name: mecanicos_que_mais_executaram
-- Pergunta: quais mecânicos executaram pelo menos dois serviços, e quanto de mão de obra eles somam?
-- Cláusulas: JOIN, atributo derivado, GROUP BY, HAVING, ORDER BY.
SELECT m.nome, m.especialidade, COUNT(*) AS servicos, SUM(s.quantidade * s.valor_unitario) AS mao_obra
FROM mecanico m
JOIN os_servico s ON s.executado_por = m.codigo
GROUP BY m.codigo, m.nome, m.especialidade
HAVING COUNT(*) >= 2
ORDER BY servicos DESC, m.nome;

-- @name: equipes_e_mecanicos
-- Pergunta: quem faz parte de cada equipe?
-- Cláusulas: JOIN da tabela associativa N:N, GROUP_CONCAT, ORDER BY.
SELECT e.nome AS equipe, GROUP_CONCAT(m.nome ORDER BY m.nome SEPARATOR ', ') AS mecanicos
FROM equipe e
JOIN equipe_mecanico em ON em.id_equipe = e.id_equipe
JOIN mecanico m ON m.codigo = em.codigo_mecanico
GROUP BY e.nome
ORDER BY e.nome;

-- @name: os_aguardando_cliente
-- Pergunta: que orçamentos estão esperando a autorização do cliente, e com quem falar?
-- Cláusulas: JOIN de quatro tabelas, WHERE.
SELECT os.numero, c.nome AS cliente, c.telefone, v.placa, e.nome AS equipe, os.valor
FROM ordem_servico os
JOIN veiculo v ON v.id_veiculo = os.id_veiculo
JOIN cliente c ON c.id_cliente = v.id_cliente
JOIN equipe e ON e.id_equipe = os.id_equipe
WHERE os.status = 'AGUARDANDO_AUTORIZACAO';

-- @name: servicos_pendentes
-- Pergunta: nas OS já autorizadas, que serviços ainda não foram executados?
-- Cláusulas: JOIN, WHERE com IN e IS NULL, ORDER BY.
SELECT os.numero, os.status, sr.descricao, v.placa
FROM os_servico s
JOIN ordem_servico os ON os.numero = s.numero_os
JOIN servico_referencia sr ON sr.codigo = s.codigo_servico
JOIN veiculo v ON v.id_veiculo = os.id_veiculo
WHERE os.status IN ('AUTORIZADA', 'EM_EXECUCAO') AND s.executado_por IS NULL
ORDER BY os.numero;

-- @name: pecas_mais_usadas
-- Pergunta: quais peças saíram mais nas OS concluídas, e quanto renderam?
-- Cláusulas: JOIN, WHERE, atributo derivado (receita), GROUP BY, ORDER BY.
SELECT pc.descricao, SUM(op.quantidade) AS unidades, SUM(op.quantidade * op.valor_unitario) AS receita
FROM os_peca op
JOIN peca pc ON pc.codigo = op.codigo_peca
JOIN ordem_servico os ON os.numero = op.numero_os
WHERE os.status = 'CONCLUIDA'
GROUP BY pc.descricao
ORDER BY unidades DESC, pc.descricao;

-- @name: veiculos_sem_os
-- Pergunta: algum veículo cadastrado nunca passou por uma OS?
-- Cláusulas: JOIN, WHERE NOT EXISTS.
SELECT v.placa, v.modelo, c.nome AS cliente
FROM veiculo v
JOIN cliente c ON c.id_cliente = v.id_cliente
WHERE NOT EXISTS (SELECT 1 FROM ordem_servico os WHERE os.id_veiculo = v.id_veiculo);
