package br.com.dio.iphone.navegador;

import br.com.dio.iphone.OperacaoInvalidaException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** Navegador com abas; só aceita endereços http e https com host. */
public final class Navegador implements NavegadorInternet {

    private static final URI PAGINA_INICIAL = URI.create("about:blank");

    private final List<Deque<URI>> abas = new ArrayList<>();
    private int atual;
    private int atualizacoes;

    public Navegador() {
        adicionarNovaAba();
    }

    @Override
    public void exibirPagina(String url) {
        historico().push(validar(url));
    }

    @Override
    public void adicionarNovaAba() {
        Deque<URI> historico = new ArrayDeque<>();
        historico.push(PAGINA_INICIAL);
        abas.add(historico);
        atual = abas.size() - 1;
    }

    @Override
    public void atualizarPagina() {
        if (historico().peek() == PAGINA_INICIAL) {
            throw new OperacaoInvalidaException("Abra uma página antes de atualizar");
        }
        atualizacoes++;
    }

    @Override
    public void voltar() {
        if (historico().size() == 1) {
            throw new OperacaoInvalidaException("Não há página anterior nesta aba");
        }
        historico().pop();
    }

    @Override
    public void trocarParaAba(int indice) {
        if (indice < 0 || indice >= abas.size()) {
            throw new OperacaoInvalidaException("Aba inexistente: " + indice);
        }
        atual = indice;
    }

    @Override
    public int abaAtual() {
        return atual;
    }

    @Override
    public List<URI> paginasAbertas() {
        return abas.stream().map(Deque::peek).toList();
    }

    @Override
    public int atualizacoes() {
        return atualizacoes;
    }

    private Deque<URI> historico() {
        return abas.get(atual);
    }

    private static URI validar(String url) {
        try {
            URI uri = new URI(url.strip());
            String esquema = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((esquema.equals("http") || esquema.equals("https")) && uri.getHost() != null) {
                return uri;
            }
        } catch (URISyntaxException e) {
            // cai na mensagem abaixo
        }
        throw new OperacaoInvalidaException("Endereço inválido: " + url);
    }
}
