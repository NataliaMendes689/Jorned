# Clínica Médica (HTML) — DIO Trilha HTML Módulo 2

![Clínica HTML](../../../docs/capas/18-clinica-html.png)

Implementação do desafio de projeto **Website de uma clínica médica em HTML** da DIO, baseado em [`digitalinnovationone/trilha-html-modulo-2`](https://github.com/digitalinnovationone/trilha-html-modulo-2). A clínica ("Clínica Vida Plena"), o endereço e os telefones são **100% fictícios**.

## Estrutura

- [`DesafioClinica/`](DesafioClinica/) — **Primeira entrega (fiel ao desafio oficial):** quatro páginas (`index.html`, `sobre.html`, `horarios.html`, `contato.html`) com Menu, Header (uma imagem diferente por página), Content e Footer com os contatos. Usa tudo o que foi visto no módulo: formatação e estrutura de texto, listas, links, imagens (SVG originais em `img/`), tabela de horários, `<iframe>` do Google Maps e formulário (Nome, E-mail, Assunto, Mensagem, Enviar e Limpar).
- [`melhorando-repos/`](melhorando-repos/) — **Evolução profissional:** HTML5 semântico (`header`, `nav`, `main`, `section`, `footer`), CSS compartilhado com design tokens, tema claro/escuro, layout responsivo, movimento reduzido e impressão, tabela acessível (`caption`, `scope`, `thead`, `tbody`), formulário com `label`, `autocomplete`, `required` e `minlength`, `aria-current` no menu, skip link, iframe com `title` e `loading="lazy"`, e um auditor de HTML sem dependências com 44 testes **node:test**.

## Como executar e testar

```powershell
# Primeira entrega (desafio DIO)
npx serve DesafioClinica

# Versão avançada (HTML5 + node:test)
cd melhorando-repos
npm test
npm run audit
npx serve site
```
