"""Leitura dos scripts .sql para drivers que executam um comando por vez (o PyMySQL não entende DELIMITER)."""
from pathlib import Path

MARCADOR = "-- @name:"


def comandos(texto: str) -> list[str]:
    """Divide um script em comandos, respeitando `DELIMITER` e ignorando linhas só de comentário."""
    delimitador, atual, saida = ";", [], []
    for linha in texto.splitlines():
        limpa = linha.strip()
        if limpa.upper().startswith("DELIMITER "):
            delimitador = limpa.split(None, 1)[1]
            continue
        if not limpa or limpa.startswith("--"):
            continue
        atual.append(linha.rstrip())
        if limpa.endswith(delimitador):
            atual[-1] = atual[-1][: -len(delimitador)]
            saida.append("\n".join(atual).strip())
            atual = []
    if atual:
        saida.append("\n".join(atual).strip())
    return saida


def consultas(texto: str) -> dict[str, str]:
    """Separa as consultas marcadas com `-- @name: nome`; cada bloco termina na próxima marca."""
    blocos, nome = {}, None
    for linha in texto.splitlines():
        if linha.startswith(MARCADOR):
            nome = linha[len(MARCADOR):].strip()
            if nome in blocos:
                raise ValueError(f"consulta duplicada: {nome}")
            blocos[nome] = []
        elif nome is not None:
            blocos[nome].append(linha)
    return {nome: _unico(nome, "\n".join(linhas)) for nome, linhas in blocos.items()}


def _unico(nome: str, bloco: str) -> str:
    partes = comandos(bloco)
    if len(partes) != 1:
        raise ValueError(f"a consulta {nome} deve ter exatamente um comando, tem {len(partes)}")
    return partes[0]


def executar(conexao, caminho: Path) -> int:
    """Executa todos os comandos do arquivo na conexão e devolve quantos foram executados."""
    lista = comandos(caminho.read_text(encoding="utf-8"))
    with conexao.cursor() as cursor:
        for comando in lista:
            cursor.execute(comando)
    return len(lista)
