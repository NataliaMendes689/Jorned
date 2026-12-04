-- Chamadas de exemplo das duas procedures, uma por ação, com a contagem devolvida em p_linhas.
USE universidade_segura;
CALL sp_gerenciar_aluno(4, NULL, 'Elisa Fonseca', 'Elisa.Fonseca@universidade.exemplo', 1, @linhas);
CALL sp_gerenciar_aluno(2, 2, 'Bruno Teles', 'bruno.teles@universidade.exemplo', 1, @linhas);
CALL sp_gerenciar_aluno(3, 4, NULL, NULL, NULL, @linhas);
CALL sp_gerenciar_aluno(1, NULL, NULL, NULL, NULL, @linhas);
SELECT @linhas AS alunos_listados;

USE ecommerce_seguro;
CALL sp_gerenciar_produto(4, NULL, 'Mochila urbana', 'Acessórios', 149.00, 25, @linhas);
CALL sp_gerenciar_produto(2, 2, 'Fone sem fio', 'Eletrônicos', 179.00, 12, @linhas);
CALL sp_gerenciar_produto(3, 4, NULL, NULL, NULL, NULL, @linhas);
CALL sp_gerenciar_produto(1, NULL, NULL, 'Casa', NULL, NULL, @linhas);
SELECT @linhas AS produtos_listados;
