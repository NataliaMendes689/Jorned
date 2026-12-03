from pathlib import Path

import numpy as np
import pytest

from casa import COMODOS, TODOS, dados
from casa.assistente import Assistente, SimuladorPlaca, confirmar, falar_status
from casa.avaliacao import FORA_AUDIO, FRASES_AUDIO, calibrar_limiar, comando_confere, falsa_aceitacao, metricas_intencao
from casa.interpretador import Comando, Interpretador, NaoEntendi, ParametroInvalido
from casa.protocolo import (ErroProtocolo, Quadro, codificar, crc8, decodificar, desempacotar, empacotar,
                            quadro_de)
from casa.rede import Rede, ngramas, treinar, vetorizar
from casa.texto import normalizar, primeiro_numero
from casa.vetores import _literal_c, cabecalho_c, entradas

RAIZ = Path(__file__).resolve().parents[1]


@pytest.fixture(scope="module")
def interpretador():
    rede = Rede.carregar(RAIZ / "modelos" / "intencoes.npz")
    return Interpretador(rede, 0.5)


# texto

def test_normalizar_tira_acentos_pontuacao_e_converte_numeros():
    assert normalizar("  Coloque o VENTILADOR na velocidade Três, já!") == "coloque o ventilador na velocidade 3 ja"
    assert normalizar("Duas lâmpadas") == "2 lampadas"


def test_primeiro_numero():
    assert primeiro_numero("velocidade 2 ou 3") == 2
    assert primeiro_numero("sem numero") is None


# dados

def test_conjuntos_nao_se_sobrepoem_e_cobrem_todas_as_intencoes():
    treino, validacao, teste = (set(f for f, _ in dados.exemplos(c)) for c in ("treino", "validacao", "teste"))
    assert not treino & validacao and not treino & teste and not validacao & teste
    assert {r for _, r in dados.exemplos("teste")} == set(dados.INTENCOES)
    assert {r for _, r in dados.exemplos("treino")} == set(dados.INTENCOES) | {dados.FORA}
    assert dados.FORA not in {r for _, r in dados.exemplos("teste")}


def test_ineditas_usam_verbos_que_o_treino_nunca_viu():
    for intencao, (treino, ineditas) in dados._MODELOS.items():
        assert not set(treino[0]) & set(ineditas[0]), intencao
    assert len(dados.exemplos("ineditas")) > 150


def test_frases_fora_do_escopo_nao_se_repetem_entre_conjuntos():
    treino, calibracao, teste = (set(dados.fora_do_escopo(c)) for c in ("treino", "calibracao", "teste"))
    assert not treino & calibracao and not treino & teste and not calibracao & teste
    assert len(calibracao) == len(teste) == 20


def test_locais_respeitam_o_genero_do_comodo():
    frases = {f for f, _ in dados.exemplos("treino") + dados.exemplos("teste") + dados.exemplos("validacao")}
    assert not any("da quarto" in f or "do sala" in f for f in frases)


def test_conjunto_desconhecido():
    with pytest.raises(ValueError):
        dados.exemplos("producao")


def test_divisao_e_deterministica():
    assert dados.exemplos("teste") == dados.exemplos("teste")
    assert dados.exemplos("teste", semente=1) != dados.exemplos("teste")


# rede

def test_ngramas_incluem_palavras_bigramas_e_trigramas_com_borda():
    g = ngramas("Liga a luz")
    assert {"p:liga", "b:liga_a", "c:<li", "c:uz>"} <= set(g)


def test_vetorizar_normaliza_e_aceita_frase_vazia():
    m = vetorizar(["acenda a luz", ""], 64)
    assert m.shape == (2, 64)
    assert np.isclose(np.linalg.norm(m[0]), 1.0)
    assert not m[1].any()


def test_treinar_para_cedo_e_restaura_os_melhores_pesos():
    frases = ["liga a luz", "acende a luz", "apaga a luz", "desliga a luz"] * 3
    rotulos = ["LIGAR", "LIGAR", "DESLIGAR", "DESLIGAR"] * 3
    rede = treinar(frases, rotulos, (["acenda a luz", "apague a luz"], ["LIGAR", "DESLIGAR"]),
                   dimensao=128, oculta=8, epocas=300, lote=4, paciencia=3)
    assert len(rede.historico) < 300
    assert rede.classes == ["DESLIGAR", "LIGAR"]
    assert rede.probabilidades(["liga a luz"])[0].argmax() == 1


