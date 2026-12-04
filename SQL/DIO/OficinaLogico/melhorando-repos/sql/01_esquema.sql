-- Oficina mecânica em MySQL 8.4: as regras da narrativa são impostas pelo próprio banco.
-- Convenção: constraints usam ck_/fk_/uq_ e cada SIGNAL começa pelo nome do trigger que o disparou.
DROP DATABASE IF EXISTS oficina_segura;
CREATE DATABASE oficina_segura CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE oficina_segura;

CREATE TABLE cliente (
    id_cliente  INT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    tipo        ENUM('PF', 'PJ') NOT NULL,
    documento   VARCHAR(14) NOT NULL,
    telefone    VARCHAR(20),
    endereco    VARCHAR(255),
    CONSTRAINT uq_cliente_documento UNIQUE (documento),
    CONSTRAINT ck_cliente_documento CHECK (REGEXP_LIKE(documento, '^[0-9]+$')
        AND ((tipo = 'PF' AND CHAR_LENGTH(documento) = 11) OR (tipo = 'PJ' AND CHAR_LENGTH(documento) = 14)))
);

-- Placa no padrão antigo (ABC1234) ou Mercosul (ABC1D23).
CREATE TABLE veiculo (
    id_veiculo  INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente  INT NOT NULL,
    placa       CHAR(7) NOT NULL,
    marca       VARCHAR(45) NOT NULL,
    modelo      VARCHAR(45) NOT NULL,
    ano         SMALLINT,
    CONSTRAINT uq_veiculo_placa UNIQUE (placa),
    CONSTRAINT ck_veiculo_placa CHECK (REGEXP_LIKE(placa, '^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$', 'c')),
    CONSTRAINT ck_veiculo_ano CHECK (ano BETWEEN 1950 AND 2100),
    CONSTRAINT fk_veiculo_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
);

CREATE TABLE mecanico (
    codigo         INT AUTO_INCREMENT PRIMARY KEY,
    nome           VARCHAR(120) NOT NULL,
    endereco       VARCHAR(255) NOT NULL,
    especialidade  VARCHAR(45) NOT NULL
);

CREATE TABLE equipe (
    id_equipe  INT AUTO_INCREMENT PRIMARY KEY,
    nome       VARCHAR(45) NOT NULL,
    CONSTRAINT uq_equipe_nome UNIQUE (nome)
);

CREATE TABLE equipe_mecanico (
    id_equipe        INT,
    codigo_mecanico  INT,
    PRIMARY KEY (id_equipe, codigo_mecanico),
    CONSTRAINT fk_equipe_mecanico_equipe FOREIGN KEY (id_equipe) REFERENCES equipe (id_equipe),
    CONSTRAINT fk_equipe_mecanico_mecanico FOREIGN KEY (codigo_mecanico) REFERENCES mecanico (codigo)
);

CREATE TABLE servico_referencia (
    codigo          INT AUTO_INCREMENT PRIMARY KEY,
    descricao       VARCHAR(120) NOT NULL,
    valor_mao_obra  DECIMAL(10, 2) NOT NULL,
    CONSTRAINT uq_servico_descricao UNIQUE (descricao),
    CONSTRAINT ck_servico_valor CHECK (valor_mao_obra > 0)
);

CREATE TABLE peca (
    codigo     INT AUTO_INCREMENT PRIMARY KEY,
    descricao  VARCHAR(120) NOT NULL,
    valor      DECIMAL(10, 2) NOT NULL,
    estoque    INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_peca_descricao UNIQUE (descricao),
    CONSTRAINT ck_peca_valor CHECK (valor > 0),
    CONSTRAINT ck_peca_estoque CHECK (estoque >= 0)
);

-- Ciclo: ABERTA → AGUARDANDO_AUTORIZACAO → AUTORIZADA → EM_EXECUCAO → CONCLUIDA; CANCELADA só antes de autorizar.
-- O UNIQUE (numero, id_equipe) existe para a FK composta de os_servico.
CREATE TABLE ordem_servico (
    numero          INT AUTO_INCREMENT PRIMARY KEY,
    id_veiculo      INT NOT NULL,
    id_equipe       INT NOT NULL,
    tipo            ENUM('CONSERTO', 'REVISAO') NOT NULL,
    data_emissao    DATE NOT NULL,
    data_conclusao  DATE NOT NULL,
    valor           DECIMAL(10, 2) NOT NULL DEFAULT 0,
    status          ENUM('ABERTA', 'AGUARDANDO_AUTORIZACAO', 'AUTORIZADA', 'EM_EXECUCAO', 'CONCLUIDA', 'CANCELADA')
                    NOT NULL DEFAULT 'ABERTA',
    autorizada_em   DATETIME,
    CONSTRAINT uq_os_equipe UNIQUE (numero, id_equipe),
    CONSTRAINT ck_os_prazo CHECK (data_conclusao >= data_emissao),
    CONSTRAINT ck_os_valor CHECK (valor >= 0),
    CONSTRAINT ck_os_autorizacao CHECK ((autorizada_em IS NOT NULL) = (status IN ('AUTORIZADA', 'EM_EXECUCAO', 'CONCLUIDA'))),
    CONSTRAINT fk_os_veiculo FOREIGN KEY (id_veiculo) REFERENCES veiculo (id_veiculo),
    CONSTRAINT fk_os_equipe FOREIGN KEY (id_equipe) REFERENCES equipe (id_equipe)
);

