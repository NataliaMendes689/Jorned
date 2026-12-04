-- Universidade: alunos e cursos, com a procedure de manutenção de alunos endurecida.
DROP DATABASE IF EXISTS universidade_segura;
CREATE DATABASE universidade_segura CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE universidade_segura;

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

-- p_acao: 1 select, 2 update, 3 delete, 4 insert. p_linhas devolve as linhas lidas ou afetadas.
-- Toda validação usa SIGNAL SQLSTATE '45000' com a mensagem iniciando pelo nome da procedure;
-- qualquer erro desfaz a transação (EXIT HANDLER com ROLLBACK + RESIGNAL).
DELIMITER $$
CREATE PROCEDURE sp_gerenciar_aluno(
    IN  p_acao     INT,
    IN  p_id_aluno INT,
    IN  p_nome     VARCHAR(60),
    IN  p_email    VARCHAR(100),
    IN  p_id_curso INT,
    OUT p_linhas   INT
)
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;

    SET p_linhas = 0;
    IF p_acao IS NULL OR p_acao NOT IN (1, 2, 3, 4) THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'sp_gerenciar_aluno: ação inválida (1 select, 2 update, 3 delete, 4 insert)';
    END IF;
    IF p_acao IN (2, 3) AND NOT EXISTS (SELECT 1 FROM aluno WHERE id_aluno = p_id_aluno) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'sp_gerenciar_aluno: aluno não encontrado';
    END IF;
    IF p_acao IN (2, 4) THEN
        IF COALESCE(TRIM(p_nome), '') = '' OR NOT COALESCE(p_email REGEXP '^[^@ ]+@[^@ ]+\\.[^@ ]+$', FALSE) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'sp_gerenciar_aluno: nome e e-mail válidos são obrigatórios';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM curso WHERE id_curso = p_id_curso) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'sp_gerenciar_aluno: curso inexistente';
        END IF;
    END IF;

    START TRANSACTION;
    CASE p_acao
        WHEN 1 THEN
            SELECT COUNT(*) INTO p_linhas FROM aluno WHERE p_id_aluno IS NULL OR id_aluno = p_id_aluno;
            SELECT a.id_aluno, a.nome, a.email, c.nome AS curso
            FROM aluno a JOIN curso c ON c.id_curso = a.id_curso
            WHERE p_id_aluno IS NULL OR a.id_aluno = p_id_aluno
            ORDER BY a.id_aluno;
        WHEN 2 THEN
            UPDATE aluno SET nome = TRIM(p_nome), email = LOWER(p_email), id_curso = p_id_curso
            WHERE id_aluno = p_id_aluno;
            SET p_linhas = 1;
        WHEN 3 THEN
            DELETE FROM aluno WHERE id_aluno = p_id_aluno;
            SET p_linhas = ROW_COUNT();
        ELSE
            INSERT INTO aluno (nome, email, id_curso) VALUES (TRIM(p_nome), LOWER(p_email), p_id_curso);
            SET p_linhas = ROW_COUNT();
    END CASE;
    COMMIT;
END$$
DELIMITER ;
