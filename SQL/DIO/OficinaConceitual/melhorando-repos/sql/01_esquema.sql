-- Oficina mecânica em PostgreSQL: as regras da narrativa viram restrições do banco.
DROP SCHEMA IF EXISTS oficina CASCADE;
CREATE SCHEMA oficina;
SET search_path TO oficina;

CREATE TABLE cliente (
    id_cliente  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome        varchar(120) NOT NULL,
    documento   varchar(14)  NOT NULL UNIQUE CHECK (documento ~ '^(\d{11}|\d{14})$'),
    telefone    varchar(20),
    endereco    varchar(255)
);

-- Placa no padrão antigo (ABC1234) ou Mercosul (ABC1D23).
CREATE TABLE veiculo (
    id_veiculo  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_cliente  int NOT NULL REFERENCES cliente,
    placa       char(7) NOT NULL UNIQUE CHECK (placa ~ '^[A-Z]{3}\d[A-Z0-9]\d{2}$'),
    marca       varchar(45) NOT NULL,
    modelo      varchar(45) NOT NULL,
    ano         int CHECK (ano BETWEEN 1950 AND extract(year FROM current_date)::int + 1)
);

CREATE TABLE mecanico (
    codigo         int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome           varchar(120) NOT NULL,
    endereco       varchar(255) NOT NULL,
    especialidade  varchar(45)  NOT NULL
);

CREATE TABLE equipe (
    id_equipe  int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome       varchar(45) NOT NULL UNIQUE
);

CREATE TABLE equipe_mecanico (
    id_equipe        int REFERENCES equipe ON DELETE CASCADE,
    codigo_mecanico  int REFERENCES mecanico ON DELETE CASCADE,
    PRIMARY KEY (id_equipe, codigo_mecanico)
);

CREATE TABLE servico_referencia (
    codigo          int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao       varchar(120) NOT NULL UNIQUE,
    valor_mao_obra  numeric(10, 2) NOT NULL CHECK (valor_mao_obra > 0)
);

CREATE TABLE peca (
    codigo     int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descricao  varchar(120) NOT NULL UNIQUE,
    valor      numeric(10, 2) NOT NULL CHECK (valor > 0)
);

-- Ciclo da OS: ABERTA (equipe avaliando) → AGUARDANDO_AUTORIZACAO → AUTORIZADA → EM_EXECUCAO → CONCLUIDA.
-- O cliente pode recusar (CANCELADA) antes de autorizar.
CREATE TYPE status_os AS ENUM
    ('ABERTA', 'AGUARDANDO_AUTORIZACAO', 'AUTORIZADA', 'EM_EXECUCAO', 'CONCLUIDA', 'CANCELADA');

CREATE TABLE ordem_servico (
    numero           int GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    id_veiculo       int NOT NULL REFERENCES veiculo,
    id_equipe        int NOT NULL REFERENCES equipe,
    tipo             varchar(10) NOT NULL CHECK (tipo IN ('CONSERTO', 'REVISAO')),
    data_emissao     date NOT NULL DEFAULT current_date,
    data_conclusao   date NOT NULL,
    valor            numeric(10, 2) NOT NULL DEFAULT 0 CHECK (valor >= 0),
    status           status_os NOT NULL DEFAULT 'ABERTA',
    autorizada_em    timestamptz,
    CHECK (data_conclusao >= data_emissao),
    CHECK ((autorizada_em IS NOT NULL) = (status IN ('AUTORIZADA', 'EM_EXECUCAO', 'CONCLUIDA'))),
    UNIQUE (numero, id_equipe)
);

-- O id_equipe repetido aqui permite exigir, por FK, que o executor seja da equipe da OS.
CREATE TABLE os_servico (
    numero_os       int,
    codigo_servico  int REFERENCES servico_referencia,
    id_equipe       int NOT NULL,
    quantidade      int NOT NULL CHECK (quantidade > 0),
    valor_unitario  numeric(10, 2) NOT NULL CHECK (valor_unitario > 0),
    executado_por   int,
    executado_em    timestamptz,
    PRIMARY KEY (numero_os, codigo_servico),
    FOREIGN KEY (numero_os, id_equipe) REFERENCES ordem_servico (numero, id_equipe) ON DELETE CASCADE,
    FOREIGN KEY (id_equipe, executado_por) REFERENCES equipe_mecanico (id_equipe, codigo_mecanico),
    CHECK ((executado_por IS NULL) = (executado_em IS NULL))
);

CREATE TABLE os_peca (
    numero_os       int REFERENCES ordem_servico ON DELETE CASCADE,
    codigo_peca     int REFERENCES peca,
    quantidade      int NOT NULL CHECK (quantidade > 0),
    valor_unitario  numeric(10, 2) NOT NULL CHECK (valor_unitario > 0),
    PRIMARY KEY (numero_os, codigo_peca)
);

