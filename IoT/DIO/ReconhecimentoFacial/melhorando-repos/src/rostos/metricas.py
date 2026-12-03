"""Métricas de conjunto aberto: o rótulo verdadeiro de quem não está na galeria é `desconhecido`."""
from rostos import DESCONHECIDO


def matriz_confusao(verdadeiros, preditos, rotulos):
    if len(verdadeiros) != len(preditos):
        raise ValueError("Listas de tamanhos diferentes")
    indice = {r: i for i, r in enumerate(rotulos)}
    matriz = [[0] * len(rotulos) for _ in rotulos]
    for v, p in zip(verdadeiros, preditos):
        matriz[indice[v]][indice[p]] += 1
    return matriz


def resumo_conjunto_aberto(verdadeiros, preditos):
    """
    acerto_conhecidos: conhecidos com o nome certo; confusao: conhecidos com o nome de outra pessoa;
    falsa_rejeicao: conhecidos marcados como desconhecidos; falsa_aceitacao: desconhecidos com nome.
    """
    pares = list(zip(verdadeiros, preditos))
    conhecidos = [(v, p) for v, p in pares if v != DESCONHECIDO]
    desconhecidos = [(v, p) for v, p in pares if v == DESCONHECIDO]
    if not conhecidos or not desconhecidos:
        raise ValueError("A avaliação precisa de conhecidos e desconhecidos")
    n = len(conhecidos)
    return {
        "acerto_conhecidos": sum(v == p for v, p in conhecidos) / n,
        "confusao": sum(p not in (v, DESCONHECIDO) for v, p in conhecidos) / n,
        "falsa_rejeicao": sum(p == DESCONHECIDO for _, p in conhecidos) / n,
        "falsa_aceitacao": sum(p != DESCONHECIDO for _, p in desconhecidos) / len(desconhecidos),
        "conhecidos": n,
        "desconhecidos": len(desconhecidos),
    }
