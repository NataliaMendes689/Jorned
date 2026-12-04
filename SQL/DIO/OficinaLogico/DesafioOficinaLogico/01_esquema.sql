-- Projeto lógico da oficina mecânica em MySQL 8: o esquema conceitual vira tabelas, chaves e constraints.
DROP DATABASE IF EXISTS oficina;
CREATE DATABASE oficina CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE oficina;

-- Cliente PF ou PJ: o tipo define o tamanho do documento (CPF com 11 dígitos, CNPJ com 14).
CREATE TABLE cliente (
    id_cliente  INT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    tipo        ENUM('PF', 'PJ') NOT NULL,
    documento   VARCHAR(14) NOT NULL,
    telefone    VARCHAR(20),
    endereco    VARCHAR(255),
    CONSTRAINT uq_cliente_documento UNIQUE (documento),
    CONSTRAINT ck_cliente_documento CHECK ((tipo = 'PF' AND CHAR_LENGTH(documento) = 11)
                                        OR (tipo = 'PJ' AND CHAR_LENGTH(documento) = 14))
);

CREATE TABLE veiculo (
    id_veiculo  INT AUTO_INCREMENT PRIMARY KEY,
    id_cliente  INT NOT NULL,
    placa       CHAR(7) NOT NULL,
    marca       VARCHAR(45) NOT NULL,
    modelo      VARCHAR(45) NOT NULL,
    ano         SMALLINT,
    CONSTRAINT uq_veiculo_placa UNIQUE (placa),
    CONSTRAINT ck_veiculo_ano CHECK (ano >= 1950),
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

-- N:N: um mecânico pode estar em mais de uma equipe.
CREATE TABLE equipe_mecanico (
    id_equipe        INT,
    codigo_mecanico  INT,
    PRIMARY KEY (id_equipe, codigo_mecanico),
    CONSTRAINT fk_equipe_mecanico_equipe FOREIGN KEY (id_equipe) REFERENCES equipe (id_equipe),
    CONSTRAINT fk_equipe_mecanico_mecanico FOREIGN KEY (codigo_mecanico) REFERENCES mecanico (codigo)
);

-- Tabela de referência de mão de obra.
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

-- OS: a equipe fica na OS (avalia e executa); o valor é mão de obra + peças.
-- Ciclo: ABERTA → AGUARDANDO_AUTORIZACAO → AUTORIZADA → EM_EXECUCAO → CONCLUIDA, ou CANCELADA antes de autorizar.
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
    CONSTRAINT ck_os_prazo CHECK (data_conclusao >= data_emissao),
    CONSTRAINT ck_os_valor CHECK (valor >= 0),
    CONSTRAINT ck_os_autorizacao CHECK ((autorizada_em IS NOT NULL) = (status IN ('AUTORIZADA', 'EM_EXECUCAO', 'CONCLUIDA'))),
    CONSTRAINT fk_os_veiculo FOREIGN KEY (id_veiculo) REFERENCES veiculo (id_veiculo),
    CONSTRAINT fk_os_equipe FOREIGN KEY (id_equipe) REFERENCES equipe (id_equipe)
);

-- Serviços da OS: o valor unitário é copiado da tabela de referência na emissão.
CREATE TABLE os_servico (
    numero_os       INT,
    codigo_servico  INT,
    quantidade      INT NOT NULL DEFAULT 1,
    valor_unitario  DECIMAL(10, 2) NOT NULL,
    executado_por   INT,
    executado_em    DATETIME,
    PRIMARY KEY (numero_os, codigo_servico),
    CONSTRAINT ck_os_servico_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_os_servico_execucao CHECK ((executado_por IS NULL) = (executado_em IS NULL)),
    CONSTRAINT fk_os_servico_os FOREIGN KEY (numero_os) REFERENCES ordem_servico (numero),
    CONSTRAINT fk_os_servico_servico FOREIGN KEY (codigo_servico) REFERENCES servico_referencia (codigo),
    CONSTRAINT fk_os_servico_mecanico FOREIGN KEY (executado_por) REFERENCES mecanico (codigo)
);

CREATE TABLE os_peca (
    numero_os       INT,
    codigo_peca     INT,
    quantidade      INT NOT NULL DEFAULT 1,
    valor_unitario  DECIMAL(10, 2) NOT NULL,
    PRIMARY KEY (numero_os, codigo_peca),
    CONSTRAINT ck_os_peca_quantidade CHECK (quantidade > 0),
    CONSTRAINT fk_os_peca_os FOREIGN KEY (numero_os) REFERENCES ordem_servico (numero),
    CONSTRAINT fk_os_peca_peca FOREIGN KEY (codigo_peca) REFERENCES peca (codigo)
);
