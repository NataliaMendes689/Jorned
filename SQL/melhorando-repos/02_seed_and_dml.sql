BEGIN TRANSACTION;

INSERT INTO tb_clientes (
    cpf, nome, endereco1, endereco2, bairro, cidade, estado, cep,
    data_nascimento, sexo, limite_credito, volume_compra, primeira_compra
) VALUES
    ('00333434577', 'João da Silva', 'Rua Projetada numero 10', NULL, 'VILA ROMAN', 'TRÊS RIOS', 'RJ', '22222222', '1965-10-12', 'M', 100000.00, 2000.00, 0),
    ('11223344556', 'Ana Beatriz Souza', 'Av Paulista 900', 'Apto 42', 'Bela Vista', 'São Paulo', 'SP', '01310100', '1992-05-18', 'F', 5000.00, 1200.00, 0),
    ('99887766554', 'Carlos Eduardo Lima', 'Rua das Flores 55', NULL, 'Centro', 'Campinas', 'SP', '13010000', '1988-08-03', 'M', 1500.00, 300.00, 1);

INSERT INTO tb_vendedores (matricula, nome, data_admissao, percentual_comissao) VALUES
    ('00233', 'João Geraldo Fonseca', '2015-12-01', 0.10),
    ('00400', 'Maria do Rosario', '2012-07-23', 0.15),
    ('00810', 'Marcia Almeida', '2016-12-14', 0.18),
    ('00414', 'Carlos Moreira', '2015-11-13', 0.14),
    ('00934', 'Juvenildo Martins', '2010-03-09', 0.20);

INSERT INTO tb_produtos (produto, nome, embalagem, tamanho, sabor, preco_lista) VALUES
    ('1040107', 'Light - 350 ml - Melância', 'Lata', '350 ml', 'Melância', 4.56),
    ('1037797', 'Clean - 2 litros - Laranja', 'PET', '2 Litros', 'Laranja', 16.01),
    ('1000889', 'Sabor da Montanha - 700 ml - Uva', 'Garrafa', '700 ml', 'Uva', 6.31),
    ('1004327', 'Videira do Campo - 1,5 Litros - Melância', 'Lata', '1,5 Litros', 'Melância', 19.51);

-- Evolucao segura de catalogo e comissoes preservando integridade referencial
UPDATE tb_produtos
SET nome = 'Clean - 350ML - Laranja',
    embalagem = 'Lata',
    tamanho = '350 ml',
    preco_lista = 5.50
WHERE produto = '1037797';

UPDATE tb_vendedores
SET percentual_comissao = 0.18
WHERE matricula IN ('00233', '00400', '00414');

-- Carga de pedidos e itens para consultas analiticas (3FN)
INSERT INTO tb_vendas (id, cpf_cliente, matricula_vendedor, data_venda) VALUES
    (1, '00333434577', '00934', '2026-10-01'),
    (2, '11223344556', '00810', '2026-10-05'),
    (3, '99887766554', '00233', '2026-10-10'),
    (4, '11223344556', '00400', '2026-10-12');

INSERT INTO tb_itens_venda (venda_id, produto_codigo, quantidade, preco_unitario) VALUES
    (1, '1004327', 100, 19.51),
    (1, '1040107', 50, 4.56),
    (2, '1004327', 120, 19.51),
    (2, '1000889', 80, 6.31),
    (3, '1037797', 250, 5.50),
    (4, '1040107', 40, 4.56);

-- Soft-delete preserva auditoria historica de vendas da vendedora 00400
UPDATE tb_vendedores
SET ativo = 0
WHERE matricula = '00400';

COMMIT;
