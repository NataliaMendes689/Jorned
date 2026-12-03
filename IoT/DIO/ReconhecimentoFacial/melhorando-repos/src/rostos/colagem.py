"""Posições de uma grade de fotos para montar a imagem de grupo da demonstração."""


def grade(quantidade, colunas, lado, espaco=0):
    """Canto superior esquerdo de cada foto e o tamanho total (largura, altura) da colagem."""
    if quantidade < 1 or colunas < 1 or lado < 1 or espaco < 0:
        raise ValueError("Quantidade, colunas e lado devem ser positivos, e o espaço não negativo")
    linhas = -(-quantidade // colunas)
    usadas = min(colunas, quantidade)
    posicoes = [(espaco + (i % colunas) * (lado + espaco), espaco + (i // colunas) * (lado + espaco))
                for i in range(quantidade)]
    return posicoes, (espaco + usadas * (lado + espaco), espaco + linhas * (lado + espaco))
