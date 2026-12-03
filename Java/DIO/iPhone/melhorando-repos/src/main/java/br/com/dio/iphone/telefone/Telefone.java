package br.com.dio.iphone.telefone;

import br.com.dio.iphone.OperacaoInvalidaException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Máquina de estados da linha telefônica; transições fora de ordem são recusadas. */
public final class Telefone implements AparelhoTelefonico {

    private EstadoLinha estado = EstadoLinha.LIVRE;
    private NumeroTelefone outraPonta;
    private final List<NumeroTelefone> correioDeVoz = new ArrayList<>();

    @Override
    public void ligar(String numero) {
        exigir(EstadoLinha.LIVRE, "Encerre a chamada atual antes de ligar");
        outraPonta = NumeroTelefone.de(numero);
        estado = EstadoLinha.CHAMANDO;
    }

    @Override
    public void receberChamada(String numero) {
        exigir(EstadoLinha.LIVRE, "Linha ocupada");
        outraPonta = NumeroTelefone.de(numero);
        estado = EstadoLinha.RECEBENDO;
    }

    @Override
    public void atender() {
        if (estado != EstadoLinha.RECEBENDO && estado != EstadoLinha.CHAMANDO) {
            throw new OperacaoInvalidaException("Não há chamada para atender");
        }
        estado = EstadoLinha.EM_CHAMADA;
    }

    @Override
    public void encerrar() {
        if (estado == EstadoLinha.LIVRE) {
            throw new OperacaoInvalidaException("Não há chamada para encerrar");
        }
        estado = EstadoLinha.LIVRE;
        outraPonta = null;
    }

    @Override
    public void iniciarCorreioVoz() {
        exigir(EstadoLinha.RECEBENDO, "Só uma chamada recebida pode ir para o correio de voz");
        correioDeVoz.add(outraPonta);
        estado = EstadoLinha.LIVRE;
        outraPonta = null;
    }

    @Override
    public EstadoLinha estadoLinha() {
        return estado;
    }

    @Override
    public Optional<NumeroTelefone> outraPonta() {
        return Optional.ofNullable(outraPonta);
    }

    @Override
    public List<NumeroTelefone> correioDeVoz() {
        return List.copyOf(correioDeVoz);
    }

    private void exigir(EstadoLinha esperado, String mensagem) {
        if (estado != esperado) {
            throw new OperacaoInvalidaException(mensagem);
        }
    }
}
