"""
Usa o FaceNet (rede treinada para separar identidades) como extrator de embeddings, monta a galeria
com os centróides do treino,
escolhe o limiar na validação (falsa aceitação de até 5%) e mede no teste com pessoas nunca vistas,
comparando com o softmax da primeira entrega, que sempre dá um nome.
"""
import json

import matplotlib.pyplot as plt
import numpy as np
import tensorflow as tf
from PIL import Image

from _caminhos import DADOS, MODELOS, RESULTADOS
from comum import PESSOAS, nome_legivel
from rostos import DESCONHECIDO
from rostos.identificacao import centroides, identificar, mais_proximo
from rostos.limiar import escolher_limiar, taxas
from rostos.metricas import resumo_conjunto_aberto

FALSA_ACEITACAO_MAXIMA = 0.05


class Extrator:
    """FaceNet de 512 dimensões; recebe recortes RGB de 160x160 e padroniza cada um internamente."""

    def __init__(self):
        from keras_facenet import FaceNet
        self.rede = FaceNet()

    def predict(self, lote, verbose=0):
        return self.rede.embeddings(np.asarray(lote).astype("uint8"))


def carregar_pasta(pasta):
    exemplos = []
    for pessoa_dir in sorted(p for p in pasta.iterdir() if p.is_dir()):
        for foto in sorted(pessoa_dir.glob("*.jpg")):
            exemplos.append((pessoa_dir.name, np.asarray(Image.open(foto).convert("RGB"), dtype="float32")))
    return exemplos


def embeddings(modelo, exemplos):
    if not exemplos:
        return []
    lote = np.stack([img for _, img in exemplos])
    return modelo.predict(lote, verbose=0).tolist()


def main():
    classificador = tf.keras.models.load_model(MODELOS / "classificador.keras")
    emb = Extrator()

    treino = carregar_pasta(DADOS / "treino")
    por_pessoa = {}
    for (pessoa, _), vetor in zip(treino, embeddings(emb, treino)):
        por_pessoa.setdefault(nome_legivel(pessoa), []).append(vetor)
    galeria = centroides(por_pessoa)

    def similaridades(exemplos):
        return [mais_proximo(v, galeria)[1] for v in embeddings(emb, exemplos)]

    val_conhecidos = carregar_pasta(DADOS / "validacao")
    val_desconhecidos = carregar_pasta(DADOS / "desconhecidos" / "validacao")
    s_conh, s_desc = similaridades(val_conhecidos), similaridades(val_desconhecidos)
    limiar = escolher_limiar(s_conh, s_desc, FALSA_ACEITACAO_MAXIMA)

    teste = [(nome_legivel(p), img) for p, img in carregar_pasta(DADOS / "teste")]
    teste += [(DESCONHECIDO, img) for _, img in carregar_pasta(DADOS / "desconhecidos" / "teste")]
    verdadeiros = [v for v, _ in teste]
    vetores = embeddings(emb, teste)
    preditos = [identificar(v, galeria, limiar)[0] for v in vetores]

    lote = np.stack([img for _, img in teste])
    softmax = classificador.predict(lote, verbose=0)
    preditos_softmax = [nome_legivel(PESSOAS[i]) if p >= 0.5 else DESCONHECIDO
                        for i, p in zip(softmax.argmax(1), softmax.max(1))]

    resultado = {
        "limiar_similaridade": limiar,
        "falsa_aceitacao_maxima_na_validacao": FALSA_ACEITACAO_MAXIMA,
        "validacao": taxas(s_conh, s_desc, limiar),
        "teste_galeria": resumo_conjunto_aberto(verdadeiros, preditos),
        "teste_softmax_primeira_entrega": resumo_conjunto_aberto(verdadeiros, preditos_softmax),
    }
    RESULTADOS.mkdir(exist_ok=True)
    (RESULTADOS / "conjunto_aberto.json").write_text(json.dumps(resultado, ensure_ascii=False, indent=2), encoding="utf-8")
    (MODELOS / "galeria.json").write_text(json.dumps({"limiar": limiar, "centroides": galeria}), encoding="utf-8")
    print(json.dumps(resultado, ensure_ascii=False, indent=2))

    plt.figure(figsize=(8, 4.5))
    plt.hist(s_conh, bins=25, alpha=0.7, label="pessoas da galeria (validação)", color="#4C6EF5")
    plt.hist(s_desc, bins=25, alpha=0.7, label="pessoas nunca vistas (validação)", color="#E8590C")
    plt.axvline(limiar, color="#212529", linestyle="--", label=f"limiar {limiar:.3f}")
    plt.xlabel("similaridade de cosseno com o centróide mais próximo")
    plt.ylabel("rostos")
    plt.title("Separação entre conhecidos e desconhecidos")
    plt.legend()
    plt.tight_layout()
    plt.savefig(RESULTADOS.parent.parent / "images" / "similaridades.png", dpi=120)


if __name__ == "__main__":
    main()
