"""Transforma detecções quadro a quadro em eventos estáveis de presença.

Um detector oscila: no mesmo vídeo, um gato aparece com 0,62 num quadro, some no
seguinte e volta com 0,58. O sensor só anuncia "entrou" depois de N quadros
seguidos com a classe acima da confiança mínima, e só anuncia "saiu" depois de M
quadros seguidos sem ela. É a mesma ideia de histerese usada na estufa.
"""
from dataclasses import dataclass, field


@dataclass(frozen=True)
class Deteccao:
    classe: str
    confianca: float


@dataclass(frozen=True)
class Evento:
    quadro: int
    classe: str
    tipo: str  # "entrou" ou "saiu"


@dataclass
class SensorPresenca:
    classes: tuple
    confianca_minima: float = 0.5
    quadros_para_entrar: int = 3
    quadros_para_sair: int = 5
    _presente: dict = field(default_factory=dict, init=False)
    _seguidos: dict = field(default_factory=dict, init=False)
    _quadro: int = field(default=0, init=False)

    def __post_init__(self):
        if not self.classes:
            raise ValueError("informe ao menos uma classe")
        if not 0.0 < self.confianca_minima <= 1.0:
            raise ValueError("confiança mínima deve estar em (0, 1]")
        if self.quadros_para_entrar < 1 or self.quadros_para_sair < 1:
            raise ValueError("quantidade de quadros deve ser ao menos 1")
        for c in self.classes:
            self._presente[c] = False
            self._seguidos[c] = 0

    def presentes(self):
        return {c for c, p in self._presente.items() if p}

    def atualizar(self, deteccoes):
        """Processa um quadro e devolve os eventos gerados nele."""
        self._quadro += 1
        vistas = {
            d.classe for d in deteccoes
            if d.classe in self._presente and d.confianca >= self.confianca_minima
        }
        eventos = []
        for classe in self.classes:
            # Conta quadros seguidos em que a observação contradiz o estado atual.
            contradiz = (classe in vistas) != self._presente[classe]
            self._seguidos[classe] = self._seguidos[classe] + 1 if contradiz else 0
            necessario = self.quadros_para_sair if self._presente[classe] else self.quadros_para_entrar
            if self._seguidos[classe] >= necessario:
                self._presente[classe] = not self._presente[classe]
                self._seguidos[classe] = 0
                tipo = "entrou" if self._presente[classe] else "saiu"
                eventos.append(Evento(self._quadro, classe, tipo))
        return eventos
