"""Assistente de automação residencial: interpretação neural de comandos de voz e protocolo serial com o Arduino."""

COMODOS = ("sala", "quarto", "cozinha", "garagem")
"""Cômodos com luz controlada; a mesma lista existe no firmware (casa_protocolo.h)."""

TODOS = "todos"
"""Alvo especial para comandos que valem para todos os cômodos."""

ARTIGO = {"sala": "a", "quarto": "o", "cozinha": "a", "garagem": "a"}
"""Artigo de cada cômodo, para montar "da sala" / "do quarto" nas frases e nas respostas."""
