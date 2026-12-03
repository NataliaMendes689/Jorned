package br.com.dio.iphone.navegador;

import java.net.URI;
import java.util.List;

/** Papel de navegador: abas independentes, cada uma com o próprio histórico. */
public interface NavegadorInternet {

    void exibirPagina(String url);

    void adicionarNovaAba();

    void atualizarPagina();

    void voltar();

    void trocarParaAba(int indice);

    int abaAtual();

    List<URI> paginasAbertas();

    int atualizacoes();
}
