-- E-commerce lógico endurecido em MySQL 8.4: toda regra do desafio é imposta pelo próprio banco.
-- Convenção: constraints usam ck_/fk_/uq_ e cada SIGNAL começa pelo nome do trigger que o disparou.
DROP DATABASE IF EXISTS ecommerce_seguro;
CREATE DATABASE ecommerce_seguro CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce_seguro;

DELIMITER $$

-- Dígitos verificadores (módulo 11) de CPF (11 dígitos) e CNPJ (14 dígitos).
CREATE FUNCTION documento_valido(doc VARCHAR(14)) RETURNS BOOLEAN DETERMINISTIC NO SQL
BEGIN
    DECLARE n INT DEFAULT CHAR_LENGTH(doc);
    DECLARE passo INT DEFAULT 1;
    DECLARE tamanho, i, soma, dv INT;
    IF doc IS NULL OR NOT REGEXP_LIKE(doc, '^[0-9]+$') OR n NOT IN (11, 14) OR REPLACE(doc, LEFT(doc, 1), '') = '' THEN
        RETURN FALSE;
    END IF;
    WHILE passo <= 2 DO
        SET tamanho = n - 3 + passo, soma = 0, i = 1;
        WHILE i <= tamanho DO
            SET soma = soma + CAST(SUBSTRING(doc, i, 1) AS UNSIGNED)
                * IF(n = 11, tamanho - i + 2, (tamanho - i) MOD 8 + 2);
            SET i = i + 1;
        END WHILE;
        SET dv = IF(soma MOD 11 < 2, 0, 11 - soma MOD 11);
        IF dv <> CAST(SUBSTRING(doc, tamanho + 1, 1) AS UNSIGNED) THEN
            RETURN FALSE;
        END IF;
        SET passo = passo + 1;
    END WHILE;
    RETURN TRUE;
END$$

CREATE PROCEDURE exigir_documento(doc VARCHAR(14), origem VARCHAR(64))
BEGIN
    DECLARE msg VARCHAR(128) DEFAULT CONCAT(origem, ': documento inválido ', COALESCE(doc, 'NULL'));
    IF NOT documento_valido(doc) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
    END IF;
END$$

DELIMITER ;

-- Cliente: o tipo é o discriminador; (id_cliente, tipo) é a chave que as especializações referenciam.
CREATE TABLE cliente (
    id_cliente  INT AUTO_INCREMENT PRIMARY KEY,
    tipo        ENUM('PF', 'PJ') NOT NULL,
    email       VARCHAR(120) NOT NULL,
    endereco    VARCHAR(255) NOT NULL,
    CONSTRAINT uq_cliente_email UNIQUE (email),
    CONSTRAINT uq_cliente_id_tipo UNIQUE (id_cliente, tipo),
    CONSTRAINT ck_cliente_email CHECK (REGEXP_LIKE(email, '^[^@[:space:]]+@[^@[:space:]]+[.][^@[:space:]]+$'))
);

-- PF e PJ: o CHECK fixa o tipo e a FK composta exige que o cliente seja desse tipo; ter os dois é impossível.
CREATE TABLE cliente_pf (
    id_cliente       INT PRIMARY KEY,
    tipo             ENUM('PF', 'PJ') NOT NULL DEFAULT 'PF',
    nome             VARCHAR(120) NOT NULL,
    cpf              CHAR(11) NOT NULL,
    data_nascimento  DATE,
    CONSTRAINT uq_cliente_pf_cpf UNIQUE (cpf),
    CONSTRAINT ck_cliente_pf_tipo CHECK (tipo = 'PF'),
    CONSTRAINT ck_cliente_pf_nascimento CHECK (data_nascimento >= '1900-01-01'),
    CONSTRAINT fk_cliente_pf_cliente FOREIGN KEY (id_cliente, tipo) REFERENCES cliente (id_cliente, tipo)
);

