package br.com.dio.iphone.telefone;

import java.util.List;
import java.util.Optional;

/**
 * Papel de aparelho telefônico. A linha segue LIVRE → CHAMANDO/RECEBENDO → EM_CHAMADA → LIVRE;
 * uma chamada recebida e não atendida vai para o correio de voz.
 */
public interface AparelhoTelefonico {

    void ligar(String numero);

    void receberChamada(String numero);

    void atender();

    void encerrar();

    void iniciarCorreioVoz();

    EstadoLinha estadoLinha();

    Optional<NumeroTelefone> outraPonta();

    List<NumeroTelefone> correioDeVoz();
}
