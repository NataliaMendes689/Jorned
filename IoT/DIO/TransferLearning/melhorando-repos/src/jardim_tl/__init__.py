"""Lógica testável da câmera de jardim: métricas, limiar, decisão e escolha do modelo embarcado."""
from .decisao import Acao, Politica, resumir
from .embarcado import Candidato, escolher_modelo, tabela_markdown
from .limiar import LimiarInatingivel, escolher_limiar
from .metricas import Ponto, curva, matriz_confusao, precisao_revocacao

__all__ = [
    "Acao", "Candidato", "LimiarInatingivel", "Politica", "Ponto", "curva",
    "escolher_limiar", "escolher_modelo", "matriz_confusao", "precisao_revocacao",
    "resumir", "tabela_markdown",
]