CREATE TABLE cliente_pj (
    id_cliente    INT PRIMARY KEY,
    tipo          ENUM('PF', 'PJ') NOT NULL DEFAULT 'PJ',
    razao_social  VARCHAR(150) NOT NULL,
    cnpj          CHAR(14) NOT NULL,
    CONSTRAINT uq_cliente_pj_cnpj UNIQUE (cnpj),
    CONSTRAINT ck_cliente_pj_tipo CHECK (tipo = 'PJ'),
    CONSTRAINT fk_cliente_pj_cliente FOREIGN KEY (id_cliente, tipo) REFERENCES cliente (id_cliente, tipo)
);

-- Formas de pagamento: várias por cliente; (id, cliente) permite exigir a posse no pagamento do pedido.
CREATE TABLE forma_pagamento (
    id_forma_pagamento  INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente          INT NOT NULL,
    tipo                ENUM('CARTAO', 'PIX', 'BOLETO') NOT NULL,
    apelido             VARCHAR(45),
    final_cartao        CHAR(4),
    CONSTRAINT uq_forma_pagamento_cliente UNIQUE (id_forma_pagamento, id_cliente),
    CONSTRAINT ck_forma_pagamento_cartao CHECK ((tipo = 'CARTAO') = (final_cartao IS NOT NULL)),
    CONSTRAINT ck_forma_pagamento_final CHECK (REGEXP_LIKE(final_cartao, '^[0-9]{4}$')),
    CONSTRAINT fk_forma_pagamento_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
);

CREATE TABLE produto (
    id_produto  INT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    categoria   VARCHAR(45) NOT NULL,
    descricao   VARCHAR(255),
    valor       DECIMAL(10, 2) NOT NULL,
    CONSTRAINT ck_produto_valor CHECK (valor > 0),
    INDEX ix_produto_categoria_valor (categoria, valor)
);

-- Pedido: subtotal mantido por trigger a partir dos itens; total é coluna gerada (subtotal + frete).
CREATE TABLE pedido (
    id_pedido   INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente  INT NOT NULL,
    status      ENUM('EM_PROCESSAMENTO', 'PAGO', 'CANCELADO') NOT NULL DEFAULT 'EM_PROCESSAMENTO',
    descricao   VARCHAR(255),
    frete       DECIMAL(10, 2) NOT NULL DEFAULT 0,
    subtotal    DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total       DECIMAL(12, 2) AS (subtotal + frete) STORED,
    criado_em   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_pedido_cliente UNIQUE (id_pedido, id_cliente),
    CONSTRAINT ck_pedido_frete CHECK (frete >= 0),
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente),
    INDEX ix_pedido_cliente_data (id_cliente, criado_em),
    INDEX ix_pedido_status_data (status, criado_em)
);

-- Itens: o preço vem do catálogo no momento da venda e não muda depois.
CREATE TABLE produto_pedido (
    id_pedido       INT,
    id_produto      INT,
    quantidade      INT NOT NULL DEFAULT 1,
    preco_unitario  DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_pedido, id_produto),
    CONSTRAINT ck_produto_pedido_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_produto_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_produto_pedido_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto)
);

-- Pagamento dividido: as duas FKs compostas compartilham id_cliente, então a forma tem de ser do dono do pedido.
CREATE TABLE pagamento_pedido (
    id_pedido           INT,
    id_forma_pagamento  INT,
    id_cliente          INT NOT NULL,
    valor               DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_pedido, id_forma_pagamento),
    CONSTRAINT ck_pagamento_pedido_valor CHECK (valor > 0),
    CONSTRAINT fk_pagamento_pedido_pedido FOREIGN KEY (id_pedido, id_cliente)
        REFERENCES pedido (id_pedido, id_cliente),
    CONSTRAINT fk_pagamento_pedido_forma FOREIGN KEY (id_forma_pagamento, id_cliente)
        REFERENCES forma_pagamento (id_forma_pagamento, id_cliente)
);

