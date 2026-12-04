-- Banco fidelidade_tx: segundo banco do backup, com gatilho, procedure transacional e evento.
DROP DATABASE IF EXISTS fidelidade_tx;
CREATE DATABASE fidelidade_tx CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE fidelidade_tx;

CREATE TABLE conta (
    id_conta INT         NOT NULL AUTO_INCREMENT,
    titular  VARCHAR(60) NOT NULL,
    pontos   INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_conta PRIMARY KEY (id_conta),
    CONSTRAINT ck_conta_pontos CHECK (pontos >= 0)
);

CREATE TABLE movimento (
    id_movimento INT      NOT NULL AUTO_INCREMENT,
    id_conta     INT      NOT NULL,
    pontos       INT      NOT NULL,
    criado_em    DATETIME NOT NULL,
    CONSTRAINT pk_movimento PRIMARY KEY (id_movimento),
    CONSTRAINT fk_movimento_conta FOREIGN KEY (id_conta) REFERENCES conta (id_conta)
);

INSERT INTO conta (titular) VALUES ('Titular Exemplo A'), ('Titular Exemplo B');

DELIMITER $$
CREATE TRIGGER trg_movimento_after_insert
AFTER INSERT ON movimento
FOR EACH ROW
BEGIN
    UPDATE conta SET pontos = pontos + NEW.pontos WHERE id_conta = NEW.id_conta;
END$$

-- Transfere pontos entre contas: débito e crédito juntos ou nenhum dos dois (saldo negativo viola o CHECK).
-- As contas são bloqueadas em ordem crescente de id para duas transferências opostas não se travarem.
CREATE PROCEDURE sp_transferir_pontos(IN p_origem INT, IN p_destino INT, IN p_pontos INT, IN p_data DATETIME)
BEGIN
    DECLARE v_contas INT;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        RESIGNAL;
    END;
    IF p_pontos <= 0 OR p_origem = p_destino THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Transferência inválida';
    END IF;
    START TRANSACTION;
    SELECT COUNT(*) INTO v_contas FROM conta WHERE id_conta IN (p_origem, p_destino) FOR UPDATE;
    IF v_contas < 2 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Conta inexistente';
    END IF;
    INSERT INTO movimento (id_conta, pontos, criado_em) VALUES (p_destino, p_pontos, p_data);
    INSERT INTO movimento (id_conta, pontos, criado_em) VALUES (p_origem, -p_pontos, p_data);
    COMMIT;
END$$

CREATE EVENT ev_limpar_movimentos
ON SCHEDULE EVERY 1 MONTH STARTS '2030-01-01 03:00:00'
DO DELETE FROM movimento WHERE criado_em < NOW() - INTERVAL 1 YEAR$$
DELIMITER ;

INSERT INTO movimento (id_conta, pontos, criado_em) VALUES
    (1, 120, '2030-03-10 10:00:00'),
    (2, 80, '2030-03-11 15:30:00');
