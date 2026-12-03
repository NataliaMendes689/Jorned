"""Calibração do limiar de rejeição e métricas do interpretador.

As métricas separam o erro perigoso (executar a intenção errada) da rejeição, que é segura:
o assistente só pede para repetir.
"""
import math
from collections import Counter

import numpy as np

from .dados import FORA
from .interpretador import Comando, Interpretador
from .rede import Rede

FRASES_AUDIO = (
    ("Acenda a luz da sala", "LIGAR_LUZ", "sala", 1),
    ("Apague a luz do quarto", "DESLIGAR_LUZ", "quarto", 0),
    ("Liga a lâmpada da cozinha, por favor", "LIGAR_LUZ", "cozinha", 1),
    ("Desligue as luzes da garagem", "DESLIGAR_LUZ", "garagem", 0),
    ("Acenda as luzes de todos os cômodos", "LIGAR_LUZ", "todos", 1),
    ("Apaga todas as luzes", "DESLIGAR_LUZ", "todos", 0),
    ("Abra o portão da garagem", "ABRIR_PORTAO", None, 1),
    ("Casa, feche o portão", "FECHAR_PORTAO", None, 0),
    ("Levante o portão agora", "ABRIR_PORTAO", None, 1),
    ("Ligue o ventilador do quarto", "LIGAR_VENTILADOR", None, 2),
    ("Desliga o ventilador", "DESLIGAR_VENTILADOR", None, 0),
    ("Coloque o ventilador na velocidade três", "VELOCIDADE_VENTILADOR", None, 3),
    ("Deixa o ventilador na velocidade um", "VELOCIDADE_VENTILADOR", None, 1),
    ("Dispare o alarme", "LIGAR_ALARME", None, 1),
    ("Ative a sirene", "LIGAR_ALARME", None, 1),
    ("Desative o alarme da casa", "DESLIGAR_ALARME", None, 0),
    ("Silencie a sirene", "DESLIGAR_ALARME", None, 0),
    ("Como está a casa?", "STATUS", None, 0),
    ("Qual o estado dos dispositivos?", "STATUS", None, 0),
    ("Assistente, acende a luz da sala pra mim", "LIGAR_LUZ", "sala", 1),
)
"""Comandos falados para a avaliação com áudio: frase, intenção, alvo e valor esperados."""

FORA_AUDIO = ("Que horas são?", "Toque uma música animada", "Qual a previsão do tempo para amanhã?",
              "Conte uma piada", "Ligue a televisão")
"""Frases faladas que o assistente deve recusar."""


def calibrar_limiar(rede: Rede, frases_fora: list[str], taxa_maxima: float = 0.05, piso: float = 0.5) -> float:
    """Menor limiar (nunca abaixo de `piso`) com falsa aceitação <= `taxa_maxima` nas frases de calibração."""
    probs = rede.probabilidades(frases_fora)
    aceitas = sorted(float(probs[k, i]) for k, i in enumerate(probs.argmax(axis=1)) if rede.classes[i] != FORA)
    permitidas = math.floor(taxa_maxima * len(frases_fora))
    if len(aceitas) <= permitidas:
        return piso
    return max(piso, float(np.nextafter(aceitas[-(permitidas + 1)], 1.0)))


def metricas_intencao(interpretador: Interpretador, rotulados: list[tuple[str, str]]) -> dict:
    """Acertos, erros e rejeições da classificação de intenção, com as confusões mais comuns."""
    confusoes = Counter()
    corretas = rejeitadas = 0
    for frase, esperado in rotulados:
        obtido, _ = interpretador.classificar(frase)
        if obtido is None:
            rejeitadas += 1
        elif obtido == esperado:
            corretas += 1
        else:
            confusoes[f"{esperado} -> {obtido}"] += 1
    total, erradas = len(rotulados), sum(confusoes.values())
    return {"total": total, "corretas": corretas, "erradas": erradas, "rejeitadas": rejeitadas,
            "acuracia": round(corretas / total, 4), "taxa_erro": round(erradas / total, 4),
            "taxa_rejeicao": round(rejeitadas / total, 4), "confusoes": dict(confusoes.most_common(5))}


def falsa_aceitacao(interpretador: Interpretador, frases_fora: list[str]) -> dict:
    """Quantas frases fora do escopo o interpretador aceitaria como comando."""
    aceitas = [f for f in frases_fora if interpretador.classificar(f)[0] is not None]
    return {"total": len(frases_fora), "aceitas": len(aceitas),
            "taxa_falsa_aceitacao": round(len(aceitas) / len(frases_fora), 4), "exemplos_aceitos": aceitas}


def comando_confere(comando: Comando | None, intencao: str, alvo: str | None, valor: int) -> bool:
    """O comando completo (intenção e parâmetros) é o esperado?"""
    return comando is not None and (comando.intencao, comando.alvo, comando.valor) == (intencao, alvo, valor)