-- Entrega: status com transições controladas e código de rastreio obrigatório, único e imutável após o envio.
CREATE TABLE entrega (
    id_entrega       INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido        INT NOT NULL,
    status           ENUM('AGUARDANDO_ENVIO', 'ENVIADO', 'EM_TRANSITO', 'ENTREGUE', 'DEVOLVIDO')
                     NOT NULL DEFAULT 'AGUARDANDO_ENVIO',
    codigo_rastreio  VARCHAR(20),
    atualizado_em    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uq_entrega_pedido UNIQUE (id_pedido),
    CONSTRAINT uq_entrega_rastreio UNIQUE (codigo_rastreio),
    CONSTRAINT ck_entrega_rastreio_obrigatorio CHECK (status = 'AGUARDANDO_ENVIO' OR codigo_rastreio IS NOT NULL),
    CONSTRAINT ck_entrega_rastreio_formato CHECK (REGEXP_LIKE(codigo_rastreio, '^[A-Z]{2}[0-9]{9}[A-Z]{2}$', 'c')),
    CONSTRAINT fk_entrega_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    INDEX ix_entrega_status (status)
);

CREATE TABLE entrega_evento (
    id_evento    INT AUTO_INCREMENT PRIMARY KEY,
    id_entrega   INT NOT NULL,
    status       ENUM('AGUARDANDO_ENVIO', 'ENVIADO', 'EM_TRANSITO', 'ENTREGUE', 'DEVOLVIDO') NOT NULL,
    ocorrido_em  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_entrega_evento_entrega FOREIGN KEY (id_entrega) REFERENCES entrega (id_entrega)
);

CREATE TABLE estoque (
    id_estoque  INT AUTO_INCREMENT PRIMARY KEY,
    local       VARCHAR(120) NOT NULL,
    CONSTRAINT uq_estoque_local UNIQUE (local)
);

CREATE TABLE produto_estoque (
    id_produto  INT,
    id_estoque  INT,
    quantidade  INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id_produto, id_estoque),
    CONSTRAINT ck_produto_estoque_quantidade CHECK (quantidade >= 0),
    CONSTRAINT fk_produto_estoque_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto),
    CONSTRAINT fk_produto_estoque_estoque FOREIGN KEY (id_estoque) REFERENCES estoque (id_estoque)
);

CREATE TABLE fornecedor (
    id_fornecedor  INT AUTO_INCREMENT PRIMARY KEY,
    razao_social   VARCHAR(150) NOT NULL,
    cnpj           CHAR(14) NOT NULL,
    contato        VARCHAR(45),
    CONSTRAINT uq_fornecedor_cnpj UNIQUE (cnpj)
);

CREATE TABLE produto_fornecedor (
    id_fornecedor  INT,
    id_produto     INT,
    quantidade     INT NOT NULL,
    PRIMARY KEY (id_fornecedor, id_produto),
    CONSTRAINT ck_produto_fornecedor_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_produto_fornecedor_fornecedor FOREIGN KEY (id_fornecedor) REFERENCES fornecedor (id_fornecedor),
    CONSTRAINT fk_produto_fornecedor_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto)
);

CREATE TABLE vendedor_terceiro (
    id_vendedor   INT AUTO_INCREMENT PRIMARY KEY,
    razao_social  VARCHAR(150) NOT NULL,
    documento     VARCHAR(14) NOT NULL,
    local         VARCHAR(120),
    CONSTRAINT uq_vendedor_documento UNIQUE (documento)
);

CREATE TABLE produto_vendedor (
    id_vendedor  INT,
    id_produto   INT,
    quantidade   INT NOT NULL,
    PRIMARY KEY (id_vendedor, id_produto),
    CONSTRAINT ck_produto_vendedor_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_produto_vendedor_vendedor FOREIGN KEY (id_vendedor) REFERENCES vendedor_terceiro (id_vendedor),
    CONSTRAINT fk_produto_vendedor_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto)
);

DELIMITER $$

-- Documentos (CPF/CNPJ) validados em toda inclusão e alteração.
CREATE TRIGGER trg_cliente_pf_bi BEFORE INSERT ON cliente_pf FOR EACH ROW
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cpf) = 11, NEW.cpf, NULL), 'trg_cliente_pf_bi')$$
CREATE TRIGGER trg_cliente_pf_bu BEFORE UPDATE ON cliente_pf FOR EACH ROW
BEGIN
    IF NEW.id_cliente <> OLD.id_cliente THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_cliente_pf_bu: o cadastro não troca de cliente';
    END IF;
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cpf) = 11, NEW.cpf, NULL), 'trg_cliente_pf_bu');
END$$
CREATE TRIGGER trg_cliente_pj_bi BEFORE INSERT ON cliente_pj FOR EACH ROW
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cnpj) = 14, NEW.cnpj, NULL), 'trg_cliente_pj_bi')$$
CREATE TRIGGER trg_cliente_pj_bu BEFORE UPDATE ON cliente_pj FOR EACH ROW
BEGIN
    IF NEW.id_cliente <> OLD.id_cliente THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_cliente_pj_bu: o cadastro não troca de cliente';
    END IF;
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cnpj) = 14, NEW.cnpj, NULL), 'trg_cliente_pj_bu');
END$$

