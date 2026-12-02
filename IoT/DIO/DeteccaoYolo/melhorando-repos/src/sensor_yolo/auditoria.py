"""Auditoria de rótulos YOLO antes do treino."""
from pathlib import Path


def validar_linha(linha, num_classes):
    """Devolve a mensagem de erro de uma linha de rótulo, ou None se ela estiver correta."""
    partes = linha.split()
    if len(partes) != 5:
        return f"esperava 5 campos, encontrou {len(partes)}"
    try:
        classe = int(partes[0])
        valores = [float(v) for v in partes[1:]]
    except ValueError:
        return "campo não numérico"
    if not 0 <= classe < num_classes:
        return f"classe {classe} fora de 0..{num_classes - 1}"
    if any(not 0.0 <= v <= 1.0 for v in valores):
        return "coordenada fora de [0, 1]"
    if valores[2] == 0 or valores[3] == 0:
        return "caixa com largura ou altura zero"
    return None


def auditar(pasta_imagens: Path, pasta_rotulos: Path, num_classes):
    """Confere pares imagem/rótulo e o conteúdo de cada rótulo.

    Devolve um dicionário com erros por arquivo e a contagem de instâncias por classe.
    """
    extensoes = {".jpg", ".jpeg", ".png"}
    imagens = {p.stem for p in pasta_imagens.iterdir() if p.suffix.lower() in extensoes}
    rotulos = {p.stem: p for p in pasta_rotulos.glob("*.txt")}
    erros = {}
    for nome in sorted(imagens - rotulos.keys()):
        erros[nome] = ["imagem sem rótulo"]
    for nome in sorted(rotulos.keys() - imagens):
        erros[nome] = ["rótulo sem imagem"]
    instancias = {c: 0 for c in range(num_classes)}
    for nome in sorted(imagens & rotulos.keys()):
        for n, linha in enumerate(rotulos[nome].read_text().splitlines(), start=1):
            if not linha.strip():
                continue
            erro = validar_linha(linha, num_classes)
            if erro:
                erros.setdefault(nome, []).append(f"linha {n}: {erro}")
            else:
                instancias[int(linha.split()[0])] += 1
    return {"erros": erros, "instancias": instancias, "imagens": len(imagens)}
