-- Projeto lógico do e-commerce em MySQL 8: o esquema conceitual refinado vira tabelas, chaves e constraints.
DROP DATABASE IF EXISTS ecommerce;
CREATE DATABASE ecommerce CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ecommerce;

-- Cliente (superclasse): o tipo é o discriminador da especialização PF/PJ.
CREATE TABLE cliente (
    id_cliente  INT AUTO_INCREMENT PRIMARY KEY,
    tipo        ENUM('PF', 'PJ') NOT NULL,
    email       VARCHAR(120) NOT NULL,
    endereco    VARCHAR(255) NOT NULL,
    CONSTRAINT uq_cliente_email UNIQUE (email),
    CONSTRAINT uq_cliente_id_tipo UNIQUE (id_cliente, tipo)
);

-- Especializações: a FK composta (id_cliente, tipo) e o CHECK impedem que uma conta tenha as duas.
CREATE TABLE cliente_pf (
    id_cliente       INT PRIMARY KEY,
    tipo             ENUM('PF', 'PJ') NOT NULL DEFAULT 'PF',
    nome             VARCHAR(120) NOT NULL,
    cpf              CHAR(11) NOT NULL,
    data_nascimento  DATE,
    CONSTRAINT uq_cliente_pf_cpf UNIQUE (cpf),
    CONSTRAINT ck_cliente_pf_tipo CHECK (tipo = 'PF'),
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

-- Atributo multivalorado "formas de pagamento" mapeado para uma tabela própria (N:1 cliente).
CREATE TABLE forma_pagamento (
    id_forma_pagamento  INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente          INT NOT NULL,
    tipo                ENUM('CARTAO', 'PIX', 'BOLETO') NOT NULL,
    apelido             VARCHAR(45),
    final_cartao        CHAR(4),
    CONSTRAINT ck_forma_pagamento_cartao CHECK ((tipo = 'CARTAO') = (final_cartao IS NOT NULL)),
    CONSTRAINT fk_forma_pagamento_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
);

CREATE TABLE produto (
    id_produto  INT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    categoria   VARCHAR(45) NOT NULL,
    descricao   VARCHAR(255),
    valor       DECIMAL(10, 2) NOT NULL,
    CONSTRAINT ck_produto_valor CHECK (valor > 0)
);

CREATE TABLE pedido (
    id_pedido   INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente  INT NOT NULL,
    status      ENUM('EM_PROCESSAMENTO', 'PAGO', 'CANCELADO') NOT NULL DEFAULT 'EM_PROCESSAMENTO',
    descricao   VARCHAR(255),
    frete       DECIMAL(10, 2) NOT NULL DEFAULT 0,
    criado_em   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_pedido_frete CHECK (frete >= 0),
    CONSTRAINT fk_pedido_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
);

-- Relacionamento N:N pedido x produto, com o preço praticado na venda.
CREATE TABLE produto_pedido (
    id_pedido       INT,
    id_produto      INT,
    quantidade      INT NOT NULL DEFAULT 1,
    preco_unitario  DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_pedido, id_produto),
    CONSTRAINT ck_produto_pedido_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_produto_pedido_preco CHECK (preco_unitario > 0),
    CONSTRAINT fk_produto_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_produto_pedido_produto FOREIGN KEY (id_produto) REFERENCES produto (id_produto)
);

-- Um pedido pode ser dividido entre várias formas de pagamento.
CREATE TABLE pagamento_pedido (
    id_pedido           INT,
    id_forma_pagamento  INT,
    valor               DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (id_pedido, id_forma_pagamento),
    CONSTRAINT ck_pagamento_pedido_valor CHECK (valor > 0),
    CONSTRAINT fk_pagamento_pedido_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido),
    CONSTRAINT fk_pagamento_pedido_forma FOREIGN KEY (id_forma_pagamento)
        REFERENCES forma_pagamento (id_forma_pagamento)
);

-- Entrega 1:1 com o pedido, com status e código de rastreio obrigatório depois do envio.
CREATE TABLE entrega (
    id_entrega       INT AUTO_INCREMENT PRIMARY KEY,
    id_pedido        INT NOT NULL,
    status           ENUM('AGUARDANDO_ENVIO', 'ENVIADO', 'EM_TRANSITO', 'ENTREGUE', 'DEVOLVIDO')
                     NOT NULL DEFAULT 'AGUARDANDO_ENVIO',
    codigo_rastreio  VARCHAR(30),
    atualizado_em    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_entrega_pedido UNIQUE (id_pedido),
    CONSTRAINT uq_entrega_rastreio UNIQUE (codigo_rastreio),
    CONSTRAINT ck_entrega_rastreio CHECK (status = 'AGUARDANDO_ENVIO' OR codigo_rastreio IS NOT NULL),
    CONSTRAINT fk_entrega_pedido FOREIGN KEY (id_pedido) REFERENCES pedido (id_pedido)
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

-- Vendedor terceiro: documento é CPF (11) ou CNPJ (14).
CREATE TABLE vendedor_terceiro (
    id_vendedor   INT AUTO_INCREMENT PRIMARY KEY,
    razao_social  VARCHAR(150) NOT NULL,
    documento     VARCHAR(14) NOT NULL,
    local         VARCHAR(120),
    CONSTRAINT uq_vendedor_documento UNIQUE (documento),
    CONSTRAINT ck_vendedor_documento CHECK (CHAR_LENGTH(documento) IN (11, 14))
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