-- id_equipe é copiado da OS: a FK (id_equipe, executado_por) só aceita mecânicos da equipe designada.
CREATE TABLE os_servico (
    numero_os       INT,
    codigo_servico  INT,
    id_equipe       INT NOT NULL,
    quantidade      INT NOT NULL DEFAULT 1,
    valor_unitario  DECIMAL(10, 2) NOT NULL DEFAULT 0,
    executado_por   INT,
    executado_em    DATETIME,
    PRIMARY KEY (numero_os, codigo_servico),
    CONSTRAINT ck_os_servico_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_os_servico_execucao CHECK ((executado_por IS NULL) = (executado_em IS NULL)),
    CONSTRAINT fk_os_servico_os FOREIGN KEY (numero_os, id_equipe) REFERENCES ordem_servico (numero, id_equipe),
    CONSTRAINT fk_os_servico_servico FOREIGN KEY (codigo_servico) REFERENCES servico_referencia (codigo),
    CONSTRAINT fk_os_servico_executor FOREIGN KEY (id_equipe, executado_por)
        REFERENCES equipe_mecanico (id_equipe, codigo_mecanico)
);

CREATE TABLE os_peca (
    numero_os       INT,
    codigo_peca     INT,
    quantidade      INT NOT NULL DEFAULT 1,
    valor_unitario  DECIMAL(10, 2) NOT NULL DEFAULT 0,
    PRIMARY KEY (numero_os, codigo_peca),
    CONSTRAINT ck_os_peca_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_os_peca_os FOREIGN KEY (numero_os) REFERENCES ordem_servico (numero),
    CONSTRAINT fk_os_peca_peca FOREIGN KEY (codigo_peca) REFERENCES peca (codigo)
);

-- Índices além das PKs, UNIQUE e FKs (planos no README).
CREATE INDEX ix_os_status_emissao ON ordem_servico (status, data_emissao);
CREATE INDEX ix_os_veiculo_emissao ON ordem_servico (id_veiculo, data_emissao);
CREATE INDEX ix_peca_estoque ON peca (estoque);

DELIMITER $$

-- Toca a OS para que trg_os_bu recalcule o valor a partir dos itens.
CREATE PROCEDURE recalcular_valor(IN p_numero INT)
BEGIN
    UPDATE ordem_servico SET valor = 0 WHERE numero = p_numero;
END$$

CREATE FUNCTION status_da_os(p_numero INT) RETURNS VARCHAR(25) READS SQL DATA
BEGIN
    RETURN (SELECT status FROM ordem_servico WHERE numero = p_numero);
END$$

-- Toda OS nasce ABERTA, sem valor e sem autorização.
CREATE TRIGGER trg_os_bi BEFORE INSERT ON ordem_servico FOR EACH ROW
BEGIN
    IF NEW.status <> 'ABERTA' OR NEW.autorizada_em IS NOT NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bi: a OS nasce ABERTA e sem autorização';
    END IF;
    SET NEW.valor = 0;
END$$

