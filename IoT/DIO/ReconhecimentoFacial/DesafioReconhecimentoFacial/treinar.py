"""
Treina a rede de classificação: MobileNetV2 pré-treinada no ImageNet com uma nova cabeça para as
pessoas do LFW. Primeiro só a cabeça; depois um ajuste fino das últimas camadas com taxa baixa.
"""
import json

import numpy as np
import tensorflow as tf
from sklearn.metrics import classification_report, confusion_matrix

from comum import DADOS, MODELOS, PESSOAS, RESULTADOS, SEMENTE, TAMANHO, nome_legivel

tf.keras.utils.set_random_seed(SEMENTE)


def carregar(split, embaralhar):
    return tf.keras.utils.image_dataset_from_directory(
        DADOS / split, class_names=PESSOAS, image_size=(TAMANHO, TAMANHO),
        batch_size=32, shuffle=embaralhar, seed=SEMENTE)


def construir():
    base = tf.keras.applications.MobileNetV2(
        input_shape=(TAMANHO, TAMANHO, 3), include_top=False, weights="imagenet")
    base.trainable = False
    aumento = tf.keras.Sequential([
        tf.keras.layers.RandomFlip("horizontal"),
        tf.keras.layers.RandomRotation(0.05),
        tf.keras.layers.RandomZoom(0.1),
        tf.keras.layers.RandomBrightness(0.15),
    ])
    entrada = tf.keras.Input((TAMANHO, TAMANHO, 3))
    x = aumento(entrada)
    x = tf.keras.applications.mobilenet_v2.preprocess_input(x)
    x = base(x, training=False)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    x = tf.keras.layers.Dropout(0.3)(x)
    saida = tf.keras.layers.Dense(len(PESSOAS), activation="softmax")(x)
    return tf.keras.Model(entrada, saida), base


def main():
    treino, validacao, teste = carregar("treino", True), carregar("validacao", False), carregar("teste", False)
    modelo, base = construir()
    parar = tf.keras.callbacks.EarlyStopping(patience=4, restore_best_weights=True)

    modelo.compile(optimizer=tf.keras.optimizers.Adam(1e-3), loss="sparse_categorical_crossentropy", metrics=["accuracy"])
    h1 = modelo.fit(treino, validation_data=validacao, epochs=20, callbacks=[parar], verbose=2)

    base.trainable = True
    for camada in base.layers[:-40]:
        camada.trainable = False
    modelo.compile(optimizer=tf.keras.optimizers.Adam(1e-5), loss="sparse_categorical_crossentropy", metrics=["accuracy"])
    h2 = modelo.fit(treino, validation_data=validacao, epochs=15, callbacks=[parar], verbose=2)

    y_true = np.concatenate([y.numpy() for _, y in teste])
    y_prob = modelo.predict(teste, verbose=0)
    y_pred = y_prob.argmax(axis=1)
    nomes = [nome_legivel(p) for p in PESSOAS]

    MODELOS.mkdir(exist_ok=True)
    RESULTADOS.mkdir(exist_ok=True)
    modelo.save(MODELOS / "classificador.keras")
    relatorio = classification_report(y_true, y_pred, target_names=nomes, output_dict=True, zero_division=0)
    json.dump({
        "pessoas": nomes,
        "acuracia_teste": relatorio["accuracy"],
        "por_pessoa": {n: {k: relatorio[n][k] for k in ("precision", "recall", "f1-score", "support")} for n in nomes},
        "matriz_confusao": confusion_matrix(y_true, y_pred).tolist(),
        "historico": {
            "cabeca": {k: [float(v) for v in vs] for k, vs in h1.history.items()},
            "ajuste_fino": {k: [float(v) for v in vs] for k, vs in h2.history.items()},
        },
    }, open(RESULTADOS / "metricas.json", "w", encoding="utf-8"), ensure_ascii=False, indent=2)
    print(f"Acurácia no teste: {relatorio['accuracy']:.3f}")


if __name__ == "__main__":
    main()
