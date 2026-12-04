"""Regras do desafio impostas pelo MySQL: cada teste tenta violar uma regra e confere qual delas recusou.

O marcador `regra` lista as constraints e triggers exercitadas; test_catalogo.py exige que todas estejam cobertas.
"""
from decimal import Decimal as D

import pytest

from conftest import linhas, recusa

regra = pytest.mark.regra


def um(db, sql, *parametros):
    return linhas(db, sql, *parametros)[0]


def novo_pedido_pago(db):
    """Pedido 9 da Carla: um caderno pago no cartão dela, ainda sem entrega."""
    linhas(db, "INSERT INTO pedido (id_pedido, id_cliente) VALUES (9, 4)")
    linhas(db, "INSERT INTO produto_pedido (id_pedido, id_produto) VALUES (9, 8)")
    linhas(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (9, 6, 24.90)")
    linhas(db, "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 9")


# Cliente PF ou PJ, nunca os dois.

@regra("fk_cliente_pj_cliente")
def test_cliente_pf_nao_ganha_dados_de_pj(db):
    recusa(db, "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (1, 'Ana ME', '45099748000121')",
           "fk_cliente_pj_cliente")


@regra("fk_cliente_pf_cliente")
def test_cliente_pj_nao_ganha_dados_de_pf(db):
    recusa(db, "INSERT INTO cliente_pf (id_cliente, nome, cpf) VALUES (3, 'Sócio', '16180339805')",
           "fk_cliente_pf_cliente")


@regra("ck_cliente_pf_tipo", "ck_cliente_pj_tipo")
def test_especializacao_nao_aceita_outro_tipo(db):
    recusa(db, "INSERT INTO cliente_pf (id_cliente, tipo, nome, cpf) VALUES (3, 'PJ', 'Sócio', '16180339805')",
           "ck_cliente_pf_tipo")
    recusa(db, "INSERT INTO cliente_pj (id_cliente, tipo, razao_social, cnpj) VALUES (1, 'PF', 'X', '45099748000121')",
           "ck_cliente_pj_tipo")


@regra("fk_cliente_pf_cliente")
def test_tipo_do_cliente_nao_muda_depois_de_especializado(db):
    recusa(db, "UPDATE cliente SET tipo = 'PJ' WHERE id_cliente = 1", "fk_cliente_pf_cliente")


@regra("trg_pedido_bi")
def test_cliente_sem_cadastro_pf_ou_pj_nao_compra(db):
    linhas(db, "INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (7, 'PF', 'novo@exemplo.com', 'Rua A')")
    recusa(db, "INSERT INTO pedido (id_cliente) VALUES (7)", "trg_pedido_bi: cliente sem cadastro")
    linhas(db, "INSERT INTO cliente_pf (id_cliente, nome, cpf) VALUES (7, 'Novo Cliente', '16180339805')")
    linhas(db, "INSERT INTO pedido (id_cliente) VALUES (7)")


@regra("trg_cliente_pf_bd", "trg_cliente_pj_bd", "trg_cliente_pf_bu", "trg_cliente_pj_bu")
def test_comprador_nao_perde_o_cadastro_pf_ou_pj(db):
    recusa(db, "DELETE FROM cliente_pf WHERE id_cliente = 1", "trg_cliente_pf_bd: cliente com pedidos")
    recusa(db, "DELETE FROM cliente_pj WHERE id_cliente = 3", "trg_cliente_pj_bd: cliente com pedidos")
    linhas(db, "INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (7, 'PF', 'novo@exemplo.com', 'Rua A')")
    linhas(db, "INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (8, 'PJ', 'nova@exemplo.com', 'Rua B')")
    recusa(db, "UPDATE cliente_pf SET id_cliente = 7 WHERE id_cliente = 1", "trg_cliente_pf_bu: o cadastro não troca")
    recusa(db, "UPDATE cliente_pj SET id_cliente = 8 WHERE id_cliente = 3", "trg_cliente_pj_bu: o cadastro não troca")
    linhas(db, "DELETE FROM cliente_pf WHERE id_cliente = 6")
    linhas(db, "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (8, 'Nova ME', '51525300000125')")
    linhas(db, "DELETE FROM cliente_pj WHERE id_cliente = 8")
    assert um(db, "SELECT COUNT(*) FROM vw_cliente WHERE nome IS NULL") == (3,)


@regra("ck_cliente_email", "ck_cliente_pf_nascimento")
def test_dados_cadastrais_invalidos(db):
    recusa(db, "INSERT INTO cliente (tipo, email, endereco) VALUES ('PF', 'sem-arroba.com', 'Rua A')",
           "ck_cliente_email")
    recusa(db, "UPDATE cliente_pf SET data_nascimento = '1850-01-01' WHERE id_cliente = 1",
           "ck_cliente_pf_nascimento")


def test_documento_e_email_unicos(db):
    recusa(db, "INSERT INTO cliente (tipo, email, endereco) VALUES ('PF', 'ana.lima@exemplo.com', 'Rua A')",
           "uq_cliente_email")
    linhas(db, "INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (7, 'PF', 'novo@exemplo.com', 'Rua A')")
    recusa(db, "INSERT INTO cliente_pf (id_cliente, nome, cpf) VALUES (7, 'Cópia', '52998224725')",
           "uq_cliente_pf_cpf")


# CPF e CNPJ conferidos pelos dígitos verificadores.

@pytest.mark.parametrize("sql,gatilho", [
    pytest.param("INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (7, 'PF', 'x@exemplo.com', 'R');"
                 "INSERT INTO cliente_pf (id_cliente, nome, cpf) VALUES (7, 'X', '52998224724')",
                 "trg_cliente_pf_bi", marks=regra("trg_cliente_pf_bi"), id="cpf-digito-errado"),
    pytest.param("UPDATE cliente_pf SET cpf = '11111111111' WHERE id_cliente = 1",
                 "trg_cliente_pf_bu", marks=regra("trg_cliente_pf_bu"), id="cpf-repetido"),
    pytest.param("INSERT INTO cliente (id_cliente, tipo, email, endereco) VALUES (7, 'PJ', 'x@exemplo.com', 'R');"
                 "INSERT INTO cliente_pj (id_cliente, razao_social, cnpj) VALUES (7, 'X', '11222333000180')",
                 "trg_cliente_pj_bi", marks=regra("trg_cliente_pj_bi"), id="cnpj-digito-errado"),
    pytest.param("UPDATE cliente_pj SET cnpj = '52998224725' WHERE id_cliente = 3",
                 "trg_cliente_pj_bu", marks=regra("trg_cliente_pj_bu"), id="cpf-no-lugar-de-cnpj"),
    pytest.param("INSERT INTO fornecedor (razao_social, cnpj) VALUES ('X', '1122233300018A')",
                 "trg_fornecedor_bi", marks=regra("trg_fornecedor_bi"), id="cnpj-com-letra"),
    pytest.param("UPDATE fornecedor SET cnpj = '45099748000122' WHERE id_fornecedor = 1",
                 "trg_fornecedor_bu", marks=regra("trg_fornecedor_bu"), id="fornecedor-digito-errado"),
    pytest.param("INSERT INTO vendedor_terceiro (razao_social, documento) VALUES ('X', '123456789')",
                 "trg_vendedor_bi", marks=regra("trg_vendedor_bi"), id="documento-curto"),
    pytest.param("UPDATE vendedor_terceiro SET documento = '98765432101' WHERE id_vendedor = 2",
                 "trg_vendedor_bu", marks=regra("trg_vendedor_bu"), id="vendedor-digito-errado"),
])
def test_documento_invalido_e_recusado(db, sql, gatilho):
    *preparo, comando = sql.split(";")
    for passo in preparo:
        linhas(db, passo)
    recusa(db, comando, f"{gatilho}: documento inválido")


def test_documentos_validos_passam_em_todos_os_cadastros(db):
    linhas(db, "INSERT INTO fornecedor (razao_social, cnpj) VALUES ('Nova Distribuidora', '51525300000125')")
    linhas(db, "INSERT INTO vendedor_terceiro (razao_social, documento) VALUES ('Joana Feirante', '11144477735')")
    linhas(db, "UPDATE cliente_pf SET cpf = '16180339805' WHERE id_cliente = 6")
    assert linhas(db, "SELECT documento_valido('11144477735'), documento_valido('51525300000125'), "
                      "documento_valido(NULL), documento_valido('123')") == [(1, 1, 0, 0)]


# Várias formas de pagamento por cliente, usadas só pelo próprio dono.

@regra("ck_forma_pagamento_cartao", "ck_forma_pagamento_final")
def test_final_do_cartao_so_para_cartao(db):
    recusa(db, "INSERT INTO forma_pagamento (id_cliente, tipo) VALUES (1, 'CARTAO')", "ck_forma_pagamento_cartao")
    recusa(db, "INSERT INTO forma_pagamento (id_cliente, tipo, final_cartao) VALUES (1, 'PIX', '1234')",
           "ck_forma_pagamento_cartao")
    recusa(db, "INSERT INTO forma_pagamento (id_cliente, tipo, final_cartao) VALUES (1, 'CARTAO', '12a4')",
           "ck_forma_pagamento_final")
    linhas(db, "INSERT INTO forma_pagamento (id_cliente, tipo, final_cartao) VALUES (1, 'CARTAO', '0001')")
    assert um(db, "SELECT COUNT(*) FROM forma_pagamento WHERE id_cliente = 1") == (3,)


@regra("fk_pagamento_pedido_forma", "trg_pagamento_pedido_bi")
def test_pedido_nao_e_pago_com_forma_de_outro_cliente(db):
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (3, 1, 10)",
           "fk_pagamento_pedido_forma")
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, id_cliente, valor) VALUES (3, 1, 1, 10)",
           "fk_pagamento_pedido_forma")


