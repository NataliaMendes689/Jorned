from pathlib import Path
import re
import unittest

BASE_DIR = Path(__file__).resolve().parent.parent
TF_DIR = BASE_DIR / "terraform"
OBS_DIR = BASE_DIR / "observability"


class McioIacPolicyTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tf_files = sorted(TF_DIR.rglob("*.tf"))
        self.tf_contents = {
            f.relative_to(TF_DIR).as_posix(): f.read_text(encoding="utf-8")
            for f in self.tf_files
        }
        self.all_tf = "\n".join(self.tf_contents.values())

    def test_estrutura_modular_terraform_presente(self) -> None:
        expected = [
            "versions.tf",
            "providers.tf",
            "variables.tf",
            "main.tf",
            "outputs.tf",
            "modules/network/main.tf",
            "modules/compute/main.tf",
            "modules/database/main.tf",
        ]
        for rel in expected:
            self.assertIn(rel, self.tf_contents, f"Arquivo Terraform ausente: {rel}")

    def test_sem_credenciais_hardcoded_e_com_secrets_manager(self) -> None:
        self.assertNotRegex(self.all_tf, r"AKIA[0-9A-Z]{16}")
        self.assertNotRegex(self.all_tf, r'(?i)(access_key|secret_key|password)\s*=\s*"[^"]+"')
        self.assertIn("manage_master_user_password = true", self.tf_contents["modules/database/main.tf"])

    def test_regras_seguranca_rede_e_criptografia(self) -> None:
        net_tf = self.tf_contents["modules/network/main.tf"]
        compute_tf = self.tf_contents["modules/compute/main.tf"]
        db_tf = self.tf_contents["modules/database/main.tf"]

        # Sem SSH (22) ou MySQL (3306) abertos para 0.0.0.0/0
        self.assertNotRegex(net_tf, r"from_port\s*=\s*22")
        self.assertNotRegex(re.sub(r"\s+", " ", net_tf), r'from_port = 3306.*?cidr_blocks = \["0\.0\.0\.0/0"\]')

        # IMDSv2 obrigatorio e EBS criptografado no EC2 Launch Template
        self.assertIn('http_tokens                 = "required"', compute_tf)
        self.assertIn("encrypted   = true", compute_tf)
        self.assertIn("AmazonSSMManagedInstanceCore", compute_tf)

        # RDS privado e criptografado
        self.assertIn("storage_encrypted           = true", db_tf)
        self.assertIn("publicly_accessible         = false", db_tf)

    def test_arquivos_observabilidade_existem(self) -> None:
        for name in ["prometheus.yml", "wordpress-alerts.yml", "docker-compose.observability.yml"]:
            path = OBS_DIR / name
            self.assertTrue(path.exists(), f"Faltando {path}")
            self.assertGreater(len(path.read_text(encoding="utf-8").strip()), 20)


if __name__ == "__main__":
    unittest.main()