-- Itens copiam o preço da tabela de referência e só mudam enquanto a equipe avalia (ABERTA).
CREATE FUNCTION preparar_item() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    os ordem_servico;
BEGIN
    SELECT * INTO os FROM ordem_servico
     WHERE numero = CASE WHEN TG_OP = 'DELETE' THEN OLD.numero_os ELSE NEW.numero_os END;
    -- PL/pgSQL não garante curto-circuito, então o campo só é lido dentro do IF da tabela certa.
    IF TG_TABLE_NAME = 'os_servico' AND TG_OP = 'UPDATE' THEN
        IF (NEW.quantidade, NEW.codigo_servico) = (OLD.quantidade, OLD.codigo_servico) THEN
            RETURN NEW;  -- registrar a execução não altera o orçamento
        END IF;
    END IF;
    IF os.status <> 'ABERTA' THEN
        RAISE EXCEPTION 'OS % está %: itens só mudam durante a avaliação', os.numero, os.status
            USING ERRCODE = 'check_violation';
    END IF;
    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    IF TG_TABLE_NAME = 'os_servico' THEN
        NEW.id_equipe := os.id_equipe;
        SELECT valor_mao_obra INTO NEW.valor_unitario FROM servico_referencia WHERE codigo = NEW.codigo_servico;
    ELSE
        SELECT valor INTO NEW.valor_unitario FROM peca WHERE codigo = NEW.codigo_peca;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER os_servico_preparado BEFORE INSERT OR UPDATE OR DELETE ON os_servico
    FOR EACH ROW EXECUTE FUNCTION preparar_item();
CREATE TRIGGER os_peca_preparada BEFORE INSERT OR UPDATE OR DELETE ON os_peca
    FOR EACH ROW EXECUTE FUNCTION preparar_item();

-- Execução só depois da autorização do cliente, com a OS em andamento.
CREATE FUNCTION exigir_os_em_execucao() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.executado_por IS NOT NULL AND OLD.executado_por IS NULL
       AND (SELECT status FROM ordem_servico WHERE numero = NEW.numero_os) <> 'EM_EXECUCAO' THEN
        RAISE EXCEPTION 'Serviço da OS % só pode ser executado com a OS em execução', NEW.numero_os
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER os_servico_executado BEFORE UPDATE OF executado_por ON os_servico
    FOR EACH ROW EXECUTE FUNCTION exigir_os_em_execucao();

-- O valor da OS é sempre mão de obra + peças.
CREATE FUNCTION recalcular_valor() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    alvo int := CASE WHEN TG_OP = 'DELETE' THEN OLD.numero_os ELSE NEW.numero_os END;
BEGIN
    UPDATE ordem_servico SET valor =
        coalesce((SELECT sum(quantidade * valor_unitario) FROM os_servico WHERE numero_os = alvo), 0) +
        coalesce((SELECT sum(quantidade * valor_unitario) FROM os_peca WHERE numero_os = alvo), 0)
     WHERE numero = alvo;
    RETURN NULL;
END $$;

CREATE TRIGGER os_servico_valor AFTER INSERT OR UPDATE OR DELETE ON os_servico
    FOR EACH ROW EXECUTE FUNCTION recalcular_valor();
CREATE TRIGGER os_peca_valor AFTER INSERT OR UPDATE OR DELETE ON os_peca
    FOR EACH ROW EXECUTE FUNCTION recalcular_valor();

CREATE FUNCTION controlar_status() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.status IS DISTINCT FROM OLD.status AND NOT (
           (OLD.status = 'ABERTA' AND NEW.status IN ('AGUARDANDO_AUTORIZACAO', 'CANCELADA'))
        OR (OLD.status = 'AGUARDANDO_AUTORIZACAO' AND NEW.status IN ('AUTORIZADA', 'CANCELADA'))
        OR (OLD.status = 'AUTORIZADA' AND NEW.status = 'EM_EXECUCAO')
        OR (OLD.status = 'EM_EXECUCAO' AND NEW.status = 'CONCLUIDA')) THEN
        RAISE EXCEPTION 'Transição de OS inválida: % -> %', OLD.status, NEW.status
            USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.status = 'AGUARDANDO_AUTORIZACAO' AND OLD.status = 'ABERTA'
       AND NOT EXISTS (SELECT 1 FROM os_servico WHERE numero_os = NEW.numero) THEN
        RAISE EXCEPTION 'OS % precisa de ao menos um serviço antes de ir ao cliente', NEW.numero
            USING ERRCODE = 'check_violation';
    END IF;
    IF NEW.status = 'AUTORIZADA' AND OLD.status <> 'AUTORIZADA' THEN
        NEW.autorizada_em := now();
    END IF;
    IF NEW.status = 'CONCLUIDA' AND OLD.status <> 'CONCLUIDA'
       AND EXISTS (SELECT 1 FROM os_servico WHERE numero_os = NEW.numero AND executado_por IS NULL) THEN
        RAISE EXCEPTION 'OS % tem serviços não executados', NEW.numero
            USING ERRCODE = 'check_violation';
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER ordem_servico_status BEFORE UPDATE OF status ON ordem_servico
    FOR EACH ROW EXECUTE FUNCTION controlar_status();