def test_pagamento_de_pedido_inexistente(db):
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, id_cliente, valor) VALUES (99, 1, 1, 10)",
           "fk_pagamento_pedido_pedido")


@regra("trg_pagamento_pedido_bi", "ck_pagamento_pedido_valor")
def test_pagamento_nao_passa_do_total(db):
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (8, 3, 100)",
           "trg_pagamento_pedido_bi: pagamento acima do total")
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (3, 3, 0)",
           "ck_pagamento_pedido_valor")


@regra("trg_pedido_bu", "trg_produto_pedido_ad", "trg_produto_pedido_au")
def test_total_nao_cai_abaixo_do_ja_pago(db):
    """Pedido 8 tem R$ 100 pagos de R$ 194,70: tirar itens ou baixar o frete não pode deixar saldo negativo."""
    recusa(db, "DELETE FROM produto_pedido WHERE id_pedido = 8", "trg_pedido_bu: pagamento acima do total")
    recusa(db, "UPDATE produto_pedido SET quantidade = 1 WHERE id_pedido = 8",
           "trg_pedido_bu: pagamento acima do total")
    linhas(db, "UPDATE produto_pedido SET quantidade = 2 WHERE id_pedido = 8")
    linhas(db, "UPDATE pedido SET frete = 0 WHERE id_pedido = 8")
    assert um(db, "SELECT total, pago, saldo FROM vw_pedido_resumo WHERE id_pedido = 8") == (
        D("119.80"), D("100.00"), D("19.80"),
    )