-- Quem já comprou não perde o cadastro PF/PJ (o MySQL não tem constraint adiada para exigir isso de outro jeito).
CREATE TRIGGER trg_cliente_pf_bd BEFORE DELETE ON cliente_pf FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM pedido WHERE id_cliente = OLD.id_cliente) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_cliente_pf_bd: cliente com pedidos mantém o cadastro';
    END IF;
END$$
CREATE TRIGGER trg_cliente_pj_bd BEFORE DELETE ON cliente_pj FOR EACH ROW
BEGIN
    IF EXISTS (SELECT 1 FROM pedido WHERE id_cliente = OLD.id_cliente) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_cliente_pj_bd: cliente com pedidos mantém o cadastro';
    END IF;
END$$
CREATE TRIGGER trg_fornecedor_bi BEFORE INSERT ON fornecedor FOR EACH ROW
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cnpj) = 14, NEW.cnpj, NULL), 'trg_fornecedor_bi')$$
CREATE TRIGGER trg_fornecedor_bu BEFORE UPDATE ON fornecedor FOR EACH ROW
    CALL exigir_documento(IF(CHAR_LENGTH(NEW.cnpj) = 14, NEW.cnpj, NULL), 'trg_fornecedor_bu')$$
CREATE TRIGGER trg_vendedor_bi BEFORE INSERT ON vendedor_terceiro FOR EACH ROW
    CALL exigir_documento(NEW.documento, 'trg_vendedor_bi')$$
CREATE TRIGGER trg_vendedor_bu BEFORE UPDATE ON vendedor_terceiro FOR EACH ROW
    CALL exigir_documento(NEW.documento, 'trg_vendedor_bu')$$

-- Pedido nasce em processamento, sem itens, e só para cliente com cadastro PF ou PJ completo.
CREATE TRIGGER trg_pedido_bi BEFORE INSERT ON pedido FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM cliente_pf WHERE id_cliente = NEW.id_cliente)
       AND NOT EXISTS (SELECT 1 FROM cliente_pj WHERE id_cliente = NEW.id_cliente) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bi: cliente sem cadastro PF ou PJ';
    END IF;
    IF NEW.status <> 'EM_PROCESSAMENTO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bi: pedido nasce EM_PROCESSAMENTO';
    END IF;
    SET NEW.subtotal = 0;
END$$

-- Subtotal sempre recalculado dos itens; o já pago nunca passa do total (nem ao tirar itens ou baixar o frete);
-- status só sai de EM_PROCESSAMENTO, e PAGO exige pagamento exato.
CREATE TRIGGER trg_pedido_bu BEFORE UPDATE ON pedido FOR EACH ROW
BEGIN
    DECLARE pago DECIMAL(12, 2);
    SET NEW.subtotal = (SELECT COALESCE(SUM(quantidade * preco_unitario), 0)
                        FROM produto_pedido WHERE id_pedido = NEW.id_pedido);
    IF NEW.id_cliente <> OLD.id_cliente THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bu: o cliente do pedido não muda';
    END IF;
    IF OLD.status <> 'EM_PROCESSAMENTO' AND (NEW.status <> OLD.status OR NEW.frete <> OLD.frete) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bu: pedido finalizado não muda';
    END IF;
    SET pago = (SELECT COALESCE(SUM(valor), 0) FROM pagamento_pedido WHERE id_pedido = NEW.id_pedido);
    IF OLD.status = 'EM_PROCESSAMENTO' AND pago > NEW.subtotal + NEW.frete THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bu: pagamento acima do total';
    END IF;
    IF NEW.status = 'PAGO' AND OLD.status = 'EM_PROCESSAMENTO' THEN
        IF NEW.subtotal = 0 OR pago <> NEW.subtotal + NEW.frete THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pedido_bu: pagamento diferente do total';
        END IF;
    END IF;
