-- E-commerce refinado em PostgreSQL: as regras do esquema conceitual viram restrições do banco.
DROP SCHEMA IF EXISTS ecommerce CASCADE;
CREATE SCHEMA ecommerce;
SET search_path TO ecommerce;

-- Dígitos verificadores (módulo 11) de CPF e CNPJ.
CREATE FUNCTION documento_valido(doc text) RETURNS boolean LANGUAGE plpgsql IMMUTABLE AS $$
DECLARE
    pesos int[];
    soma int;
    dv int;
    n int := length(doc);
BEGIN
    IF doc !~ '^\d+$' OR n NOT IN (11, 14) OR doc ~ '^(\d)\1*$' THEN
        RETURN false;
    END IF;
    FOR passo IN 1..2 LOOP
        IF n = 11 THEN
            pesos := ARRAY(SELECT generate_series(9 + passo, 2, -1));
        ELSE
            pesos := (ARRAY[6,5,4,3,2,9,8,7,6,5,4,3,2])[3 - passo:13];
        END IF;
        soma := 0;
        FOR i IN 1..array_length(pesos, 1) LOOP
            soma := soma + substr(doc, i, 1)::int * pesos[i];
        END LOOP;
        dv := CASE WHEN soma % 11 < 2 THEN 0 ELSE 11 - soma % 11 END;
        IF dv <> substr(doc, array_length(pesos, 1) + 1, 1)::int THEN
            RETURN false;
        END IF;
    END LOOP;
    RETURN true;
END $$;

-- Cliente: o tipo é um discriminador, e cada especialização só aceita o próprio tipo.
CREATE TABLE cliente (
    id_cliente  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo        char(2)      NOT NULL CHECK (tipo IN ('PF', 'PJ')),
    email       varchar(120) NOT NULL UNIQUE CHECK (email ~ '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    endereco    varchar(255) NOT NULL,
    UNIQUE (id_cliente, tipo)
);

CREATE TABLE cliente_pf (
    id_cliente       int PRIMARY KEY,
    tipo             char(2) NOT NULL DEFAULT 'PF' CHECK (tipo = 'PF'),
    nome             varchar(120) NOT NULL,
    cpf              char(11) NOT NULL UNIQUE CHECK (length(cpf) = 11 AND documento_valido(cpf)),
    data_nascimento  date CHECK (data_nascimento < current_date),
    FOREIGN KEY (id_cliente, tipo) REFERENCES cliente (id_cliente, tipo) ON DELETE CASCADE
);

CREATE TABLE cliente_pj (
    id_cliente    int PRIMARY KEY,
    tipo          char(2) NOT NULL DEFAULT 'PJ' CHECK (tipo = 'PJ'),
    razao_social  varchar(150) NOT NULL,
    cnpj          char(14) NOT NULL UNIQUE CHECK (length(cnpj) = 14 AND documento_valido(cnpj)),
    FOREIGN KEY (id_cliente, tipo) REFERENCES cliente (id_cliente, tipo) ON DELETE CASCADE
);

-- Especialização total: ao fim da transação, todo cliente precisa ter os seus dados de PF ou PJ.
CREATE FUNCTION exigir_especializacao() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM cliente_pf WHERE id_cliente = NEW.id_cliente)
       AND NOT EXISTS (SELECT 1 FROM cliente_pj WHERE id_cliente = NEW.id_cliente) THEN
        RAISE EXCEPTION 'Cliente % do tipo % sem dados de %', NEW.id_cliente, NEW.tipo, NEW.tipo
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END $$;

CREATE CONSTRAINT TRIGGER cliente_especializado
    AFTER INSERT OR UPDATE ON cliente DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION exigir_especializacao();

-- Formas de pagamento: várias por cliente; o par (id, cliente) permite garantir a posse no pedido.
CREATE TABLE forma_pagamento (
    id_forma_pagamento  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente          int NOT NULL REFERENCES cliente ON DELETE CASCADE,
    tipo                varchar(20) NOT NULL CHECK (tipo IN ('CARTAO', 'PIX', 'BOLETO')),
    apelido             varchar(45),
    final_cartao        char(4) CHECK (final_cartao ~ '^\d{4}$'),
    CHECK ((tipo = 'CARTAO') = (final_cartao IS NOT NULL)),
    UNIQUE (id_forma_pagamento, id_cliente)
);