@regra("trg_pagamento_pedido_bi", "trg_pagamento_pedido_bu", "trg_pagamento_pedido_bd")
def test_pagamento_de_pedido_fechado_nao_muda(db):
    recusa(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (1, 1, 1)",
           "trg_pagamento_pedido_bi: pedido não aceita pagamento")
    recusa(db, "UPDATE pagamento_pedido SET valor = 1 WHERE id_pedido = 8", "trg_pagamento_pedido_bu")
    recusa(db, "DELETE FROM pagamento_pedido WHERE id_pedido = 1", "trg_pagamento_pedido_bd")
    linhas(db, "DELETE FROM pagamento_pedido WHERE id_pedido = 8")
    assert um(db, "SELECT pago FROM vw_pedido_resumo WHERE id_pedido = 8") == (D("0.00"),)


# Total do pedido derivado dos itens, que congelam quando o pedido fecha.

@regra("trg_produto_pedido_bi", "trg_produto_pedido_ai", "trg_produto_pedido_au", "trg_produto_pedido_ad",
       "trg_pedido_bu")
def test_total_acompanha_os_itens(db):
    def valores():
        return um(db, "SELECT subtotal, frete, total FROM pedido WHERE id_pedido = 3")

    assert valores() == (D("158.00"), D("15.00"), D("173.00"))
    linhas(db, "INSERT INTO produto_pedido (id_pedido, id_produto, quantidade, preco_unitario) VALUES (3, 8, 2, 0.01)")
    assert valores() == (D("207.80"), D("15.00"), D("222.80"))
    linhas(db, "UPDATE produto_pedido SET quantidade = 1 WHERE id_pedido = 3 AND id_produto = 8")
    assert valores() == (D("182.90"), D("15.00"), D("197.90"))
    linhas(db, "DELETE FROM produto_pedido WHERE id_pedido = 3 AND id_produto = 8")
    linhas(db, "UPDATE pedido SET frete = 0 WHERE id_pedido = 3")
    assert valores() == (D("158.00"), D("0.00"), D("158.00"))


