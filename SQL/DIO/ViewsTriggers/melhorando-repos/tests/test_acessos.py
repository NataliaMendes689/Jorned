"""Conexões como os usuários criados: o permitido funciona e o proibido falha com erro 1142."""
import pytest

from conftest import linhas, recusa

PERMITIDO = {
    "gerente": ["vw_empregados_por_departamento_local", "vw_departamentos_gerentes", "vw_projetos_mais_empregados",
                "vw_projetos_departamentos_gerentes", "vw_empregados_dependentes_gerentes", "vw_ficha_empregado"],
    "empregado": ["vw_projetos_mais_empregados", "vw_projetos_e_horas"],
}
PROIBIDO = {
    "gerente": ["vw_projetos_e_horas", "employee", "department", "dependent"],
    "empregado": ["vw_empregados_por_departamento_local", "vw_departamentos_gerentes",
                  "vw_projetos_departamentos_gerentes", "vw_empregados_dependentes_gerentes",
                  "vw_ficha_empregado", "employee", "department"],
}


def casos(tabela):
    return [pytest.param(tipo, nome, marks=pytest.mark.cobre(f"{'papel_' + tipo}:{nome}"), id=f"{tipo}-{nome}")
            for tipo, nomes in tabela.items() for nome in nomes]


@pytest.mark.parametrize("tipo, view", casos(PERMITIDO))
def test_select_permitido(como, tipo, view):
    assert len(linhas(como(tipo), f"SELECT * FROM {view}")) > 0


@pytest.mark.parametrize("tipo, tabela", [(t, n) for t, nomes in PROIBIDO.items() for n in nomes])
def test_select_proibido(como, tipo, tabela):
    recusa(como(tipo), f"SELECT * FROM {tabela}", 1142, "SELECT command denied")


@pytest.mark.cobre("papel_gerente", "papel_empregado")
def test_usuarios_recebem_so_o_papel(company):
    assert linhas(company, "SELECT from_user, to_user, to_host FROM mysql.role_edges "
                           "WHERE from_user LIKE 'papel\\_%' ORDER BY 1") == [
        ("papel_empregado", "bruno_empregado", "%"), ("papel_gerente", "ana_gerente", "%")]
    assert linhas(company, "SELECT COUNT(*) FROM mysql.tables_priv WHERE user IN ('ana_gerente', 'bruno_empregado')") == [(0,)]
    assert linhas(company, "SELECT user, default_role_user FROM mysql.default_roles ORDER BY 1") == [
        ("ana_gerente", "papel_gerente"), ("bruno_empregado", "papel_empregado")]


def test_gerente_reajusta_pela_ficha_mas_nao_muda_nome(como, company):
    gerente = como("gerente")
    linhas(gerente, "UPDATE vw_ficha_empregado SET salary = salary + 100 WHERE ssn = '100000006'")
    assert linhas(company, "SELECT salary FROM company_views.employee WHERE ssn = '100000006'")[0][0] == 8100
    recusa(gerente, "UPDATE vw_ficha_empregado SET fname = 'X' WHERE ssn = '100000006'", 1143, "UPDATE command denied")
    recusa(gerente, "UPDATE vw_ficha_empregado SET dno = 1 WHERE ssn = '100000006'", 1369)


def test_empregado_nao_altera_nada(como):
    recusa(como("empregado"), "UPDATE vw_ficha_empregado SET salary = 1 WHERE ssn = '100000006'", 1142)
