"""Escolhe o modelo que cabe no dispositivo embarcado.

A acurácia sozinha não decide: um modelo de 500 MB que leva meio segundo por
imagem numa CPU modesta não serve para uma câmera alimentada por bateria.
Primeiro filtramos pelo orçamento; depois vence a maior acurácia; empates vão
para o modelo menor.
"""
from dataclasses import dataclass


@dataclass(frozen=True)
class Candidato:
    nome: str
    tamanho_mb: float
    latencia_ms: float
    acuracia: float

    def cabe(self, max_mb, max_ms):
        return self.tamanho_mb <= max_mb and self.latencia_ms <= max_ms


def escolher_modelo(candidatos, max_mb, max_ms):
    """Devolve o melhor candidato dentro do orçamento, ou None se nenhum couber."""
    viaveis = [c for c in candidatos if c.cabe(max_mb, max_ms)]
    if not viaveis:
        return None
    return max(viaveis, key=lambda c: (c.acuracia, -c.tamanho_mb))


def tabela_markdown(candidatos, max_mb, max_ms):
    """Tabela comparativa pronta para o README, marcando quem cabe no orçamento."""
    linhas = [
        "| Modelo | Tamanho (MB) | Latência CPU (ms) | Acurácia | Cabe? |",
        "|---|---:|---:|---:|:---:|",
    ]
    for c in candidatos:
        marca = "sim" if c.cabe(max_mb, max_ms) else "não"
        linhas.append(f"| {c.nome} | {c.tamanho_mb:.1f} | {c.latencia_ms:.1f} | "
                      f"{c.acuracia:.1%} | {marca} |")
    return "\n".join(linhas)
