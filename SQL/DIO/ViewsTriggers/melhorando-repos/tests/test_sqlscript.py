"""Leitor de scripts: DELIMITER, comentários e consultas nomeadas, sem precisar de banco."""
import pytest

from sqlscript import comandos, consultas


def test_divide_por_ponto_e_virgula_e_ignora_comentarios():
    texto = "-- cabeçalho;\nUSE x;\n\nSELECT 1,\n    -- comentário no meio;\n       2;\nSELECT 3"
    assert comandos(texto) == ["USE x", "SELECT 1,\n       2", "SELECT 3"]


def test_respeita_delimiter_em_corpo_de_trigger():
    texto = (
        "DELIMITER $$\n"
        "CREATE TRIGGER t BEFORE INSERT ON a FOR EACH ROW\nBEGIN\n    SET NEW.x = 1;\nEND$$\n"
        "delimiter ;\n"
        "SELECT 1;\n"
    )
    assert comandos(texto) == [
        "CREATE TRIGGER t BEFORE INSERT ON a FOR EACH ROW\nBEGIN\n    SET NEW.x = 1;\nEND",
        "SELECT 1",
    ]


def test_script_vazio_ou_so_comentarios():
    assert comandos("") == []
    assert comandos("-- nada\n\n-- de novo\n") == []


def test_consultas_nomeadas_ignoram_o_preambulo():
    texto = "USE x;\n-- @name: a\n-- Pergunta: ?\nSELECT 1;\n\n-- @name: b\nSELECT 2\nFROM t;\n"
    assert consultas(texto) == {"a": "SELECT 1", "b": "SELECT 2\nFROM t"}


def test_consulta_duplicada_e_recusada():
    with pytest.raises(ValueError, match="duplicada: a"):
        consultas("-- @name: a\nSELECT 1;\n-- @name: a\nSELECT 2;\n")


@pytest.mark.parametrize("corpo", ["", "SELECT 1;\nSELECT 2;\n"])
def test_consulta_precisa_ter_um_comando(corpo):
    with pytest.raises(ValueError, match="exatamente um comando"):
        consultas("-- @name: a\n" + corpo)
