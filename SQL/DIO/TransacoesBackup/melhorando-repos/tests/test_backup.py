"""Parte 3: backup com mysqldump, DROP DATABASE e restauração, conferindo dados e objetos programados."""
import pytest

from conftest import linhas
from despejo import backup, cliente, restaurar

BANCOS = ("loja_tx", "fidelidade_tx")


def checksums(conexao, *bancos):
    tabelas = [f"{banco}.{tabela}" for banco in bancos for (tabela,) in linhas(
        conexao, "SELECT table_name FROM information_schema.tables WHERE table_schema = %s ORDER BY 1", banco)]
    return {tabela.split(".", 1)[1] if len(bancos) == 1 else tabela: soma
            for tabela, soma in linhas(conexao, "CHECKSUM TABLE " + ", ".join(tabelas))}


def objetos(conexao, *bancos):
    marcadores = ", ".join(["%s"] * len(bancos))
    return sorted(linhas(conexao, f"""
        SELECT routine_schema, routine_name FROM information_schema.routines WHERE routine_schema IN ({marcadores})
        UNION ALL SELECT trigger_schema, trigger_name FROM information_schema.triggers WHERE trigger_schema IN ({marcadores})
        UNION ALL SELECT event_schema, event_name FROM information_schema.events WHERE event_schema IN ({marcadores})""",
        *bancos * 3))


def test_backup_drop_e_restauracao_devolvem_os_dois_bancos_iguais(loja):
    linhas(loja, "CALL sp_registrar_pedido(1, 1, 2, @p)")
    antes, programados = checksums(loja, *BANCOS), objetos(loja, *BANCOS)
    dump = backup(*BANCOS)
    for banco in BANCOS:
        linhas(loja, f"DROP DATABASE {banco}")
    assert objetos(loja, *BANCOS) == []
    restaurar(dump)
    assert checksums(loja, *BANCOS) == antes
    assert objetos(loja, *BANCOS) == programados
    assert len(programados) == 9
    assert b"CREATE DATABASE /*!32312 IF NOT EXISTS*/ `fidelidade_tx`" in dump


def test_dump_de_um_banco_restaura_com_outro_nome_e_funciona(loja):
    dump = backup("loja_tx")
    linhas(loja, "DROP DATABASE IF EXISTS loja_restaurada")
    linhas(loja, "CREATE DATABASE loja_restaurada")
    restaurar(dump, "loja_restaurada")
    try:
        assert checksums(loja, "loja_restaurada") == checksums(loja, "loja_tx")
        assert [nome for _, nome in objetos(loja, "loja_restaurada")] == sorted(
            nome for _, nome in objetos(loja, "loja_tx"))
        linhas(loja, "CALL loja_restaurada.sp_registrar_pedido(3, 2, 1, @p)")
        assert linhas(loja, "SELECT estoque FROM loja_restaurada.produto WHERE id_produto = 2") == [(4,)]
        assert linhas(loja, "SELECT estoque FROM loja_tx.produto WHERE id_produto = 2") == [(5,)]
    finally:
        linhas(loja, "DROP DATABASE loja_restaurada")


@pytest.mark.parametrize(("ambiente", "no_path", "inicio"), [
    ({"MYSQL_PORT": "1234"}, True, ["mysqldump", "--protocol=TCP", "--host=127.0.0.1", "--port=1234"]),
    ({"MYSQL_CLIENTE": "docker"}, True, ["docker", "compose", "exec", "-T"]),
    ({}, False, ["docker", "compose", "exec", "-T"]),
])
def test_escolha_do_cliente(monkeypatch, ambiente, no_path, inicio):
    monkeypatch.setattr("despejo.shutil.which", lambda programa: "/usr/bin/" + programa if no_path else None)
    assert cliente("mysqldump", ambiente)[:len(inicio)] == inicio
