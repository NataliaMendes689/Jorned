"""Primeira entrega: os scripts rodam como no enunciado e os backups versionados restauram."""
from decimal import Decimal

from conftest import PRIMEIRA_ENTREGA, linhas
from despejo import restaurar

BACKUP = PRIMEIRA_ENTREGA / "backup"


def test_scripts_produzem_os_pedidos_esperados(primeira):
    assert linhas(primeira, "SELECT @r1, @r2, @r3") == [("ok", "parcial: segundo item desfeito", "erro: rollback total")]
    assert linhas(primeira, "SELECT id_pedido, id_cliente, total FROM ecommerce.pedido") == [
        (1, 1, Decimal("99.80")), (3, 3, Decimal("148.90")), (4, 2, Decimal("49.90"))]
    assert linhas(primeira, "SELECT estoque FROM ecommerce.produto ORDER BY 1 DESC") == [(7,), (4,), (1,)]
    assert linhas(primeira, "SELECT pontos FROM fidelidade.conta ORDER BY id_conta") == [(120,), (80,)]


def test_backups_versionados_restauram_dados_e_objetos(primeira):
    esperado = linhas(primeira, "CHECKSUM TABLE ecommerce.pedido, ecommerce.produto, fidelidade.movimento")
    linhas(primeira, "DROP DATABASE ecommerce")
    linhas(primeira, "DROP DATABASE fidelidade")
    restaurar((BACKUP / "ecommerce_fidelidade.sql").read_bytes())
    assert linhas(primeira, "CHECKSUM TABLE ecommerce.pedido, ecommerce.produto, fidelidade.movimento") == esperado
    linhas(primeira, "DROP DATABASE IF EXISTS ecommerce_restaurado")
    linhas(primeira, "CREATE DATABASE ecommerce_restaurado")
    restaurar((BACKUP / "ecommerce.sql").read_bytes(), "ecommerce_restaurado")
    assert linhas(primeira, "SELECT COUNT(*), SUM(total) FROM ecommerce_restaurado.pedido") == [(3, Decimal("298.60"))]
    assert sorted(linhas(primeira, "SELECT routine_schema, routine_name FROM information_schema.routines "
                                   "WHERE routine_schema IN ('ecommerce', 'ecommerce_restaurado', 'fidelidade')")) == [
        ("ecommerce", "sp_finalizar_pedido"), ("ecommerce_restaurado", "sp_finalizar_pedido"),
        ("fidelidade", "sp_creditar")]
    assert linhas(primeira, "SELECT trigger_name FROM information_schema.triggers WHERE trigger_schema = 'fidelidade'"
                  ) == [("trg_movimento_after_insert",)]
    assert linhas(primeira, "SELECT event_name FROM information_schema.events WHERE event_schema = 'fidelidade'"
                  ) == [("ev_limpar_movimentos",)]
    linhas(primeira, "DROP DATABASE ecommerce_restaurado")