def test_treinar_ate_o_fim_quando_sempre_melhora():
    rede = treinar(["liga", "apaga"], ["A", "B"], (["liga", "apaga"], ["A", "B"]),
                   dimensao=32, oculta=4, epocas=2, lote=2, paciencia=50)
    assert len(rede.historico) == 2


def test_salvar_e_carregar_preservam_as_previsoes(tmp_path, interpretador):
    caminho = tmp_path / "rede.npz"
    interpretador.rede.salvar(caminho)
    copia = Rede.carregar(caminho)
    assert copia.classes == interpretador.rede.classes
    frases = ["acenda a luz da sala", "que horas sao"]
    assert np.allclose(copia.probabilidades(frases), interpretador.rede.probabilidades(frases))


# interpretador

@pytest.mark.parametrize("frase, esperado", [
    ("Acenda a luz da sala", ("LIGAR_LUZ", "sala", 1)),
    ("apaga a luz do quarto por favor", ("DESLIGAR_LUZ", "quarto", 0)),
    ("Apague todas as luzes", ("DESLIGAR_LUZ", TODOS, 0)),
    ("abra o portão da garagem", ("ABRIR_PORTAO", None, 1)),
    ("feche o portão", ("FECHAR_PORTAO", None, 0)),
    ("ligue o ventilador", ("LIGAR_VENTILADOR", None, 2)),
    ("desligue o ventilador", ("DESLIGAR_VENTILADOR", None, 0)),
    ("coloque o ventilador na velocidade três", ("VELOCIDADE_VENTILADOR", None, 3)),
    ("ajusta o ventilador para 1", ("VELOCIDADE_VENTILADOR", None, 1)),
    ("dispare o alarme", ("LIGAR_ALARME", None, 1)),
    ("desative a sirene", ("DESLIGAR_ALARME", None, 0)),
    ("como está a casa", ("STATUS", None, 0)),
])
def test_interpreta_comandos(interpretador, frase, esperado):
    c = interpretador.interpretar(frase)
    assert (c.intencao, c.alvo, c.valor) == esperado
    assert 0.5 <= c.confianca <= 1.0


def test_luz_sem_comodo_pergunta_qual(interpretador):
    with pytest.raises(ParametroInvalido, match="Em qual cômodo"):
        interpretador.interpretar("acenda a luz")


@pytest.mark.parametrize("frase", ["coloque o ventilador na velocidade 5", "coloque o ventilador na velocidade"])
def test_velocidade_fora_da_faixa_ou_ausente(interpretador, frase):
    with pytest.raises(ParametroInvalido, match="de 0 a 3"):
        interpretador.interpretar(frase)


def test_frase_fora_do_escopo_e_rejeitada(interpretador):
    with pytest.raises(NaoEntendi) as erro:
        interpretador.interpretar("qual a previsão do tempo para amanhã")
    assert 0 <= erro.value.confianca <= 1


def test_limiar_alto_rejeita_ate_comando_claro(interpretador):
    exigente = Interpretador(interpretador.rede, 1.01)
    assert exigente.classificar("acenda a luz da sala")[0] is None


# protocolo

def test_crc8_valor_de_referencia():
    assert crc8(b"123456789") == 0xF4
    assert crc8(b"") == 0


def test_codificar_e_decodificar_ida_e_volta():
    q = Quadro("LUZ", "SALA", 1)
    linha = codificar(q)
    assert linha == "$LUZ,SALA,1*A4\n"
    assert decodificar(linha) == q
    assert decodificar("$LUZ,SALA,1*A4\r\n") == q


