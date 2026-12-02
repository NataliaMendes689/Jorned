# Portfólio Dinâmico com JavaScript — DIO

Resolução do desafio de projeto **Criando uma Página de Portfólio Profissional** da DIO, baseado no repositório de referência [`digitalinnovationone/js-developer-portfolio`](https://github.com/digitalinnovationone/js-developer-portfolio) e no layout do Figma do curso.

A página inteira é montada a partir de um arquivo JSON. Para atualizar o portfólio, basta editar [`data/profile.json`](DesafioPortfolio/data/profile.json), sem mexer no HTML.

## Estrutura

- [`DesafioPortfolio/`](DesafioPortfolio/): **primeira entrega, fiel ao projeto do curso.**
  - `assets/js/api.js` busca o `data/profile.json` do próprio site, e não mais o JSON do repositório do expert.
  - `assets/js/main.js` preenche cabeçalho, skills, idiomas, portfólio e trajetória.
  - `assets/js/acordeon.js` abre e fecha as seções.
  - O JSON traz o perfil da autora, com dados públicos do GitHub e projetos reais deste repositório.
- [`images/`](images/): captura da página.

![Portfólio — primeira entrega](images/desafio-desktop.png)

## Mudanças em relação à referência

| Referência | Esta entrega |
|---|---|
| JSON lido do repositório do expert | JSON lido do próprio site, então o portfólio é de quem publica |
| Telefone e e-mail no cabeçalho | Link para o GitHub, sem expor contato pessoal numa página pública |
| Seção "Experiência Profissional" | Seção "Trajetória", com a jornada de estudos |
| Logos das tecnologias por URL absoluta | Logos por caminho relativo (`data/imgs/`), que funcionam em qualquer hospedagem |

## Como executar

O `fetch` não funciona abrindo o arquivo direto (`file://`). Sirva a pasta com qualquer servidor estático:

```powershell
cd DesafioPortfolio
python -m http.server 5191      # http://localhost:5191
```

Para publicar no GitHub Pages, ative o Pages no repositório e aponte para a pasta do projeto.
