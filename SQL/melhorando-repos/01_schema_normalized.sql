PRAGMA foreign_keys = ON;

CREATE TABLE tb_clientes (
    cpf VARCHAR(11) PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    endereco1 VARCHAR(150) NOT NULL,
    endereco2 VARCHAR(150),
    bairro VARCHAR(50) NOT NULL,
    cidade VARCHAR(50) NOT NULL,
    estado CHAR(2) NOT NULL,
    cep CHAR(8) NOT NULL,
    data_nascimento DATE NOT NULL,
    sexo CHAR(1) NOT NULL,
    limite_credito NUMERIC(15, 2) NOT NULL,
    volume_compra NUMERIC(15, 2) NOT NULL DEFAULT 0,
    primeira_compra INTEGER NOT NULL DEFAULT 1,
    ativo INTEGER NOT NULL DEFAULT 1,
    CHECK (length(cpf) = 11),
    CHECK (length(estado) = 2),
    CHECK (length(cep) = 8),
    CHECK (sexo IN ('M', 'F', 'O')),
    CHECK (limite_credito >= 0),
    CHECK (volume_compra >= 0),
    CHECK (primeira_compra IN (0, 1)),
    CHECK (ativo IN (0, 1))
);

CREATE TABLE tb_vendedores (
    matricula VARCHAR(5) PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    data_admissao DATE NOT NULL,
    percentual_comissao NUMERIC(5, 4) NOT NULL,
    ativo INTEGER NOT NULL DEFAULT 1,
    CHECK (percentual_comissao > 0 AND percentual_comissao <= 1),
    CHECK (ativo IN (0, 1))
);

CREATE TABLE tb_produtos (
    produto VARCHAR(20) PRIMARY KEY,
    nome VARCHAR(150) NOT NULL UNIQUE,
    embalagem VARCHAR(50) NOT NULL,
    tamanho VARCHAR(50) NOT NULL,
    sabor VARCHAR(50) NOT NULL,
    preco_lista NUMERIC(10, 2) NOT NULL,
    ativo INTEGER NOT NULL DEFAULT 1,
    CHECK (preco_lista > 0),
    CHECK (ativo IN (0, 1))
);

CREATE TABLE tb_vendas (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    cpf_cliente VARCHAR(11) NOT NULL,
    matricula_vendedor VARCHAR(5) NOT NULL,
    data_venda DATE NOT NULL,
    FOREIGN KEY (cpf_cliente) REFERENCES tb_clientes (cpf),
    FOREIGN KEY (matricula_vendedor) REFERENCES tb_vendedores (matricula)
);

CREATE TABLE tb_itens_venda (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    venda_id INTEGER NOT NULL,
    produto_codigo VARCHAR(20) NOT NULL,
    quantidade INTEGER NOT NULL,
    preco_unitario NUMERIC(10, 2) NOT NULL,
    UNIQUE (venda_id, produto_codigo),
    CHECK (quantidade > 0),
    CHECK (preco_unitario > 0),
    FOREIGN KEY (venda_id) REFERENCES tb_vendas (id) ON DELETE CASCADE,
    FOREIGN KEY (produto_codigo) REFERENCES tb_produtos (produto)
);

CREATE INDEX idx_vendas_cliente ON tb_vendas (cpf_cliente);
CREATE INDEX idx_vendas_vendedor ON tb_vendas (matricula_vendedor);
CREATE INDEX idx_itens_venda_produto ON tb_itens_venda (produto_codigo);
