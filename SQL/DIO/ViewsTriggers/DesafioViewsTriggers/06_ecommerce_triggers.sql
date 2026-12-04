-- Gatilhos do e-commerce: before delete (cliente) e before insert/update (colaborador).
USE ecommerce;

DELIMITER $$
-- Remoção: antes de apagar a conta, guarda os dados do cliente para não perder a informação.
CREATE TRIGGER trg_cliente_before_delete
BEFORE DELETE ON cliente
FOR EACH ROW
BEGIN
    INSERT INTO cliente_excluido (id_cliente, nome, email, cpf, criado_em, excluido_em)
    VALUES (OLD.id_cliente, OLD.nome, OLD.email, OLD.cpf, OLD.criado_em, NOW());
END$$

-- Inserção: novo colaborador recebe salário-base padrão do cargo e data de admissão quando não informados.
CREATE TRIGGER trg_colaborador_before_insert
BEFORE INSERT ON colaborador
FOR EACH ROW
BEGIN
    IF NEW.salario_base IS NULL THEN
        SET NEW.salario_base = CASE NEW.cargo WHEN 'Analista' THEN 4500.00 ELSE 2500.00 END;
    END IF;
    IF NEW.admissao IS NULL THEN
        SET NEW.admissao = CURDATE();
    END IF;
END$$

-- Atualização: salário-base não pode ser zero ou negativo, e toda mudança vai para o histórico.
CREATE TRIGGER trg_colaborador_before_update
BEFORE UPDATE ON colaborador
FOR EACH ROW
BEGIN
    IF NEW.salario_base <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salário-base deve ser maior que zero';
    END IF;
    IF NEW.salario_base <> OLD.salario_base THEN
        INSERT INTO historico_salario (id_colaborador, salario_antigo, salario_novo, alterado_em)
        VALUES (OLD.id_colaborador, OLD.salario_base, NEW.salario_base, NOW());
    END IF;
END$$
DELIMITER ;

SHOW TRIGGERS FROM ecommerce;
