"""Pastas compartilhadas com a primeira entrega (dados e modelos ficam fora do Git)."""
import sys
from pathlib import Path

AQUI = Path(__file__).resolve().parent
PROJETO = AQUI.parent
RAIZ = PROJETO.parent
sys.path.insert(0, str(PROJETO / "src"))
sys.path.insert(0, str(RAIZ / "DesafioReconhecimentoFacial"))

DADOS = RAIZ / "dados"
MODELOS = RAIZ / "modelos"
RESULTADOS = PROJETO / "resultados"
IMAGENS = RAIZ / "images"

# Pessoas que o modelo nunca viu: as de validação escolhem o limiar, as de teste só medem.
DESCONHECIDOS = {
    "validacao": ["Junichiro_Koizumi", "Jean_Chretien", "John_Ashcroft", "Jacques_Chirac"],
    "teste": ["Vladimir_Putin", "Serena_Williams", "Arnold_Schwarzenegger", "Laura_Bush"],
}
FOTOS_POR_DESCONHECIDO = 15