CREATE TABLE produto (
    id_produto  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome        varchar(120) NOT NULL,
    categoria   varchar(45)  NOT NULL,
    descricao   varchar(255),
    valor       numeric(10, 2) NOT NULL CHECK (valor > 0)
);

CREATE TABLE pedido (
    id_pedido   int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente  int NOT NULL REFERENCES cliente,
    status      varchar(20) NOT NULL DEFAULT 'EM_PROCESSAMENTO'
                CHECK (status IN ('EM_PROCESSAMENTO', 'PAGO', 'CANCELADO')),
    descricao   varchar(255),
    frete       numeric(10, 2) NOT NULL DEFAULT 0 CHECK (frete >= 0),
    criado_em   timestamptz NOT NULL DEFAULT now(),
    UNIQUE (id_pedido, id_cliente)
);

CREATE TABLE produto_pedido (
    id_produto      int REFERENCES produto,
    id_pedido       int REFERENCES pedido ON DELETE CASCADE,
    quantidade      int NOT NULL CHECK (quantidade > 0),
    preco_unitario  numeric(10, 2) NOT NULL CHECK (preco_unitario > 0),
    PRIMARY KEY (id_produto, id_pedido)
);

-- Pagamento dividido: cada parte usa uma forma de pagamento do próprio dono do pedido.
CREATE TABLE pagamento_pedido (
    id_pedido           int,
    id_forma_pagamento  int,
    id_cliente          int NOT NULL,
    valor               numeric(10, 2) NOT NULL CHECK (valor > 0),
    PRIMARY KEY (id_pedido, id_forma_pagamento),
    FOREIGN KEY (id_pedido, id_cliente) REFERENCES pedido (id_pedido, id_cliente) ON DELETE CASCADE,
    FOREIGN KEY (id_forma_pagamento, id_cliente) REFERENCES forma_pagamento (id_forma_pagamento, id_cliente)
);

CREATE VIEW pedido_resumo AS
SELECT p.id_pedido,
       p.id_cliente,
       p.status,
       coalesce((SELECT sum(pp.quantidade * pp.preco_unitario) FROM produto_pedido pp
                 WHERE pp.id_pedido = p.id_pedido), 0) + p.frete AS total,
       coalesce((SELECT sum(pg.valor) FROM pagamento_pedido pg
                 WHERE pg.id_pedido = p.id_pedido), 0) AS valor_pago
FROM pedido p;

-- Pedido só vira PAGO quando as partes do pagamento somam exatamente o total.
CREATE FUNCTION exigir_pagamento_completo() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    r record;
BEGIN
    SELECT total, valor_pago INTO r FROM pedido_resumo WHERE id_pedido = NEW.id_pedido;
    IF NEW.status = 'PAGO' AND (r.total = 0 OR r.valor_pago <> r.total) THEN
        RAISE EXCEPTION 'Pedido % com total % e pagamento %', NEW.id_pedido, r.total, r.valor_pago
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NULL;
END $$;

CREATE CONSTRAINT TRIGGER pedido_pago_confere
    AFTER INSERT OR UPDATE OF status ON pedido DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION exigir_pagamento_completo();

-- Entrega: status em ordem fixa e código de rastreio obrigatório a partir do envio.
CREATE TYPE status_entrega AS ENUM ('AGUARDANDO_ENVIO', 'ENVIADO', 'EM_TRANSITO', 'ENTREGUE', 'DEVOLVIDO');

CREATE TABLE entrega (
    id_entrega       int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_pedido        int NOT NULL UNIQUE REFERENCES pedido ON DELETE CASCADE,
    status           status_entrega NOT NULL DEFAULT 'AGUARDANDO_ENVIO',
    codigo_rastreio  varchar(30) UNIQUE CHECK (codigo_rastreio ~ '^[A-Z]{2}\d{9}[A-Z]{2}$'),
    atualizado_em    timestamptz NOT NULL DEFAULT now(),
    CHECK (status = 'AGUARDANDO_ENVIO' OR codigo_rastreio IS NOT NULL)
);