END$$

-- Itens só mudam com o pedido em processamento; o preço é copiado do catálogo.
CREATE TRIGGER trg_produto_pedido_bi BEFORE INSERT ON produto_pedido FOR EACH ROW
BEGIN
    IF (SELECT status FROM pedido WHERE id_pedido = NEW.id_pedido) <> 'EM_PROCESSAMENTO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_produto_pedido_bi: pedido fechado para itens';
    END IF;
    SET NEW.preco_unitario = (SELECT valor FROM produto WHERE id_produto = NEW.id_produto);
END$$

CREATE TRIGGER trg_produto_pedido_bu BEFORE UPDATE ON produto_pedido FOR EACH ROW
BEGIN
    IF (SELECT status FROM pedido WHERE id_pedido = OLD.id_pedido) <> 'EM_PROCESSAMENTO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_produto_pedido_bu: pedido fechado para itens';
    END IF;
    IF NEW.id_pedido <> OLD.id_pedido OR NEW.id_produto <> OLD.id_produto
       OR NEW.preco_unitario <> OLD.preco_unitario THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_produto_pedido_bu: só a quantidade pode mudar';
    END IF;
END$$

CREATE TRIGGER trg_produto_pedido_bd BEFORE DELETE ON produto_pedido FOR EACH ROW
BEGIN
    IF (SELECT status FROM pedido WHERE id_pedido = OLD.id_pedido) <> 'EM_PROCESSAMENTO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_produto_pedido_bd: pedido fechado para itens';
    END IF;
END$$

CREATE TRIGGER trg_produto_pedido_ai AFTER INSERT ON produto_pedido FOR EACH ROW
    UPDATE pedido SET subtotal = subtotal WHERE id_pedido = NEW.id_pedido$$
CREATE TRIGGER trg_produto_pedido_au AFTER UPDATE ON produto_pedido FOR EACH ROW
    UPDATE pedido SET subtotal = subtotal WHERE id_pedido = NEW.id_pedido$$
CREATE TRIGGER trg_produto_pedido_ad AFTER DELETE ON produto_pedido FOR EACH ROW
    UPDATE pedido SET subtotal = subtotal WHERE id_pedido = OLD.id_pedido$$

-- Pagamento: o cliente vem do pedido (a FK composta confere a forma) e a soma nunca passa do total.
CREATE TRIGGER trg_pagamento_pedido_bi BEFORE INSERT ON pagamento_pedido FOR EACH ROW
BEGIN
    DECLARE dono INT;
    DECLARE situacao VARCHAR(20);
    DECLARE valor_total DECIMAL(12, 2);
    SELECT id_cliente, status, total INTO dono, situacao, valor_total FROM pedido WHERE id_pedido = NEW.id_pedido;
    SET NEW.id_cliente = COALESCE(dono, NEW.id_cliente);
    IF situacao <> 'EM_PROCESSAMENTO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pagamento_pedido_bi: pedido não aceita pagamento';
    END IF;
    IF (SELECT COALESCE(SUM(valor), 0) FROM pagamento_pedido WHERE id_pedido = NEW.id_pedido) + NEW.valor
       > valor_total THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pagamento_pedido_bi: pagamento acima do total';
    END IF;
END$$

CREATE TRIGGER trg_pagamento_pedido_bu BEFORE UPDATE ON pagamento_pedido FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pagamento_pedido_bu: pagamento é imutável; estorne e lance de novo'$$

CREATE TRIGGER trg_pagamento_pedido_bd BEFORE DELETE ON pagamento_pedido FOR EACH ROW
BEGIN
    IF (SELECT status FROM pedido WHERE id_pedido = OLD.id_pedido) = 'PAGO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_pagamento_pedido_bd: pedido pago não perde pagamento';
    END IF;
END$$

