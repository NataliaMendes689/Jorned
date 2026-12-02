# Reconhecimento de Imagens com Transfer Learning — DIO

![Transfer Learning](../../../docs/capas/40-transfer-learning.png)

Resolução do desafio de projeto **Reconhecimento de Imagens com Transfer Learning** da DIO. O roteiro segue o notebook de transfer learning do ml4a: treinar uma CNN do zero e comparar com uma **VGG16 pré-treinada no ImageNet**, congelada, com uma nova camada de saída. A implementação usa PyTorch.

**Aplicação de IoT:** uma câmera de jardim que distingue o **dente-de-leão** (erva daninha) do **tussilago**, uma flor amarela muito parecida. As duas classes vêm do [Oxford Flowers 102](https://www.robots.ox.ac.uk/~vgg/data/flowers/102/): classe 50, *common dandelion*, e classe 12, *colt's foot*.

> Por que não dente-de-leão × margarida? Testamos esse par primeiro, e os dois modelos acertaram 100%, porque a cor sozinha separa as classes. Com duas flores amarelas, a diferença está na forma, e aí o transfer learning faz diferença.

## Estrutura

- [`DesafioTransferLearning/`](DesafioTransferLearning/): **primeira entrega.**
  1. [`preparar_dataset.py`](DesafioTransferLearning/preparar_dataset.py) baixa o Flowers 102 pelo torchvision, com conferência de checksum. Depois separa as duas classes em treino, validação e teste (70/15/15) com semente fixa.
  2. [`treinar.py`](DesafioTransferLearning/treinar.py) treina os dois modelos:
     - `cnn`: 4 convoluções de 32 filtros, densa de 256 e dropout, a arquitetura do ml4a;
     - `vgg16`: todas as camadas congeladas, com a última camada trocada por 4096 → 2.
  3. [`graficos.py`](DesafioTransferLearning/graficos.py) compara as curvas de validação e as matrizes de confusão.
  4. [`classificar.py`](DesafioTransferLearning/classificar.py) classifica fotos novas.
  5. [`resultados/`](DesafioTransferLearning/resultados/) guarda o histórico por época e as métricas de teste em JSON.
- [`melhorando-repos/`](melhorando-repos/): **evolução para uso embarcado.**
  - MobileNetV3-Small × VGG16 comparadas por tamanho, latência na CPU e acurácia: 6,4 MB e 1 ms contra 537 MB e 80 ms, com a mesma acurácia.
  - Limiar escolhido na validação para dar alta precisão ao dente-de-leão, com a faixa "incerto". No teste, nenhum tussilago foi arrancado.
  - Exportação ONNX e câmera rodando só com onnxruntime.
  - A lógica fica no pacote puro `jardim_tl`, com 28 testes e 100% de cobertura.

  Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): gráficos.

## Resultado

São 125 imagens de treino, 27 de validação e 27 de teste, numa GPU NVIDIA RTX:

| Modelo | Épocas | Parâmetros treináveis | Acurácia no teste |
|---|---:|---:|---:|
| CNN do zero | 100 | 1.209.058 | 81,5% |
| VGG16 congelada | 10 | **8.194** (de 134 milhões) | **96,3%** |

Com poucas imagens, a CNN do zero decora o treino. Depois da época 20, a perda de validação sobe e oscila. A VGG16 já chega sabendo reconhecer bordas, texturas e formas, então basta ajustar a última camada. Ela treina 150 vezes menos parâmetros, em 10 épocas, e erra uma única imagem.

![Curvas de validação](images/comparacao-validacao.png)

![Matrizes de confusão](images/matrizes-confusao.png)

## Como executar

```powershell
cd DesafioTransferLearning
pip install -r requirements.txt   # instale antes o PyTorch com CUDA, se houver GPU
python preparar_dataset.py --destino ../dados
python treinar.py --modelo cnn
python treinar.py --modelo vgg16
python graficos.py
python classificar.py --modelo vgg16 minha-foto.jpg
```

Versão avançada:

```powershell
cd melhorando-repos
pytest -q                                         # 28 testes, 100% de cobertura
python scripts/treinar_embarcado.py --modelo mobilenet_v3
python scripts/escolher_limiar.py --precisao 1.0
python scripts/camera_jardim.py --modelo ../runs/mobilenet_v3.onnx foto.jpg
```

No Google Colab, o mesmo fluxo roda com `!python` em cada comando.

## Sobre os dados

As imagens do Flowers 102 **não** ficam no repositório: o `preparar_dataset.py` reconstrói a mesma base de forma determinística. Os pesos treinados (`*.pt` e `*.onnx`) também ficam fora do Git.
