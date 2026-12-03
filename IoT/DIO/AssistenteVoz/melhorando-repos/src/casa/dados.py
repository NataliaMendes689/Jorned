"""Frases sintéticas rotuladas para treinar e avaliar o classificador de intenções.

Cada intenção tem formulações de treino e formulações inéditas, que nunca entram no treino e
medem a generalização. Frases fora do escopo da casa servem só para calibrar o limiar de
rejeição (conjunto "calibracao") e para avaliá-lo (conjunto "teste"), sem sobreposição.
"""
import itertools
import random

from . import ARTIGO, COMODOS

INTENCOES = (
    "LIGAR_LUZ", "DESLIGAR_LUZ", "ABRIR_PORTAO", "FECHAR_PORTAO", "LIGAR_VENTILADOR",
    "DESLIGAR_VENTILADOR", "VELOCIDADE_VENTILADOR", "LIGAR_ALARME", "DESLIGAR_ALARME", "STATUS",
)

PREFIXOS = ("", "casa ", "por favor ", "voce pode ", "quero que voce ", "assistente ")
SUFIXOS = ("", " agora", " por favor", " pra mim")

_LOCAIS_LUZ = tuple(f"{prep}{ARTIGO[c]} {c}" for c in COMODOS for prep in ("d", "n")) + ("", "de todos os comodos")

# Formulações por intenção: (verbos, objetos com {local}) para treino e para o conjunto inédito.
_MODELOS = {
    "LIGAR_LUZ": (
        (("acenda", "acende", "ligue", "liga", "acender", "ligar"), ("a luz {local}", "as luzes {local}", "a lampada {local}", "a iluminacao {local}")),
        (("pode acender", "clareia"), ("luz {local}", "a iluminacao {local}")),
    ),
    "DESLIGAR_LUZ": (
        (("apague", "apaga", "desligue", "desliga", "apagar", "desligar"), ("a luz {local}", "as luzes {local}", "a lampada {local}", "a iluminacao {local}")),
        (("pode apagar", "chega de"), ("luz {local}", "a iluminacao {local}")),
    ),
    "ABRIR_PORTAO": (
        (("abra", "abre", "abrir", "levante", "suba"), ("o portao", "o portao da garagem", "a garagem")),
        (("libera", "destrava e abre"), ("o portao", "a entrada da garagem")),
    ),
    "FECHAR_PORTAO": (
        (("feche", "fecha", "fechar", "abaixe", "desca"), ("o portao", "o portao da garagem", "a garagem")),
        (("tranca", "encerra"), ("o portao", "a entrada da garagem")),
    ),
    "LIGAR_VENTILADOR": (
        (("ligue", "liga", "ligar", "ative", "ativar"), ("o ventilador {local}", "o ventilador", "a ventilacao {local}")),
        (("bota pra girar", "pode ligar"), ("o ventilador {local}", "a ventilacao {local}")),
    ),
    "DESLIGAR_VENTILADOR": (
        (("desligue", "desliga", "desligar", "pare", "para"), ("o ventilador {local}", "o ventilador", "a ventilacao {local}")),
        (("pode desligar", "chega de"), ("ventilador {local}", "a ventilacao {local}")),
    ),
    "VELOCIDADE_VENTILADOR": (
        (("coloque", "coloca", "deixe", "deixa", "muda"), ("o ventilador {local} na velocidade {n}", "o ventilador na velocidade {n}")),
        (("ajusta", "regula"), ("a ventilacao {local} para {n}", "o ventilador no nivel {n}")),
    ),
    "LIGAR_ALARME": (
        (("ligue", "liga", "ative", "ativa", "dispare", "disparar", "acione"), ("o alarme", "a sirene", "o alarme da casa")),
        (("pode armar", "toca"), ("o alarme", "a sirene de emergencia")),
    ),
    "DESLIGAR_ALARME": (
        (("desligue", "desliga", "desative", "desativa", "silencie", "pare"), ("o alarme", "a sirene", "o alarme da casa")),
        (("pode desarmar", "faz parar"), ("o alarme", "a sirene de emergencia")),
    ),
    "STATUS": (
        (("como esta", "qual o estado", "mostre o estado", "me diga o status"), ("da casa", "dos dispositivos", "de tudo")),
        (("o que esta ligado", "resume"), ("na casa", "a situacao da casa")),
    ),
}

FORA = "FORA"
"""Classe aprendida para frases que não são comandos da casa."""

