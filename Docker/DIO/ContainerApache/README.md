# Container de uma Aplicação Web com Apache — DIO Docker

Resolução do desafio de projeto **Criando um Container de uma Aplicação WEB** da DIO.

## Estrutura

- [`DesafioApache/`](DesafioApache/): **primeira entrega, fiel ao passo a passo do desafio.**
  1. Um `docker-compose.yml` define o servidor Apache com a imagem oficial `httpd:2.4`.
  2. O volume aponta a pasta `app/` para `/usr/local/apache2/htdocs/`, onde o Apache procura os arquivos.
  3. A aplicação é um **Hello World** com HTML, CSS e JavaScript.

## Como executar

```powershell
cd DesafioApache
docker compose up -d
# abra http://localhost:8081
docker compose down
```
