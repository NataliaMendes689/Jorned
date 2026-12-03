# Reconhecimento Facial — `melhorando-repos`

A [primeira entrega](../DesafioReconhecimentoFacial/) responde a pergunta "qual destas 7 pessoas é esta?". Numa câmera de verdade, a pergunta é outra: "esta pessoa está cadastrada?". Um softmax não sabe dizer "nenhuma delas", então todo rosto estranho recebe um nome.

```mermaid
flowchart LR
    Imagem --> MTCNN["MTCNN<br/>detecção"]
    MTCNN --> NMS["suprimir_duplicadas<br/>confiança ≥ 0,9"]
    NMS --> Recorte["expandir 20%<br/>160×160"]
    Recorte --> FaceNet["FaceNet<br/>embedding 512-d"]
    FaceNet --> Galeria["identificar<br/>cosseno com centróides"]
    Galeria -->|"≥ limiar"| Nome
    Galeria -->|"< limiar"| Desconhecido
```

## Como o limiar é escolhido

1. **Galeria:** cada pessoa cadastrada vira o centróide normalizado dos embeddings do seu treino.
2. **Validação:** 4 pessoas que o modelo nunca viu (15 fotos cada) servem para escolher o limiar. É o menor valor que mantém a falsa aceitação em até 5%.
3. **Teste:** outras 4 pessoas nunca vistas, diferentes das da validação. O limiar não é ajustado com elas.

![Similaridades](../images/similaridades.png)

## Resultado no teste (111 rostos cadastrados + 60 de pessoas nunca vistas)

| | Primeira entrega (softmax ≥ 0,5) | Galeria FaceNet + limiar |
|---|:-:|:-:|
| Conhecido reconhecido com o nome certo | 77,5% | **98,2%** |
| Conhecido com o nome de outra pessoa | 10,8% | **0%** |
| Conhecido marcado como desconhecido | 11,7% | 1,8% |
| **Desconhecido recebendo um nome** | **73,3%** | **1,7%** |

Números em [`resultados/conjunto_aberto.json`](resultados/conjunto_aberto.json). Os embeddings da própria MobileNetV2 foram testados antes e não separavam identidades: com falsa aceitação de 5%, rejeitavam 95% dos conhecidos. Por isso o extrator é o FaceNet, uma rede treinada para isso.

| Primeira entrega: sempre um nome | Galeria + limiar |
|---|---|
| ![Softmax](../images/demo-softmax.png) | ![Galeria](../images/demo-galeria.png) |

## Lógica testada (`src/rostos/`)

| Módulo | Responsabilidade |
|---|---|
| `geometria.py` | Converte e expande a caixa da MTCNN sem sair da imagem, calcula IoU e remove detecções duplicadas ou fracas (NMS) |
| `identificacao.py` | Normaliza embeddings, calcula centróides e identifica por cosseno com limiar |
| `limiar.py` | Escolhe o limiar pela falsa aceitação máxima e calcula as taxas |
| `metricas.py` | Matriz de confusão e resumo de conjunto aberto (acerto, confusão, falsa rejeição e falsa aceitação) |
| `colagem.py` | Grade da imagem de grupo |

São 14 testes pytest com 100% de cobertura de linhas e branches, sem TensorFlow. Os scripts em [`scripts/`](scripts/) ligam essa lógica à MTCNN e ao FaceNet.

```powershell
python -m pip install -e .[dev]
python -m pytest
```
