"""mysqldump e mysql: usa o cliente do PATH (CI) e, se não houver, o do container do docker compose (local)."""
import os
import shutil
import subprocess

from conftest import RAIZ, SENHA

OPCOES_DUMP = ("--single-transaction", "--routines", "--triggers", "--events",
               "--skip-dump-date", "--set-gtid-purged=OFF")


def cliente(programa: str, ambiente=os.environ) -> list[str]:
    """Comando base do cliente; MYSQL_CLIENTE=docker força o container mesmo com cliente local."""
    if ambiente.get("MYSQL_CLIENTE") != "docker" and shutil.which(programa):
        return [programa, "--protocol=TCP", "--host=" + ambiente.get("MYSQL_HOST", "127.0.0.1"),
                "--port=" + ambiente.get("MYSQL_PORT", "53310"), "--user=" + ambiente.get("MYSQL_USER", "root")]
    return ["docker", "compose", "exec", "-T", "-e", "MYSQL_PWD=" + SENHA, "mysql", programa, "--user=root"]


def rodar(programa: str, *argumentos: str, entrada: bytes | None = None) -> bytes:
    resultado = subprocess.run(cliente(programa) + list(argumentos), input=entrada, capture_output=True,
                               cwd=RAIZ, env={**os.environ, "MYSQL_PWD": SENHA}, check=True)
    return resultado.stdout


def backup(*bancos: str) -> bytes:
    """Um banco: dump sem CREATE DATABASE, restaurável com outro nome. Vários: --databases."""
    alvo = bancos if len(bancos) == 1 else ("--databases", *bancos)
    return rodar("mysqldump", *OPCOES_DUMP, *alvo)


def restaurar(dump: bytes, banco: str | None = None) -> None:
    rodar("mysql", "--default-character-set=utf8mb4", *([banco] if banco else []), entrada=dump)