@regra("trg_pedido_bu")
def test_subtotal_nao_aceita_valor_manual(db):
    linhas(db, "UPDATE pedido SET subtotal = 1 WHERE id_pedido = 3")
    assert um(db, "SELECT subtotal FROM pedido WHERE id_pedido = 3") == (D("158.00"),)
    recusa(db, "UPDATE pedido SET total = 1 WHERE id_pedido = 3", "generated column 'total'")


@regra("trg_produto_pedido_bi", "trg_produto_pedido_bu", "trg_produto_pedido_bd")
def test_itens_congelam_quando_o_pedido_fecha(db):
    recusa(db, "INSERT INTO produto_pedido (id_pedido, id_produto) VALUES (1, 2)", "trg_produto_pedido_bi")
    recusa(db, "UPDATE produto_pedido SET quantidade = 5 WHERE id_pedido = 1", "trg_produto_pedido_bu: pedido fechado")
    recusa(db, "DELETE FROM produto_pedido WHERE id_pedido = 7", "trg_produto_pedido_bd")


@regra("trg_produto_pedido_bu", "ck_produto_pedido_quantidade")
def test_item_aberto_so_muda_quantidade_valida(db):
    recusa(db, "UPDATE produto_pedido SET preco_unitario = 1 WHERE id_pedido = 3",
           "trg_produto_pedido_bu: só a quantidade")
    recusa(db, "UPDATE produto_pedido SET id_produto = 1 WHERE id_pedido = 3",
           "trg_produto_pedido_bu: só a quantidade")
    recusa(db, "UPDATE produto_pedido SET quantidade = 0 WHERE id_pedido = 3", "ck_produto_pedido_quantidade")


def test_reajuste_do_catalogo_nao_muda_pedido_emitido(db):
    linhas(db, "UPDATE produto SET valor = 999 WHERE id_produto = 5")
    assert um(db, "SELECT total FROM pedido WHERE id_pedido = 3") == (D("173.00"),)


@regra("trg_pedido_bi", "ck_pedido_frete")
def test_pedido_nasce_em_processamento_com_frete_valido(db):
    recusa(db, "INSERT INTO pedido (id_cliente, status) VALUES (1, 'PAGO')", "trg_pedido_bi: pedido nasce")
    recusa(db, "INSERT INTO pedido (id_cliente, frete) VALUES (1, -1)", "ck_pedido_frete")