CREATE TRIGGER trg_os_bu BEFORE UPDATE ON ordem_servico FOR EACH ROW
BEGIN
    -- O valor nunca é digitado: é sempre mão de obra + peças dos itens da OS.
    SET NEW.valor = COALESCE((SELECT SUM(quantidade * valor_unitario) FROM os_servico WHERE numero_os = NEW.numero), 0)
                  + COALESCE((SELECT SUM(quantidade * valor_unitario) FROM os_peca WHERE numero_os = NEW.numero), 0);
    IF (NEW.id_veiculo <> OLD.id_veiculo OR NEW.id_equipe <> OLD.id_equipe OR NEW.tipo <> OLD.tipo)
       AND OLD.status <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bu: veículo, equipe e tipo só mudam com a OS ABERTA';
    END IF;
    IF NEW.status <> OLD.status AND NOT (
           (OLD.status = 'ABERTA' AND NEW.status IN ('AGUARDANDO_AUTORIZACAO', 'CANCELADA'))
        OR (OLD.status = 'AGUARDANDO_AUTORIZACAO' AND NEW.status IN ('AUTORIZADA', 'CANCELADA'))
        OR (OLD.status = 'AUTORIZADA' AND NEW.status = 'EM_EXECUCAO')
        OR (OLD.status = 'EM_EXECUCAO' AND NEW.status = 'CONCLUIDA')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bu: transição de status inválida';
    END IF;
    IF NEW.status = 'AGUARDANDO_AUTORIZACAO' AND OLD.status = 'ABERTA'
       AND NOT EXISTS (SELECT 1 FROM os_servico WHERE numero_os = NEW.numero) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bu: a OS precisa de ao menos um serviço';
    END IF;
    IF NEW.status = 'AUTORIZADA' AND OLD.status <> 'AUTORIZADA' THEN
        SET NEW.autorizada_em = COALESCE(NEW.autorizada_em, NOW());
    ELSEIF NOT (NEW.autorizada_em <=> OLD.autorizada_em) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bu: a autorização só é registrada pelo cliente';
    END IF;
    IF NEW.status = 'CONCLUIDA' AND OLD.status <> 'CONCLUIDA'
       AND EXISTS (SELECT 1 FROM os_servico WHERE numero_os = NEW.numero AND executado_por IS NULL) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_bu: há serviços não executados';
    END IF;
END$$

-- OS cancelada devolve as peças reservadas ao estoque.
CREATE TRIGGER trg_os_au AFTER UPDATE ON ordem_servico FOR EACH ROW
BEGIN
    IF NEW.status = 'CANCELADA' AND OLD.status <> 'CANCELADA' THEN
        UPDATE peca p JOIN os_peca op ON op.codigo_peca = p.codigo
           SET p.estoque = p.estoque + op.quantidade
         WHERE op.numero_os = NEW.numero;
    END IF;
END$$

-- Serviços: preço copiado da tabela de referência; orçamento só muda durante a avaliação (ABERTA).
CREATE TRIGGER trg_os_servico_bi BEFORE INSERT ON os_servico FOR EACH ROW
BEGIN
    IF status_da_os(NEW.numero_os) <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bi: itens só entram com a OS ABERTA';
    END IF;
    IF NEW.executado_por IS NOT NULL OR NEW.executado_em IS NOT NULL THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bi: serviço entra no orçamento sem execução';
    END IF;
    SET NEW.id_equipe = (SELECT id_equipe FROM ordem_servico WHERE numero = NEW.numero_os);
    SET NEW.valor_unitario = (SELECT valor_mao_obra FROM servico_referencia WHERE codigo = NEW.codigo_servico);
END$$

CREATE TRIGGER trg_os_servico_bu BEFORE UPDATE ON os_servico FOR EACH ROW
BEGIN
    IF NEW.numero_os <> OLD.numero_os OR NEW.id_equipe <> OLD.id_equipe THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bu: o serviço não troca de OS';
    END IF;
    IF NEW.codigo_servico <> OLD.codigo_servico OR NEW.quantidade <> OLD.quantidade THEN
        IF status_da_os(NEW.numero_os) <> 'ABERTA' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bu: orçamento só muda com a OS ABERTA';
        END IF;
        SET NEW.valor_unitario = (SELECT valor_mao_obra FROM servico_referencia WHERE codigo = NEW.codigo_servico);
    ELSE
        SET NEW.valor_unitario = OLD.valor_unitario;
    END IF;
    IF NOT (NEW.executado_por <=> OLD.executado_por AND NEW.executado_em <=> OLD.executado_em) THEN
        IF OLD.executado_por IS NOT NULL THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bu: execução registrada não muda';
        END IF;
        IF status_da_os(NEW.numero_os) <> 'EM_EXECUCAO' THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bu: execução só com a OS EM_EXECUCAO';
        END IF;
    END IF;
END$$

CREATE TRIGGER trg_os_servico_bd BEFORE DELETE ON os_servico FOR EACH ROW
BEGIN
    IF status_da_os(OLD.numero_os) <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_servico_bd: itens só saem com a OS ABERTA';
    END IF;
END$$

CREATE TRIGGER trg_os_servico_ai AFTER INSERT ON os_servico FOR EACH ROW CALL recalcular_valor(NEW.numero_os)$$
CREATE TRIGGER trg_os_servico_au AFTER UPDATE ON os_servico FOR EACH ROW CALL recalcular_valor(NEW.numero_os)$$
CREATE TRIGGER trg_os_servico_ad AFTER DELETE ON os_servico FOR EACH ROW CALL recalcular_valor(OLD.numero_os)$$

-- Peças: preço copiado do cadastro e baixa no estoque ao entrar no orçamento.
CREATE TRIGGER trg_os_peca_bi BEFORE INSERT ON os_peca FOR EACH ROW
BEGIN
    IF status_da_os(NEW.numero_os) <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bi: itens só entram com a OS ABERTA';
    END IF;
    IF (SELECT estoque FROM peca WHERE codigo = NEW.codigo_peca) < NEW.quantidade THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bi: estoque insuficiente';
    END IF;
    SET NEW.valor_unitario = (SELECT valor FROM peca WHERE codigo = NEW.codigo_peca);
    UPDATE peca SET estoque = estoque - NEW.quantidade WHERE codigo = NEW.codigo_peca;
END$$

CREATE TRIGGER trg_os_peca_bu BEFORE UPDATE ON os_peca FOR EACH ROW
BEGIN
    IF NEW.numero_os <> OLD.numero_os OR NEW.codigo_peca <> OLD.codigo_peca THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bu: remova o item e inclua outro';
    END IF;
    IF status_da_os(NEW.numero_os) <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bu: orçamento só muda com a OS ABERTA';
    END IF;
    IF (SELECT estoque FROM peca WHERE codigo = NEW.codigo_peca) < NEW.quantidade - OLD.quantidade THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bu: estoque insuficiente';
    END IF;
    SET NEW.valor_unitario = OLD.valor_unitario;
    UPDATE peca SET estoque = estoque - (NEW.quantidade - OLD.quantidade) WHERE codigo = NEW.codigo_peca;
END$$

CREATE TRIGGER trg_os_peca_bd BEFORE DELETE ON os_peca FOR EACH ROW
BEGIN
    IF status_da_os(OLD.numero_os) <> 'ABERTA' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_os_peca_bd: itens só saem com a OS ABERTA';
    END IF;
    UPDATE peca SET estoque = estoque + OLD.quantidade WHERE codigo = OLD.codigo_peca;
END$$

CREATE TRIGGER trg_os_peca_ai AFTER INSERT ON os_peca FOR EACH ROW CALL recalcular_valor(NEW.numero_os)$$
CREATE TRIGGER trg_os_peca_au AFTER UPDATE ON os_peca FOR EACH ROW CALL recalcular_valor(NEW.numero_os)$$
CREATE TRIGGER trg_os_peca_ad AFTER DELETE ON os_peca FOR EACH ROW CALL recalcular_valor(OLD.numero_os)$$

DELIMITER ;

-- OS com cliente, veículo, equipe e a composição do valor.
CREATE VIEW vw_os_resumo AS
SELECT os.numero, c.nome AS cliente, v.placa, e.nome AS equipe, os.tipo, os.status,
       os.data_emissao, os.data_conclusao,
       COALESCE((SELECT SUM(quantidade * valor_unitario) FROM os_servico WHERE numero_os = os.numero), 0) AS mao_obra,
       COALESCE((SELECT SUM(quantidade * valor_unitario) FROM os_peca WHERE numero_os = os.numero), 0) AS pecas,
       os.valor
FROM ordem_servico os
JOIN veiculo v ON v.id_veiculo = os.id_veiculo
JOIN cliente c ON c.id_cliente = v.id_cliente
JOIN equipe e ON e.id_equipe = os.id_equipe;

-- Serviços executados e mão de obra por mecânico.
CREATE VIEW vw_produtividade_mecanico AS
SELECT m.codigo, m.nome, m.especialidade,
       COUNT(s.executado_por) AS servicos_executados,
       COALESCE(SUM(s.quantidade * s.valor_unitario), 0) AS mao_obra
FROM mecanico m
LEFT JOIN os_servico s ON s.executado_por = m.codigo
GROUP BY m.codigo, m.nome, m.especialidade;

-- Estoque livre e quanto está reservado em OS que ainda não terminaram.
CREATE VIEW vw_estoque_peca AS
SELECT p.codigo, p.descricao, p.estoque AS disponivel,
       COALESCE(SUM(CASE WHEN os.status IN ('ABERTA', 'AGUARDANDO_AUTORIZACAO', 'AUTORIZADA', 'EM_EXECUCAO')
                         THEN op.quantidade END), 0) AS reservado
FROM peca p
LEFT JOIN os_peca op ON op.codigo_peca = p.codigo
LEFT JOIN ordem_servico os ON os.numero = op.numero_os
GROUP BY p.codigo, p.descricao, p.estoque;
