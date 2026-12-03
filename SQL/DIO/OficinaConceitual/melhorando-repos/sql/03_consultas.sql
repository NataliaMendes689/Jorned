-- Perguntas de negócio; cada consulta tem um nome usado pelos testes.
SET search_path TO oficina;

-- @name: valor_das_os
SELECT os.numero, v.placa, os.status::text, os.valor,
       (SELECT sum(quantidade * valor_unitario) FROM os_servico WHERE numero_os = os.numero) AS mao_de_obra,
       coalesce((SELECT sum(quantidade * valor_unitario) FROM os_peca WHERE numero_os = os.numero), 0) AS pecas
FROM ordem_servico os
JOIN veiculo v USING (id_veiculo)
ORDER BY os.numero;

-- @name: servicos_por_mecanico
SELECT m.nome, count(s.*) AS servicos_executados
FROM mecanico m
LEFT JOIN os_servico s ON s.executado_por = m.codigo
GROUP BY m.codigo, m.nome
ORDER BY servicos_executados DESC, m.nome;

-- @name: os_aguardando_cliente
SELECT os.numero, c.nome AS cliente, c.telefone, os.valor
FROM ordem_servico os
JOIN veiculo v USING (id_veiculo)
JOIN cliente c USING (id_cliente)
WHERE os.status = 'AGUARDANDO_AUTORIZACAO'
ORDER BY os.numero;