@regra("trg_pedido_bu")
@pytest.mark.parametrize("sql,motivo", [
    ("UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 8", "pagamento diferente do total"),
    ("UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 3", "pagamento diferente do total"),
    ("UPDATE pedido SET status = 'CANCELADO' WHERE id_pedido = 1", "pedido finalizado não muda"),
    ("UPDATE pedido SET status = 'EM_PROCESSAMENTO' WHERE id_pedido = 7", "pedido finalizado não muda"),
    ("UPDATE pedido SET frete = 0 WHERE id_pedido = 1", "pedido finalizado não muda"),
    ("UPDATE pedido SET id_cliente = 1 WHERE id_pedido = 3", "o cliente do pedido não muda"),
])
def test_status_do_pedido(db, sql, motivo):
    recusa(db, sql, f"trg_pedido_bu: {motivo}")


@regra("trg_pedido_bu")
def test_pedido_vazio_nao_e_pago(db):
    linhas(db, "INSERT INTO pedido (id_pedido, id_cliente) VALUES (9, 1)")
    recusa(db, "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 9", "pagamento diferente do total")
    linhas(db, "UPDATE pedido SET status = 'CANCELADO' WHERE id_pedido = 9")


def test_pagamento_dividido_fecha_o_pedido(db):
    linhas(db, "INSERT INTO forma_pagamento (id_forma_pagamento, id_cliente, tipo) VALUES (9, 2, 'PIX')")
    linhas(db, "INSERT INTO pagamento_pedido (id_pedido, id_forma_pagamento, valor) VALUES (8, 9, 94.70)")
    linhas(db, "UPDATE pedido SET status = 'PAGO' WHERE id_pedido = 8")
    assert um(db, "SELECT status, saldo FROM vw_pedido_resumo WHERE id_pedido = 8") == ("PAGO", D("0.00"))


# Entrega com status e código de rastreio.

@regra("trg_entrega_bi")
def test_entrega_so_para_pedido_pago_e_comecando_do_inicio(db):
    recusa(db, "INSERT INTO entrega (id_pedido) VALUES (3)", "trg_entrega_bi: só pedido pago")
    novo_pedido_pago(db)
    recusa(db, "INSERT INTO entrega (id_pedido, status, codigo_rastreio) VALUES (9, 'ENVIADO', 'BR000000001SP')",
           "trg_entrega_bi: entrega começa")
    recusa(db, "INSERT INTO entrega (id_pedido) VALUES (99)", "fk_entrega_pedido")
    recusa(db, "INSERT INTO entrega (id_pedido) VALUES (1)", "uq_entrega_pedido")


@regra("trg_entrega_bi", "trg_entrega_bu", "trg_entrega_ai", "trg_entrega_au")
def test_fluxo_completo_gera_historico(db):
    novo_pedido_pago(db)
    linhas(db, "INSERT INTO entrega (id_pedido) VALUES (9)")
    linhas(db, "UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'BR000000001SP' WHERE id_pedido = 9")
    linhas(db, "UPDATE entrega SET status = 'EM_TRANSITO' WHERE id_pedido = 9")
    linhas(db, "UPDATE entrega SET status = 'EM_TRANSITO' WHERE id_pedido = 9")
    linhas(db, "UPDATE entrega SET status = 'DEVOLVIDO' WHERE id_pedido = 9")
    assert linhas(db, "SELECT ev.status FROM entrega_evento ev JOIN entrega e USING (id_entrega) "
                      "WHERE e.id_pedido = 9 ORDER BY ev.id_evento") == [
        ("AGUARDANDO_ENVIO",), ("ENVIADO",), ("EM_TRANSITO",), ("DEVOLVIDO",),
    ]