-- Entrega só para pedido pago, sempre começando em AGUARDANDO_ENVIO.
CREATE TRIGGER trg_entrega_bi BEFORE INSERT ON entrega FOR EACH ROW
BEGIN
    IF COALESCE((SELECT status FROM pedido WHERE id_pedido = NEW.id_pedido), 'PAGO') <> 'PAGO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_entrega_bi: só pedido pago gera entrega';
    END IF;
    IF NEW.status <> 'AGUARDANDO_ENVIO' THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_entrega_bi: entrega começa em AGUARDANDO_ENVIO';
    END IF;
END$$

-- Fluxo: AGUARDANDO_ENVIO -> ENVIADO -> EM_TRANSITO -> ENTREGUE, com DEVOLVIDO possível depois do envio.
CREATE TRIGGER trg_entrega_bu BEFORE UPDATE ON entrega FOR EACH ROW
BEGIN
    IF NEW.id_pedido <> OLD.id_pedido THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_entrega_bu: a entrega não troca de pedido';
    END IF;
    IF NEW.status <> OLD.status AND NOT (
           (OLD.status = 'AGUARDANDO_ENVIO' AND NEW.status = 'ENVIADO')
        OR (OLD.status = 'ENVIADO' AND NEW.status IN ('EM_TRANSITO', 'DEVOLVIDO'))
        OR (OLD.status = 'EM_TRANSITO' AND NEW.status IN ('ENTREGUE', 'DEVOLVIDO'))) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_entrega_bu: transição de status inválida';
    END IF;
    IF OLD.codigo_rastreio IS NOT NULL AND NOT (NEW.codigo_rastreio <=> OLD.codigo_rastreio) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'trg_entrega_bu: código de rastreio é imutável';
    END IF;
    SET NEW.atualizado_em = CURRENT_TIMESTAMP(6);
END$$

CREATE TRIGGER trg_entrega_ai AFTER INSERT ON entrega FOR EACH ROW
    INSERT INTO entrega_evento (id_entrega, status) VALUES (NEW.id_entrega, NEW.status)$$

CREATE TRIGGER trg_entrega_au AFTER UPDATE ON entrega FOR EACH ROW
BEGIN
    IF NEW.status <> OLD.status THEN
        INSERT INTO entrega_evento (id_entrega, status) VALUES (NEW.id_entrega, NEW.status);
    END IF;
END$$

DELIMITER ;

-- Visões de leitura usadas pelas consultas e pela aplicação.
CREATE VIEW vw_cliente AS
SELECT c.id_cliente, c.tipo, COALESCE(pf.nome, pj.razao_social) AS nome,
       COALESCE(pf.cpf, pj.cnpj) AS documento, c.email
FROM cliente c
LEFT JOIN cliente_pf pf ON pf.id_cliente = c.id_cliente
LEFT JOIN cliente_pj pj ON pj.id_cliente = c.id_cliente;

CREATE VIEW vw_pedido_resumo AS
SELECT p.id_pedido, p.id_cliente, c.nome AS cliente, c.tipo, p.status, p.criado_em,
       p.subtotal, p.frete, p.total,
       COALESCE(pg.pago, 0) AS pago,
       p.total - COALESCE(pg.pago, 0) AS saldo,
       e.status AS status_entrega, e.codigo_rastreio
FROM pedido p
JOIN vw_cliente c ON c.id_cliente = p.id_cliente
LEFT JOIN (SELECT id_pedido, SUM(valor) AS pago FROM pagamento_pedido GROUP BY id_pedido) pg
       ON pg.id_pedido = p.id_pedido
LEFT JOIN entrega e ON e.id_pedido = p.id_pedido;

CREATE VIEW vw_estoque_produto AS
SELECT pr.id_produto, pr.nome, pr.categoria,
       COALESCE((SELECT SUM(quantidade) FROM produto_estoque pe WHERE pe.id_produto = pr.id_produto), 0) AS em_estoque,
       (SELECT COUNT(*) FROM produto_fornecedor pf WHERE pf.id_produto = pr.id_produto) AS fornecedores,
       (SELECT COUNT(*) FROM produto_vendedor pv WHERE pv.id_produto = pr.id_produto) AS vendedores
FROM produto pr;
