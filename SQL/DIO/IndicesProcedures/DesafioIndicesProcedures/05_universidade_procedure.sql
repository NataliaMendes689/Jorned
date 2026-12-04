-- Parte 2 (universidade): uma procedure que seleciona, atualiza, remove ou insere alunos conforme a variável de controle.
DROP DATABASE IF EXISTS universidade;
CREATE DATABASE universidade CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE universidade;

CREATE TABLE curso (
    id_curso INT         NOT NULL AUTO_INCREMENT,
    nome     VARCHAR(60) NOT NULL,
    CONSTRAINT pk_curso PRIMARY KEY (id_curso),
    CONSTRAINT uq_curso_nome UNIQUE (nome)
);

CREATE TABLE aluno (
    id_aluno INT          NOT NULL AUTO_INCREMENT,
    nome     VARCHAR(60)  NOT NULL,
    email    VARCHAR(100) NOT NULL,
    id_curso INT          NOT NULL,
    CONSTRAINT pk_aluno PRIMARY KEY (id_aluno),
    CONSTRAINT uq_aluno_email UNIQUE (email),
    CONSTRAINT fk_aluno_curso FOREIGN KEY (id_curso) REFERENCES curso (id_curso)
);

INSERT INTO curso (nome) VALUES ('Engenharia de Dados'), ('Ciência da Computação'), ('Design de Interação');
INSERT INTO aluno (nome, email, id_curso) VALUES
    ('Aline Barros',  'aline.barros@universidade.exemplo',  1),
    ('Bruno Teles',   'bruno.teles@universidade.exemplo',   2),
    ('Celina Rocha',  'celina.rocha@universidade.exemplo',  2),
    ('Davi Monteiro', 'davi.monteiro@universidade.exemplo', 3);

-- Variável de controle p_acao: 1 = select, 2 = update, 3 = delete, 4 = insert.
-- Os demais parâmetros recebem os dados; no select, p_id_aluno NULL lista todos.
DELIMITER $$
CREATE PROCEDURE sp_gerenciar_aluno(
    IN p_acao     INT,
    IN p_id_aluno INT,
    IN p_nome     VARCHAR(60),
    IN p_email    VARCHAR(100),
    IN p_id_curso INT
)
BEGIN
    CASE p_acao
        WHEN 1 THEN
            SELECT a.id_aluno, a.nome, a.email, c.nome AS curso
            FROM aluno a JOIN curso c ON c.id_curso = a.id_curso
            WHERE p_id_aluno IS NULL OR a.id_aluno = p_id_aluno
            ORDER BY a.id_aluno;
        WHEN 2 THEN
            UPDATE aluno
            SET nome = p_nome, email = p_email, id_curso = p_id_curso
            WHERE id_aluno = p_id_aluno;
        WHEN 3 THEN
            DELETE FROM aluno WHERE id_aluno = p_id_aluno;
        WHEN 4 THEN
            INSERT INTO aluno (nome, email, id_curso) VALUES (p_nome, p_email, p_id_curso);
        ELSE
            SELECT 'Ação inválida: use 1 (select), 2 (update), 3 (delete) ou 4 (insert)' AS mensagem;
    END CASE;
END$$
DELIMITER ;

-- Chamadas de exemplo, uma por ação.
CALL sp_gerenciar_aluno(4, NULL, 'Elisa Fonseca', 'elisa.fonseca@universidade.exemplo', 1);
CALL sp_gerenciar_aluno(2, 2, 'Bruno Teles', 'bruno.teles@universidade.exemplo', 1);
CALL sp_gerenciar_aluno(3, 4, NULL, NULL, NULL);
CALL sp_gerenciar_aluno(1, NULL, NULL, NULL, NULL);
CALL sp_gerenciar_aluno(9, NULL, NULL, NULL, NULL);