@regra("trg_entrega_bu")
@pytest.mark.parametrize("pedido,de,para", [
    (2, "AGUARDANDO_ENVIO", "EM_TRANSITO"),
    (2, "AGUARDANDO_ENVIO", "ENTREGUE"),
    (2, "AGUARDANDO_ENVIO", "DEVOLVIDO"),
    (5, "ENVIADO", "ENTREGUE"),
    (5, "ENVIADO", "AGUARDANDO_ENVIO"),
    (4, "EM_TRANSITO", "ENVIADO"),
    (1, "ENTREGUE", "EM_TRANSITO"),
    (1, "ENTREGUE", "DEVOLVIDO"),
])
def test_transicao_de_entrega_invalida(db, pedido, de, para):
    assert um(db, "SELECT status FROM entrega WHERE id_pedido = %s", pedido) == (de,)
    recusa(db, f"UPDATE entrega SET status = '{para}', codigo_rastreio = 'BR000000002SP' WHERE id_pedido = {pedido}",
           "trg_entrega_bu: transição")


@regra("ck_entrega_rastreio_obrigatorio", "ck_entrega_rastreio_formato")
def test_rastreio_obrigatorio_no_formato_certo(db):
    recusa(db, "UPDATE entrega SET status = 'ENVIADO' WHERE id_pedido = 2", "ck_entrega_rastreio_obrigatorio")
    for codigo in ("br000000003sp", "BR12345SP", "BR0000000033SP"):
        recusa(db, f"UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = '{codigo}' WHERE id_pedido = 2",
               "ck_entrega_rastreio_formato")
    recusa(db, "UPDATE entrega SET status = 'ENVIADO', codigo_rastreio = 'BR123456789SP' WHERE id_pedido = 2",
           "uq_entrega_rastreio")


@regra("trg_entrega_bu")
def test_rastreio_e_pedido_da_entrega_sao_imutaveis(db):
    recusa(db, "UPDATE entrega SET codigo_rastreio = 'BR000000004SP' WHERE id_pedido = 4", "trg_entrega_bu: código")
    recusa(db, "UPDATE entrega SET codigo_rastreio = NULL WHERE id_pedido = 4", "trg_entrega_bu: código")
    recusa(db, "UPDATE entrega SET id_pedido = 3 WHERE id_pedido = 2", "trg_entrega_bu: a entrega não troca")
    linhas(db, "UPDATE entrega SET codigo_rastreio = 'BR000000004SP' WHERE id_pedido = 2")


def test_atualizacao_da_entrega_carimba_horario(db):
    antes = um(db, "SELECT atualizado_em FROM entrega WHERE id_pedido = 4")[0]
    linhas(db, "UPDATE entrega SET status = 'ENTREGUE' WHERE id_pedido = 4")
    assert um(db, "SELECT atualizado_em FROM entrega WHERE id_pedido = 4")[0] > antes


# Estoque, catálogo, fornecedores e vendedores.

@regra("ck_produto_estoque_quantidade", "ck_produto_valor", "ck_produto_fornecedor_quantidade",
       "ck_produto_vendedor_quantidade")
def test_quantidades_e_valores_do_catalogo(db):
    recusa(db, "UPDATE produto_estoque SET quantidade = quantidade - 31 WHERE id_produto = 1 AND id_estoque = 1",
           "ck_produto_estoque_quantidade")
    linhas(db, "UPDATE produto_estoque SET quantidade = quantidade - 30 WHERE id_produto = 1 AND id_estoque = 1")
    recusa(db, "UPDATE produto SET valor = 0 WHERE id_produto = 1", "ck_produto_valor")
    recusa(db, "UPDATE produto_fornecedor SET quantidade = 0 WHERE id_fornecedor = 1", "ck_produto_fornecedor_quantidade")
    recusa(db, "UPDATE produto_vendedor SET quantidade = -1 WHERE id_vendedor = 1", "ck_produto_vendedor_quantidade")
    assert um(db, "SELECT em_estoque FROM vw_estoque_produto WHERE id_produto = 1") == (D("12"),)


def test_cnpj_unico_entre_fornecedores(db):
    recusa(db, "INSERT INTO fornecedor (razao_social, cnpj) VALUES ('Cópia', '45099748000121')", "uq_fornecedor_cnpj")
