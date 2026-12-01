# Apache em Container endurecido — `melhorando-repos`

Evolução da [primeira entrega](../DesafioApache/). O mesmo objetivo, servir uma aplicação HTML com Apache via Docker Compose, mas com uma imagem reproduzível, configuração mínima e testes que verificam o container de verdade.

```mermaid
flowchart LR
    Browser["Navegador"] -->|":8082"| Web["dio-apache-site<br/>httpd 2.4 alpine :8080"]
    Web --> Site["site/<br/>index.html, 404.html, styles.css, app.js"]
    Health["HEALTHCHECK"] -->|"/health"| Web
    Tests["tests/test_container.py"] -->|"HTTP + docker inspect"| Web
```

## Evoluções aplicadas

| Primeira entrega (`DesafioApache/`) | Versão avançada (`melhorando-repos/`) |
|---|---|
| Imagem `httpd:2.4` com o `httpd.conf` padrão | `Dockerfile` com `httpd:2.4.66-alpine` fixado e um `httpd.conf` próprio que carrega só 11 módulos |
| Arquivos montados por volume | Site copiado para dentro da imagem, que fica imutável e igual em qualquer máquina |
| Porta 80 com permissões padrão | Porta 8080, sistema de arquivos somente leitura, `cap_drop: ALL` (com só `SETUID`/`SETGID` para trocar para `www-data`) e `no-new-privileges` |
| Cabeçalho `Server` revela versão e sistema | `ServerTokens Prod`, `ServerSignature Off` e `TRACE` desabilitado |
| Sem cabeçalhos de segurança | `Content-Security-Policy`, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy` e `Permissions-Policy`, inclusive nas páginas de erro |
| Sem compressão nem cache | `mod_deflate` para texto e `mod_expires` com 7 dias para CSS e JS e revalidação para HTML |
| Erro 404 padrão do Apache | Página 404 própria e arquivos ocultos bloqueados |
| Sem verificação de saúde | `HEALTHCHECK` em `/health` e indicador de status na própria página |
| Sem testes | 15 testes com a biblioteca padrão do Python: páginas, tipos MIME, cabeçalhos, compressão, cache, `TRACE`, sistema somente leitura, capacidades, saúde e usuário dos processos |
| — | `hadolint` sem avisos e CI que constrói, sobe e testa o container |

## Como executar e testar

```powershell
docker compose up -d --build --wait   # http://localhost:8082
python tests/test_container.py        # 15 testes contra o container rodando
docker run --rm -i hadolint/hadolint < Dockerfile
docker compose down
```

Para testar outro endereço, defina `BASE_URL` e `CONTAINER` antes de rodar os testes.
