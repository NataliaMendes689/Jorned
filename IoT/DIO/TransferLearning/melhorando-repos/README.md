# Câmera de jardim com transfer learning — `melhorando-repos`

Evolução da [primeira entrega](../DesafioTransferLearning/). A pergunta deixa de ser "qual modelo acerta mais?" e passa a ser "qual modelo cabe na câmera, e quando ela deve arrancar a planta?". A lógica de decisão fica no pacote `jardim_tl`, em Python puro, testado sem GPU e sem PyTorch.

```mermaid
flowchart LR
    Dados["Flowers 102<br/>dente-de-leão × tussilago"] --> Treino["treinar_embarcado.py<br/>MobileNetV3 e VGG16"]
    Treino -->|"ONNX + latência + probabilidades"| Escolha["embarcado.py<br/>modelo dentro do orçamento"]
    Escolha --> Limiar["limiar.py<br/>precisão alvo na validação"]
    Limiar --> Politica["decisao.py<br/>arrancar · incerto · preservar"]
    Camera["Fotos da câmera"] --> ONNX["camera_jardim.py<br/>onnxruntime, sem PyTorch"]
    Politica --> ONNX
    ONNX -->|"JSON Lines"| Saida["atuador, log, MQTT"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioTransferLearning/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Só a acurácia decide | `escolher_modelo()` filtra por tamanho e latência na CPU, depois escolhe pela acurácia; empate vai para o menor |
| VGG16 com 537 MB | MobileNetV3-Small com **6,4 MB** e **1 ms** por imagem na CPU, com a mesma acurácia no teste |
| Sem aumento de dados | Recorte aleatório, espelhamento e variação de cor no treino |
| `argmax`: a classe mais provável vence | Limiar de "arrancar" escolhido na validação para dar **precisão alvo** ao dente-de-leão, mais uma faixa "incerto" |
| Pesos `.pt` que exigem PyTorch | Exportação ONNX, conferida contra o PyTorch (divergência até 1,2e-7), e câmera rodando só com onnxruntime |
| Sem testes | 28 testes com pytest e 100% de cobertura de linhas e branches, exigidos no CI |

## Resultado

Orçamento da câmera: até 50 MB e 50 ms por imagem na CPU.

| Modelo | Tamanho (MB) | Latência CPU (ms) | Acurácia | Cabe? |
|---|---:|---:|---:|:---:|
| MobileNetV3-Small | 6,4 | 1,0 | 92,6% | sim |
| VGG16 | 537,1 | 80,1 | 92,6% | não |

Com a MobileNetV3 e precisão alvo de 100% na validação, o limiar da validação foi 0,35. A política nunca deixa "arrancar" abaixo da fronteira de "preservar", então o limiar aplicado é 0,50. No teste, que ficou separado até o fim:

| Real \ Ação | arrancar | incerto | preservar |
|---|---:|---:|---:|
| dente-de-leão (14) | 12 | 0 | 2 |
| tussilago (13) | **0** | 0 | 13 |

Nenhum tussilago foi arrancado. Os dois dentes-de-leão que escaparam ficam para a próxima ronda, que é o erro barato.

![Precisão × revocação](../images/precisao-revocacao.png)

## Como usar

```powershell
# testes (não precisam de GPU nem de PyTorch)
pip install pytest pytest-cov
pytest -q

# treino, exportação ONNX e medição (base da primeira entrega em ../dados)
pip install -e ".[modelo]"
python scripts/treinar_embarcado.py --modelo mobilenet_v3
python scripts/treinar_embarcado.py --modelo vgg16
python scripts/escolher_limiar.py --precisao 1.0 --max-mb 50 --max-ms 50

# câmera: só onnxruntime, pillow e numpy
python scripts/camera_jardim.py --modelo ../runs/mobilenet_v3.onnx fotos/*.jpg
```

A latência foi medida com o onnxruntime na CPU de um notebook, com lote 1, como mediana de 100 execuções. Numa placa como o Raspberry Pi os números absolutos sobem. Não medimos lá, mas não há motivo para a VGG16 deixar de ser dezenas de vezes mais lenta.