@pytest.mark.parametrize("linha, codigo", [
    ("", "FORMATO"), ("LUZ,SALA,1*A4", "FORMATO"), ("$LUZ,SALA,1", "FORMATO"), ("$LUZ,SALÁ,1*00", "FORMATO"),
    ("$" + "X" * 40 + "*00", "FORMATO"), ("$LUZ,SALA,1*00", "CRC"), ("$LUZ,SALA,1*a4", "CRC"),
    (empacotar("LUZ,SALA"), "FORMATO"), (empacotar("LUZ,SALA,x"), "FORMATO"),
    (empacotar("TV,-,1"), "DISPOSITIVO"), (empacotar("LUZ,-,1"), "ALVO"), (empacotar("VENT,SALA,1"), "ALVO"),
    (empacotar("VENT,-,4"), "VALOR"),
])
def test_decodificar_recusa(linha, codigo):
    with pytest.raises(ErroProtocolo) as erro:
        decodificar(linha)
    assert erro.value.codigo == codigo


def test_codificar_valida_antes_de_enviar():
    with pytest.raises(ErroProtocolo):
        codificar(Quadro("ALARME", "-", 2))


def test_desempacotar_devolve_campos():
    assert desempacotar("$ERR,CRC*" + f"{crc8(b'ERR,CRC'):02X}") == ["ERR", "CRC"]


def test_quadro_de_comando():
    assert quadro_de(Comando("LIGAR_LUZ", TODOS, 1, 0.9)) == Quadro("LUZ", "TODOS", 1)
    assert quadro_de(Comando("VELOCIDADE_VENTILADOR", None, 3, 0.9)) == Quadro("VENT", "-", 3)


# simulador e assistente

def test_simulador_aplica_comandos_e_informa_status():
    placa = SimuladorPlaca()
    for q in (Quadro("LUZ", "TODOS", 1), Quadro("LUZ", "QUARTO", 0), Quadro("PORTAO", "-", 1),
              Quadro("VENT", "-", 2), Quadro("ALARME", "-", 1)):
        assert desempacotar(placa(codificar(q)))[0] == "OK"
    assert desempacotar(placa(codificar(Quadro("STATUS", "-", 0)))) == ["ST", "1011", "A", "2", "1"]
    placa(codificar(Quadro("PORTAO", "-", 0)))
    assert placa.portao == "F"
    assert desempacotar(placa("lixo")) == ["ERR", "FORMATO"]


def test_confirmacoes_faladas():
    assert confirmar(Comando("LIGAR_LUZ", "sala", 1, 1)) == "Luz da sala acesa."
    assert confirmar(Comando("DESLIGAR_LUZ", "quarto", 0, 1)) == "Luz do quarto apagada."
    assert confirmar(Comando("LIGAR_LUZ", TODOS, 1, 1)) == "Todas as luzes acesas."
    assert confirmar(Comando("ABRIR_PORTAO", None, 1, 1)) == "Abrindo o portão."
    assert confirmar(Comando("FECHAR_PORTAO", None, 0, 1)) == "Fechando o portão."
    assert confirmar(Comando("VELOCIDADE_VENTILADOR", None, 3, 1)) == "Ventilador na velocidade 3."
    assert confirmar(Comando("VELOCIDADE_VENTILADOR", None, 0, 1)) == "Ventilador desligado."
    assert confirmar(Comando("LIGAR_ALARME", None, 1, 1)) == "Alarme disparado."
    assert confirmar(Comando("DESLIGAR_ALARME", None, 0, 1)) == "Alarme desligado."


def test_status_falado():
    assert falar_status(["ST", "1010", "M", "0", "1"]) == (
        "Luzes acesas: sala, cozinha. Portão em movimento. Ventilador desligado. Alarme disparado.")
    assert falar_status(["ST", "0000", "?", "2", "0"]) == (
        "Todas as luzes apagadas. Portão em estado desconhecido. Ventilador na velocidade 2. Alarme desligado.")


def test_assistente_conversa_com_a_placa_simulada(interpretador):
    a = Assistente(interpretador, SimuladorPlaca())
    assert a.responder("acenda a luz da cozinha") == "Luz da cozinha acesa."
    assert a.responder("como está a casa") == (
        "Luzes acesas: cozinha. Portão fechado. Ventilador desligado. Alarme desligado.")
    assert a.responder("conte uma piada") == "Não entendi. Pode repetir?"
    assert a.responder("acenda a luz").startswith("Em qual cômodo")


