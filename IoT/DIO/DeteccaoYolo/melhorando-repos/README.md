# Sensor inteligente com YOLO — `melhorando-repos`

Evolução da [primeira entrega](../DesafioYolo/). O modelo continua o mesmo YOLO11n treinado para gatos e cachorros. O que muda é a parte que transforma o modelo em **sensor**: a lógica sai dos scripts e vai para o pacote `sensor_yolo`, em Python puro, que é testado sem GPU e sem PyTorch.

```mermaid
flowchart LR
    COCO["Anotações COCO"] --> Conv["conversao.py<br/>COCO → YOLO com recorte"]
    Conv --> Amostra["amostragem.py<br/>seleção balanceada"]
    Amostra --> Audit["auditoria.py<br/>valida rótulos antes do treino"]
    Audit --> Treino["YOLO11n"]
    Camera["Vídeo ou webcam"] --> Treino
    Treino -->|"detecções por quadro"| Sensor["sensor.py<br/>histerese por classe"]
    Sensor -->|"eventos JSON Lines"| Saida["log, MQTT, alarme"]
```

## Evoluções aplicadas

| Primeira entrega (`DesafioYolo/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Conversão de caixas embutida no script | `coco_para_yolo()` recorta a caixa aos limites da imagem e descarta caixas degeneradas ou minúsculas, que só adicionam ruído |
| Seleção de imagens dentro do `preparar_dataset.py` | `selecionar_balanceado()`: função pura, determinística por semente, com a regra de imagem mista explicada e testada |
| Rótulo quebrado só aparece como erro no meio do treino | `auditar.py` confere pares imagem/rótulo, campos, classes e coordenadas, e sai com código 1 se algo estiver errado |
| Uma linha impressa por detecção, quadro a quadro | `SensorPresenca` só anuncia "entrou" depois de N quadros seguidos e "saiu" depois de M quadros sem a classe, então uma detecção que pisca não vira alarme falso |
| Limiar de confiança fixo no modelo | O modelo detecta com `conf=0.25` e o sensor decide com o próprio limiar, separando detecção de decisão |
| Saída em texto livre | Eventos em JSON Lines (`{"quadro": 42, "classe": "gato", "tipo": "entrou"}`), prontos para um broker MQTT ou um log |
| Sem testes | 30 testes com pytest e 100% de cobertura de linhas e branches, exigidos no CI |

## Como usar

```powershell
# testes (não precisam de GPU nem de PyTorch)
pip install pytest pytest-cov
pytest -q

# auditar a base gerada pela primeira entrega
python scripts/auditar.py ../dados --classes 2

# sensor em vídeo ou webcam, com o modelo treinado
pip install ultralytics
python scripts/sensor_video.py --pesos ../runs/gatos-cachorros/weights/best.pt --fonte 0
```

A auditoria da base usada no treino encontrou 969 imagens de treino e 243 de validação, sem nenhum rótulo com problema.
