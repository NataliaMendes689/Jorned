package br.com.dio.banco;

import java.util.ArrayList;
import java.util.List;

/** Instituição que mantém as contas abertas pelos clientes. */
public class Banco {

    private String nome;
    private List<Conta> contas = new ArrayList<>();

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public List<Conta> getContas() {
        return contas;
    }

    public void setContas(List<Conta> contas) {
        this.contas = contas;
    }
}