FORA_DO_ESCOPO = {
    "treino": (
        "bom dia", "boa noite", "obrigado", "tudo bem com voce", "qual a data de hoje", "vai chover hoje",
        "toque um podcast", "aumente o volume da musica", "pause a musica", "proxima musica", "pesquise receitas de massa",
        "qual a cotacao do euro", "anote uma ideia", "crie um alarme para as seis", "marque consulta no dentista",
        "ligue para a maria", "mande mensagem para o pedro", "abra o email", "feche a aba do navegador",
        "desligue o computador", "abra a porta do carro", "quanto e dez vezes tres", "quem e o presidente",
        "qual o tamanho do sol", "conte uma curiosidade", "fale mais devagar", "repita por favor", "cancelar",
        "nada nao", "deixa pra la", "esquece", "como chego no centro", "qual o melhor restaurante perto",
        "ligue o radio do carro", "abra o spotify", "o que e inteligencia artificial", "quantas calorias tem um ovo",
        "toque o hino nacional", "abra a camera", "tire uma foto", "acenda a vela do bolo", "abra o pote de vidro",
        "ligue a cafeteira do escritorio", "feche a conta do bar", "quantos anos voce tem", "me acorde cedo",
    ),
    "calibracao": (
        "que horas sao", "qual a previsao do tempo para amanha", "toque uma musica animada", "conte uma piada",
        "quanto e dois mais dois", "adicione leite na lista de compras", "qual a capital da franca",
        "me lembre de ligar para minha mae", "quem ganhou o jogo ontem", "traduza bom dia para ingles",
        "qual o preco do dolar hoje", "pede uma pizza", "abra o navegador", "lave a louca", "ligue para o joao",
        "quanto tempo ate o natal", "recomende um filme", "qual e o seu nome", "faca um cafe", "abra a janela do carro",
    ),
    "teste": (
        "quantos graus esta fazendo la fora", "agende uma reuniao para segunda", "leia minhas mensagens",
        "como se faz bolo de cenoura", "qual o resultado da loteria", "mande um email para o chefe",
        "toca a playlist de estudo", "qual a distancia ate a lua", "chame um carro de aplicativo", "ligue a televisao",
        "quem descobriu o brasil", "abra o aplicativo do banco", "desligue o celular", "compre passagens para o rio",
        "qual o significado de saudade", "acorde me as sete", "me conte uma historia", "feche o programa",
        "quanto custa um notebook", "como esta o transito",
    ),
}


def _frases(intencao: str, indice_modelo: int) -> list[str]:
    verbos, objetos = _MODELOS[intencao][indice_modelo]
    locais = _LOCAIS_LUZ if "LUZ" in intencao or "VENTILADOR" in intencao else ("",)
    frases = []
    for verbo, objeto, local in itertools.product(verbos, objetos, locais):
        n = (len(verbo) + len(objeto)) % 3 + 1
        corpo = f"{verbo} {objeto.format(local=local, n=n)}"
        frases.append(" ".join(corpo.split()))
    return sorted(set(frases))


def exemplos(conjunto: str, semente: int = 42) -> list[tuple[str, str]]:
    """Frases rotuladas de um conjunto.

    "treino", "validacao" e "teste" vêm das formulações de treino (divididas 70/15/15 sem repetir
    frases-base); "ineditas" vem das formulações reservadas e não compartilha verbos com o treino.
    """
    if conjunto not in ("treino", "validacao", "teste", "ineditas"):
        raise ValueError(f"conjunto desconhecido: {conjunto}")
    # Dois geradores: a divisão precisa ser idêntica em todos os conjuntos, então não pode dividir
    # estado com o sorteio de prefixos e sufixos, cuja quantidade muda de conjunto para conjunto.
    divisao = random.Random(semente)
    enfeite = random.Random(f"{semente}:{conjunto}")
    saida = []
    for intencao in INTENCOES:
        if conjunto == "ineditas":
            bases = _frases(intencao, 1)
        else:
            bases = _frases(intencao, 0)
            divisao.shuffle(bases)
            corte1, corte2 = int(len(bases) * 0.70), int(len(bases) * 0.85)
            bases = {"treino": bases[:corte1], "validacao": bases[corte1:corte2], "teste": bases[corte2:]}[conjunto]
        for base in bases:
            frase = f"{enfeite.choice(PREFIXOS)}{base}{enfeite.choice(SUFIXOS)}"
            saida.append((" ".join(frase.split()), intencao))
    if conjunto in ("treino", "validacao"):
        fora = list(FORA_DO_ESCOPO["treino"])
        divisao.shuffle(fora)
        corte = int(len(fora) * 0.8)
        saida += [(f, FORA) for f in (fora[:corte] if conjunto == "treino" else fora[corte:])]
    return saida


def fora_do_escopo(conjunto: str) -> list[str]:
    """Frases que não são comandos da casa ("treino", "calibracao" ou "teste"), sem sobreposição entre conjuntos."""
    return list(FORA_DO_ESCOPO[conjunto])
