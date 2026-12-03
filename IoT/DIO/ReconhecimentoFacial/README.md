# Reconhecimento Facial com TensorFlow — DIO

![Reconhecimento Facial](../../../docs/capas/48-reconhecimento-facial.png)

Resolução do desafio **Criando um Sistema de Reconhecimento Facial do Zero** da DIO: detectar e reconhecer mais de um rosto ao mesmo tempo com TensorFlow, usando uma rede de detecção e uma rede de classificação.

As imagens são do **[Labeled Faces in the Wild (LFW)](https://vis-www.cs.umass.edu/lfw/)**, um dataset acadêmico de fotos públicas de figuras públicas, muito usado em pesquisa de reconhecimento facial. As fotos ficam fora do repositório: os scripts baixam o LFW e geram os recortes localmente. Só os resultados e as figuras de demonstração são versionados.

## Desafio proposto

- [x] **Rede de detecção treinada para rostos:** [MTCNN](https://github.com/ipazc/mtcnn), sobre TensorFlow.
- [x] **Rede de classificação** para dar nome a cada rosto detectado: MobileNetV2 com transfer learning, em Keras.
- [x] **Mais de um rosto reconhecido na mesma imagem**, com caixa, nome e confiança, como na Figura 1 do enunciado.

![Primeira entrega](images/demo-primeira-entrega.png)

## Estrutura

- [`DesafioReconhecimentoFacial/`](DesafioReconhecimentoFacial/): **primeira entrega, fiel ao enunciado.**
  - [`preparar_dataset.py`](DesafioReconhecimentoFacial/preparar_dataset.py): a MTCNN recorta o rosto principal de cada foto das 7 pessoas com mais imagens no LFW (até 120 por pessoa). A divisão em treino, validação e teste é feita por pessoa, com semente fixa.
  - [`treinar.py`](DesafioReconhecimentoFacial/treinar.py): MobileNetV2 do ImageNet com uma nova cabeça softmax, aumento de dados e depois ajuste fino das últimas 40 camadas.
  - [`reconhecer.py`](DesafioReconhecimentoFacial/reconhecer.py): detecta todos os rostos de uma imagem e escreve nome e confiança em cada um.
  - **Resultado:** **84,7% de acurácia** no teste (111 rostos, 7 pessoas), com métricas em [`resultados/metricas.json`](DesafioReconhecimentoFacial/resultados/metricas.json).
- [`melhorando-repos/`](melhorando-repos/): **reconhecimento em conjunto aberto.**
  - O softmax da primeira entrega sempre escolhe uma das 7 pessoas, então quem não foi cadastrado recebe o nome de outra pessoa. Nos testes, isso aconteceu com 73% dos desconhecidos.
  - A evolução troca o classificador fechado por uma galeria de embeddings FaceNet com limiar escolhido na validação.
  - **Resultado:** 98,2% de acerto, nenhuma pessoa trocada por outra e só 1,7% de falsa aceitação.
  - A lógica (caixas, supressão de duplicatas, identificação, limiar e métricas) é testada com 100% de cobertura.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).

| Treino da primeira entrega | Matriz de confusão no teste |
|---|---|
| ![Treino](images/treino.png) | ![Matriz](images/matriz-confusao.png) |

A queda da acurácia de treino na época 21 acontece quando as últimas camadas da MobileNetV2 são descongeladas. O treino se recupera, e a validação não cai.

## Execução

```powershell
python -m pip install -r DesafioReconhecimentoFacial/requirements.txt
python -c "from sklearn.datasets import fetch_lfw_people; fetch_lfw_people(min_faces_per_person=40)"

cd DesafioReconhecimentoFacial
python preparar_dataset.py --lfw $HOME/scikit_learn_data/lfw_home/lfw_funneled
python treinar.py
python graficos.py
python reconhecer.py ..\dados\colagem.png --saida reconhecido.png

cd ..\melhorando-repos
python -m pip install -e .[modelo,dev]
python -m pytest                                   # 14 testes, 100% de cobertura
python scripts/preparar_desconhecidos.py --lfw $HOME/scikit_learn_data/lfw_home/lfw_funneled
python scripts/avaliar_conjunto_aberto.py
python scripts/demo_grupo.py --lfw $HOME/scikit_learn_data/lfw_home/lfw_funneled
```
