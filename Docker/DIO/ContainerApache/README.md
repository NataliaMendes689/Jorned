# Container de uma Aplicação Web com Apache — DIO Docker

![Apache em Container](../../../docs/capas/28-apache-docker.png)

Resolução do desafio de projeto **Criando um Container de uma Aplicação WEB** da DIO.

## Estrutura

- [`DesafioApache/`](DesafioApache/): **primeira entrega, fiel ao passo a passo do desafio.**
  1. Um `docker-compose.yml` define o servidor Apache com a imagem oficial `httpd:2.4`.
  2. O volume aponta a pasta `app/` para `/usr/local/apache2/htdocs/`, onde o Apache procura os arquivos.
  3. A aplicação é um **Hello World** com HTML, CSS e JavaScript.
- [`melhorando-repos/`](melhorando-repos/): **evolução profissional.** Imagem própria com `httpd.conf` mínimo, container somente leitura e sem capacidades extras, cabeçalhos de segurança, compressão, cache, página 404, `HEALTHCHECK` e 15 testes automatizados contra o container real. Detalhes em [`melhorando-repos/README.md`](melhorando-repos/README.md).
- [`images/`](images/): capturas da versão avançada nos temas claro e escuro.

| Tema claro | Tema escuro |
|---|---|
| ![Site no tema claro](images/site-claro.png) | ![Site no tema escuro](images/site-escuro.png) |

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
cd DesafioApache
docker compose up -d          # http://localhost:8081
docker compose down

# Versão avançada
cd ../melhorando-repos
docker compose up -d --build --wait   # http://localhost:8082
python tests/test_container.py        # 15 testes
docker compose down
```
