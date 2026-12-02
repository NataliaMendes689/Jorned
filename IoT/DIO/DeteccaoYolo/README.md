# Detecção de Objetos com YOLO — DIO Sensores Inteligentes IoT

![Detecção YOLO](../../../docs/capas/32-deteccao-yolo.png)

Resolução do desafio de projeto **Sensores Inteligentes** da DIO: uma aplicação de visão computacional que usa a rede **YOLO** para detectar e classificar objetos em imagens digitais. Os objetos escolhidos foram **gatos e cachorros**.

## Estrutura

- [`DesafioYolo/`](DesafioYolo/): **primeira entrega.**
  1. [`preparar_dataset.py`](DesafioYolo/preparar_dataset.py) monta a base de dados: baixa as anotações oficiais do COCO 2017, seleciona cerca de 500 instâncias por classe e grava os rótulos no formato YOLO.
  2. [`treinar.py`](DesafioYolo/treinar.py) treina o **YOLO11n** por transfer learning, partindo dos pesos pré-treinados no COCO.
  3. [`detectar.py`](DesafioYolo/detectar.py) roda o modelo treinado em imagens, pastas, vídeos ou na webcam.
  4. [`resultados/`](DesafioYolo/resultados/) guarda as métricas de cada época (`results.csv`) e os hiperparâmetros usados (`args.yaml`).
- [`melhorando-repos/`](melhorando-repos/): **evolução para sensor inteligente.** A lógica vai para um pacote Python puro, com conversão COCO→YOLO com recorte, amostragem balanceada, auditoria de rótulos e um sensor de presença com histerese que transforma detecções em eventos JSON. São 30 testes com 100% de cobertura, que rodam no CI sem GPU. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): gráficos do treino.

## Resultado

Treino de 50 épocas numa GPU NVIDIA RTX, com imagens de 640 px. A validação usa 243 imagens com 288 instâncias:

| Classe | Precisão | Revocação | mAP50 | mAP50-95 |
|---|---|---|---|---|
| gato | 0,788 | 0,806 | 0,832 | 0,623 |
| cachorro | 0,729 | 0,685 | 0,697 | 0,476 |
| **todas** | **0,758** | **0,745** | **0,765** | **0,549** |

Inferência: cerca de 7,5 ms por imagem.

| Curvas de treino | Matriz de confusão |
|---|---|
| ![Curvas de treino](images/treino-curvas.png) | ![Matriz de confusão](images/matriz-confusao.png) |

## Como executar

```powershell
cd DesafioYolo
pip install -r requirements.txt   # instale antes o PyTorch com CUDA, se houver GPU
python preparar_dataset.py --destino ../dados --por-classe 500
python treinar.py --dados ../dados/data.yaml --epocas 50
python detectar.py --fonte minha-foto.jpg
```

Versão avançada:

```powershell
cd melhorando-repos
pytest -q                                  # 30 testes, 100% de cobertura
python scripts/auditar.py ../dados         # valida a base antes do treino
python scripts/sensor_video.py --pesos ../runs/gatos-cachorros/weights/best.pt --fonte 0
```

No Google Colab, o mesmo fluxo roda com `!python` em cada comando, usando a GPU gratuita.

## Sobre os dados

As fotos do COCO têm licenças individuais do Flickr. Por isso elas **não** ficam no repositório: o script reconstrói a mesma base de forma determinística, com semente fixa. Os pesos treinados (`*.pt`) também ficam fora do Git e são gerados pelo `treinar.py`.
