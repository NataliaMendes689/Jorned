"""
Identificação por embeddings: cada pessoa conhecida é representada pelo centróide normalizado dos
seus embeddings de treino, e um rosto só recebe um nome se estiver perto o bastante dele.
"""
import math

from rostos import DESCONHECIDO


def normalizar(vetor):
    norma = math.sqrt(sum(v * v for v in vetor))
    if norma == 0:
        raise ValueError("Embedding nulo não pode ser normalizado")
    return [v / norma for v in vetor]


def similaridade(a, b):
    """Cosseno entre vetores já normalizados."""
    if len(a) != len(b):
        raise ValueError(f"Dimensões diferentes: {len(a)} e {len(b)}")
    return sum(x * y for x, y in zip(a, b))


def centroides(embeddings_por_pessoa):
    """Média normalizada dos embeddings de cada pessoa."""
    resultado = {}
    for pessoa, vetores in embeddings_por_pessoa.items():
        if not vetores:
            raise ValueError(f"{pessoa} não tem embeddings")
        unitarios = [normalizar(v) for v in vetores]
        media = [sum(col) / len(unitarios) for col in zip(*unitarios)]
        resultado[pessoa] = normalizar(media)
    return resultado


def mais_proximo(embedding, galeria):
    """Pessoa da galeria mais parecida e a similaridade com ela."""
    if not galeria:
        raise ValueError("Galeria vazia")
    alvo = normalizar(embedding)
    return max(((p, similaridade(alvo, c)) for p, c in galeria.items()), key=lambda par: par[1])


def identificar(embedding, galeria, limiar):
    """Nome da pessoa mais próxima, ou `desconhecido` abaixo do limiar; devolve (nome, similaridade)."""
    pessoa, sim = mais_proximo(embedding, galeria)
    return (pessoa if sim >= limiar else DESCONHECIDO), sim
