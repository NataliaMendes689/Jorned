from pathlib import Path
import sqlite3
import unittest

BASE_DIR = Path(__file__).resolve().parent


def load_named_queries(sql_path: Path) -> dict[str, str]:
    queries: dict[str, list[str]] = {}
    current_name: str | None = None
    for line in sql_path.read_text(encoding="utf-8").splitlines():
        if line.strip().startswith("-- @name:"):
            current_name = line.split(":", 1)[1].strip()
            queries[current_name] = []
        elif current_name is not None:
            queries[current_name].append(line)
    return {name: "\n".join(lines).strip() for name, lines in queries.items()}


class SqlMelhorandoReposTest(unittest.TestCase):
    def setUp(self) -> None:
        self.conn = sqlite3.connect(":memory:")
        self.conn.row_factory = sqlite3.Row
        self.conn.execute("PRAGMA foreign_keys = ON;")
        self.conn.executescript((BASE_DIR / "01_schema_normalized.sql").read_text(encoding="utf-8"))
        self.conn.executescript((BASE_DIR / "02_seed_and_dml.sql").read_text(encoding="utf-8"))

    def tearDown(self) -> None:
        self.conn.close()

    def test_schema_e_seed_mantem_integridade_e_soft_delete(self) -> None:
        clientes = self.conn.execute("SELECT COUNT(*) FROM tb_clientes").fetchone()[0]
        vendedores_ativos = self.conn.execute("SELECT COUNT(*) FROM tb_vendedores WHERE ativo = 1").fetchone()[0]
        vendedora_inativa = self.conn.execute("SELECT ativo FROM tb_vendedores WHERE matricula = '00400'").fetchone()[0]
        clean = self.conn.execute("SELECT nome, embalagem, preco_lista FROM tb_produtos WHERE produto = '1037797'").fetchone()

        self.assertEqual(clientes, 3)
        self.assertEqual(vendedores_ativos, 4)
        self.assertEqual(vendedora_inativa, 0)
        self.assertEqual(clean["nome"], "Clean - 350ML - Laranja")
        self.assertEqual(clean["embalagem"], "Lata")
        self.assertAlmostEqual(clean["preco_lista"], 5.50)

    def test_constraints_rejeitam_dados_invalidos(self) -> None:
        # CHECK preco_lista > 0
        with self.assertRaises(sqlite3.IntegrityError):
            self.conn.execute(
                "INSERT INTO tb_produtos (produto, nome, embalagem, tamanho, sabor, preco_lista) "
                "VALUES ('9999', 'Produto Invalido', 'Lata', '350 ml', 'Limao', -2.0)"
            )

        # CHECK sexo IN ('M', 'F', 'O')
        with self.assertRaises(sqlite3.IntegrityError):
            self.conn.execute(
                "INSERT INTO tb_clientes (cpf, nome, endereco1, bairro, cidade, estado, cep, data_nascimento, sexo, limite_credito) "
                "VALUES ('12345678901', 'Teste', 'Rua A', 'Centro', 'Sorocaba', 'SP', '18000000', '2000-01-01', 'X', 100.0)"
            )

        # FOREIGN KEY bloqueia venda para cliente inexistente
        with self.assertRaises(sqlite3.IntegrityError):
            self.conn.execute(
                "INSERT INTO tb_vendas (cpf_cliente, matricula_vendedor, data_venda) "
                "VALUES ('00000000000', '00233', '2026-10-15')"
            )

    def test_consultas_analiticas_cte_e_window_functions(self) -> None:
        queries = load_named_queries(BASE_DIR / "03_analytics_queries.sql")
        self.assertEqual(
            set(queries.keys()),
            {
                "ranking_vendedores_comissao",
                "curva_abc_produtos",
                "clientes_risco_credito",
                "receita_por_embalagem_sabor",
            },
        )

        ranking = self.conn.execute(queries["ranking_vendedores_comissao"]).fetchall()
        self.assertEqual(ranking[0]["matricula"], "00810")
        self.assertEqual(ranking[0]["posicao"], 1)
        self.assertAlmostEqual(ranking[0]["faturamento_total"], 2846.00)
        self.assertAlmostEqual(ranking[0]["comissao_estimada"], 512.28)

        curva_abc = self.conn.execute(queries["curva_abc_produtos"]).fetchall()
        self.assertEqual(curva_abc[0]["produto"], "1004327")
        self.assertEqual(curva_abc[0]["classe_abc"], "A")
        self.assertAlmostEqual(curva_abc[-1]["percentual_acumulado"], 100.0)

        risco = self.conn.execute(queries["clientes_risco_credito"]).fetchall()
        self.assertEqual(risco[0]["cpf"], "99887766554")
        self.assertEqual(risco[0]["faixa_risco"], "ALTO")
        self.assertAlmostEqual(risco[0]["percentual_utilizado"], 91.67)

        embalagem = self.conn.execute(queries["receita_por_embalagem_sabor"]).fetchall()
        self.assertEqual(embalagem[0]["sabor"], "Melância")
        self.assertEqual(embalagem[0]["embalagem"], "Lata")


if __name__ == "__main__":
    unittest.main()
