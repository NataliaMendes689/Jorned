-- E-commerce com gatilhos: arquivo de contas excluídas e controle do salário-base dos colaboradores.
DROP DATABASE IF EXISTS ecommerce_gatilhos;
CREATE DATABASE ecommerce_gatilhos CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce_gatilhos;

CREATE TABLE cliente (
    id_cliente INT         NOT NULL AUTO_INCREMENT,
    nome       VARCHAR(60) NOT NULL,
    email      VARCHAR(80) NOT NULL,
    cpf        CHAR(11)    NOT NULL,
    criado_em  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_cliente PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_email UNIQUE (email),
    CONSTRAINT uq_cliente_cpf UNIQUE (cpf)
);

-- Sem FK para cliente de propósito: o registro precisa sobreviver à exclusão da conta.
CREATE TABLE cliente_arquivo (
    id_arquivo  INT          NOT NULL AUTO_INCREMENT,
    id_cliente  INT          NOT NULL,
    nome        VARCHAR(60)  NOT NULL,
    email       VARCHAR(80)  NOT NULL,
    cpf         CHAR(11)     NOT NULL,
    criado_em   DATETIME(6)  NOT NULL,
    excluido_em DATETIME(6)  NOT NULL,
    excluido_por VARCHAR(288) NOT NULL,
    CONSTRAINT pk_cliente_arquivo PRIMARY KEY (id_arquivo)
);

CREATE TABLE cargo (
    nome          VARCHAR(30)   NOT NULL,
    salario_piso  DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_cargo PRIMARY KEY (nome),
    CONSTRAINT ck_cargo_piso CHECK (salario_piso > 0)
);

CREATE TABLE colaborador (
    id_colaborador INT           NOT NULL AUTO_INCREMENT,
    nome           VARCHAR(60)   NOT NULL,
    cargo          VARCHAR(30)   NOT NULL,
    salario_base   DECIMAL(10,2) NOT NULL,
    admissao       DATE          NOT NULL,
    CONSTRAINT pk_colaborador PRIMARY KEY (id_colaborador),
    CONSTRAINT fk_colaborador_cargo FOREIGN KEY (cargo) REFERENCES cargo (nome)
);

CREATE TABLE salario_historico (
    id_historico   INT           NOT NULL AUTO_INCREMENT,
    id_colaborador INT           NOT NULL,
    salario_antigo DECIMAL(10,2),
    salario_novo   DECIMAL(10,2) NOT NULL,
    alterado_em    DATETIME(6)   NOT NULL,
    CONSTRAINT pk_salario_historico PRIMARY KEY (id_historico),
    CONSTRAINT fk_salario_historico_colaborador FOREIGN KEY (id_colaborador) REFERENCES colaborador (id_colaborador)
);

DELIMITER $$
-- Exclusão de conta: copia o cliente para cliente_arquivo com data/hora e usuário que excluiu.
CREATE TRIGGER trg_cliente_before_delete
BEFORE DELETE ON cliente
FOR EACH ROW
BEGIN
    INSERT INTO cliente_arquivo (id_cliente, nome, email, cpf, criado_em, excluido_em, excluido_por)
    VALUES (OLD.id_cliente, OLD.nome, OLD.email, OLD.cpf, OLD.criado_em, NOW(6), CURRENT_USER());
END$$

-- Novo colaborador: sem salário recebe o piso do cargo; abaixo do piso é recusado; admissão padrão é hoje.
CREATE TRIGGER trg_colaborador_before_insert
BEFORE INSERT ON colaborador
FOR EACH ROW
BEGIN
    DECLARE v_piso DECIMAL(10,2);
    SELECT salario_piso INTO v_piso FROM cargo WHERE nome = NEW.cargo;
    IF v_piso IS NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Cargo inexistente';
    END IF;
    IF NEW.salario_base IS NULL THEN
        SET NEW.salario_base = v_piso;
    ELSEIF NEW.salario_base < v_piso THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salário-base abaixo do piso do cargo';
    END IF;
    SET NEW.admissao = COALESCE(NEW.admissao, CURDATE());
END$$

-- Atualização do salário-base: recusa valor não positivo e redução; registra cada mudança.
CREATE TRIGGER trg_colaborador_before_update
BEFORE UPDATE ON colaborador
FOR EACH ROW
BEGIN
    IF NEW.salario_base <= 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salário-base deve ser maior que zero';
    ELSEIF NEW.salario_base < OLD.salario_base THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Redução de salário-base não permitida';
    ELSEIF NEW.salario_base > OLD.salario_base THEN
        INSERT INTO salario_historico (id_colaborador, salario_antigo, salario_novo, alterado_em)
        VALUES (OLD.id_colaborador, OLD.salario_base, NEW.salario_base, NOW(6));
    END IF;
END$$
DELIMITER ;

INSERT INTO cargo (nome, salario_piso) VALUES ('Atendente', 2500.00), ('Estoquista', 2700.00), ('Analista', 4500.00);
INSERT INTO cliente (nome, email, cpf) VALUES
    ('Cliente Exemplo A', 'cliente.a@exemplo.com', '00000000001'),
    ('Cliente Exemplo B', 'cliente.b@exemplo.com', '00000000002'),
    ('Cliente Exemplo C', 'cliente.c@exemplo.com', '00000000003');
INSERT INTO colaborador (nome, cargo, salario_base, admissao) VALUES
    ('Colaborador Um',   'Atendente',  2800.00, '2020-02-01'),
    ('Colaborador Dois', 'Estoquista', 3100.00, '2021-07-15'),
    ('Colaborador Três', 'Analista',   5200.00, '2019-11-04');
