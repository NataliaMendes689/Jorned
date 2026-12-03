"""Escolha do limiar de similaridade no conjunto de validação, com pessoas que o modelo nunca viu."""


def escolher_limiar(similaridades_conhecidos, similaridades_desconhecidos, falsa_aceitacao_maxima=0.05):
    """
    Menor limiar cuja taxa de falsa aceitação (desconhecido recebendo um nome) fica dentro do
    máximo. Entre os limiares que cumprem isso, o menor é o que rejeita menos conhecidos.
    """
    if not similaridades_conhecidos or not similaridades_desconhecidos:
        raise ValueError("A validação precisa de exemplos conhecidos e desconhecidos")
    if not 0 <= falsa_aceitacao_maxima < 1:
        raise ValueError("A falsa aceitação máxima deve estar em [0, 1)")
    desconhecidos = sorted(similaridades_desconhecidos, reverse=True)
    permitidos = int(falsa_aceitacao_maxima * len(desconhecidos))
    # aceitar `permitidos` desconhecidos: o limiar fica logo acima do próximo
    corte = desconhecidos[permitidos]
    candidatos = sorted(s for s in similaridades_conhecidos if s > corte)
    return candidatos[0] if candidatos else corte + 1e-6


def taxas(similaridades_conhecidos, similaridades_desconhecidos, limiar):
    """Falsa rejeição (conhecido virando desconhecido) e falsa aceitação no limiar dado."""
    fr = sum(s < limiar for s in similaridades_conhecidos) / len(similaridades_conhecidos)
    fa = sum(s >= limiar for s in similaridades_desconhecidos) / len(similaridades_desconhecidos)
    return {"falsa_rejeicao": fr, "falsa_aceitacao": fa}
