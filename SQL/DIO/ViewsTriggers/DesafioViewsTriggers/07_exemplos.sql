-- Comandos de exemplo que disparam os gatilhos.
USE ecommerce;

-- Cliente B exclui a conta: os dados ficam em cliente_excluido.
DELETE FROM cliente WHERE id_cliente = 2;
SELECT * FROM cliente_excluido;

-- Novo colaborador sem salário nem admissão: o gatilho preenche os padrões.
INSERT INTO colaborador (nome, cargo) VALUES ('Colaborador Quatro', 'Atendente');

-- Reajuste de 10% no salário-base dos atendentes: cada mudança vai para o histórico.
UPDATE colaborador SET salario_base = salario_base * 1.10 WHERE cargo = 'Atendente';
SELECT * FROM colaborador;
SELECT * FROM historico_salario;