def test_assistente_trata_falhas_da_placa(interpretador):
    def recusa(_):
        return empacotar("ERR,VALOR")

    def quebrada(_):
        raise OSError("porta fechada")

    assert Assistente(interpretador, recusa).responder("abra o portão") == "A placa recusou o comando (VALOR)."
    assert Assistente(interpretador, quebrada).responder("abra o portão") == "Não consegui falar com a placa."
    assert Assistente(interpretador, lambda _: "$OK*00").responder("abra o portão") == "Não consegui falar com a placa."


# vetores do firmware

def test_cabecalho_c_esta_atualizado():
    gravado = (RAIZ / "firmware" / "test" / "vetores.h").read_text(encoding="ascii")
    assert gravado == cabecalho_c(), "rode: python scripts/gerar_vetores.py"


def test_vetores_cobrem_todos_os_codigos_de_erro():
    respostas = [SimuladorPlaca()(e) for e in entradas()]
    for codigo in ("FORMATO", "CRC", "DISPOSITIVO", "ALVO", "VALOR"):
        assert any(f"ERR,{codigo}*" in r for r in respostas), codigo
    assert any(r.startswith("$ST,") for r in respostas)


def test_literal_c_escapa_aspas_barra_e_nao_ascii():
    assert _literal_c('a"b\\c\nÁ') == '"a\\042b\\134c\\012\\303\\201"'


# avaliação

class _RedeFixa:
    """Rede com probabilidades predefinidas para testar a calibração."""

    classes = ["FORA", "LIGAR_LUZ"]

    def __init__(self, confiancas):
        self.confiancas = confiancas

    def probabilidades(self, frases):
        return np.array([[1 - c, c] for c in self.confiancas[:len(frases)]])


def test_calibrar_limiar_usa_o_piso_quando_nada_passa():
    assert calibrar_limiar(_RedeFixa([0.1, 0.2, 0.3]), ["a", "b", "c"]) == 0.5


def test_calibrar_limiar_sobe_ate_a_taxa_permitida():
    confiancas = [0.1] * 16 + [0.6, 0.7, 0.8, 0.95]
    limiar = calibrar_limiar(_RedeFixa(confiancas), list("abcdefghijklmnopqrst"), taxa_maxima=0.05)
    assert 0.8 < limiar < 0.95  # 1 of 20 may pass (5%): only 0.95 stays above


def test_calibrar_limiar_sem_tolerancia_rejeita_a_maior_confianca():
    limiar = calibrar_limiar(_RedeFixa([0.55, 0.52, 0.2, 0.1]), list("abcd"), taxa_maxima=0.0)
    assert 0.55 < limiar < 0.5501


def test_metricas_separam_erro_de_rejeicao(interpretador):
    m = metricas_intencao(interpretador, [("acenda a luz da sala", "LIGAR_LUZ"), ("acenda a luz da sala", "STATUS"),
                                          ("conte uma piada", "STATUS")])
    assert (m["corretas"], m["erradas"], m["rejeitadas"]) == (1, 1, 1)
    assert m["confusoes"] == {"STATUS -> LIGAR_LUZ": 1}
    fa = falsa_aceitacao(interpretador, ["conte uma piada", "acenda a luz da sala"])
    assert fa["aceitas"] == 1 and fa["exemplos_aceitos"] == ["acenda a luz da sala"]


def test_comando_confere():
    assert comando_confere(Comando("LIGAR_LUZ", "sala", 1, 0.9), "LIGAR_LUZ", "sala", 1)
    assert not comando_confere(Comando("LIGAR_LUZ", "sala", 1, 0.9), "LIGAR_LUZ", "quarto", 1)
    assert not comando_confere(None, "LIGAR_LUZ", "sala", 1)


def test_frases_de_audio_sao_entendidas_pelo_texto(interpretador):
    for frase, intencao, alvo, valor in FRASES_AUDIO:
        assert comando_confere(interpretador.interpretar(frase), intencao, alvo, valor), frase
    for frase in FORA_AUDIO:
        assert interpretador.classificar(frase)[0] is None, frase
    assert set(c for c in COMODOS) <= {a for _, _, a, _ in FRASES_AUDIO}