CREATE TABLE entrega_evento (
    id_evento   int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_entrega  int NOT NULL REFERENCES entrega ON DELETE CASCADE,
    status      status_entrega NOT NULL,
    ocorrido_em timestamptz NOT NULL DEFAULT clock_timestamp()
);

CREATE FUNCTION controlar_entrega() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.status IS DISTINCT FROM OLD.status AND NOT (
           (OLD.status = 'AGUARDANDO_ENVIO' AND NEW.status = 'ENVIADO')
        OR (OLD.status = 'ENVIADO' AND NEW.status IN ('EM_TRANSITO', 'DEVOLVIDO'))
        OR (OLD.status = 'EM_TRANSITO' AND NEW.status IN ('ENTREGUE', 'DEVOLVIDO'))) THEN
        RAISE EXCEPTION 'Transição de entrega inválida: % -> %', OLD.status, NEW.status
            USING ERRCODE = 'check_violation';
    END IF;
    IF TG_OP = 'UPDATE' AND OLD.codigo_rastreio IS NOT NULL
       AND NEW.codigo_rastreio IS DISTINCT FROM OLD.codigo_rastreio THEN
        RAISE EXCEPTION 'Código de rastreio não pode mudar depois de definido'
            USING ERRCODE = 'check_violation';
    END IF;
    NEW.atualizado_em := now();
    RETURN NEW;
END $$;

CREATE TRIGGER entrega_controlada BEFORE INSERT OR UPDATE ON entrega
    FOR EACH ROW EXECUTE FUNCTION controlar_entrega();

CREATE FUNCTION registrar_evento_entrega() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' OR NEW.status IS DISTINCT FROM OLD.status THEN
        INSERT INTO entrega_evento (id_entrega, status) VALUES (NEW.id_entrega, NEW.status);
    END IF;
    RETURN NULL;
END $$;

CREATE TRIGGER entrega_historico AFTER INSERT OR UPDATE ON entrega
    FOR EACH ROW EXECUTE FUNCTION registrar_evento_entrega();

-- Estoque, fornecedores e vendedores terceiros (modelo base do curso).
CREATE TABLE estoque (
    id_estoque  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    local       varchar(120) NOT NULL UNIQUE
);

CREATE TABLE produto_estoque (
    id_produto  int REFERENCES produto ON DELETE CASCADE,
    id_estoque  int REFERENCES estoque ON DELETE CASCADE,
    quantidade  int NOT NULL CHECK (quantidade >= 0),
    PRIMARY KEY (id_produto, id_estoque)
);

CREATE TABLE fornecedor (
    id_fornecedor  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    razao_social   varchar(150) NOT NULL,
    cnpj           char(14) NOT NULL UNIQUE CHECK (length(cnpj) = 14 AND documento_valido(cnpj)),
    contato        varchar(45)
);

CREATE TABLE produto_fornecedor (
    id_fornecedor  int REFERENCES fornecedor ON DELETE CASCADE,
    id_produto     int REFERENCES produto ON DELETE CASCADE,
    quantidade     int NOT NULL CHECK (quantidade > 0),
    PRIMARY KEY (id_fornecedor, id_produto)
);

CREATE TABLE vendedor_terceiro (
    id_vendedor   int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    razao_social  varchar(150) NOT NULL,
    documento     varchar(14) NOT NULL UNIQUE CHECK (documento_valido(documento)),
    local         varchar(120)
);

CREATE TABLE produto_vendedor (
    id_vendedor  int REFERENCES vendedor_terceiro ON DELETE CASCADE,
    id_produto   int REFERENCES produto ON DELETE CASCADE,
    quantidade   int NOT NULL CHECK (quantidade > 0),
    PRIMARY KEY (id_vendedor, id_produto)
);
