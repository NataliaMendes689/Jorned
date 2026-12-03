# Esquema conceitual da oficina — primeira entrega

O esquema foi criado do zero a partir da narrativa do desafio. O arquivo [`oficina.dbml`](oficina.dbml) abre no [dbdiagram.io](https://dbdiagram.io) (*Import → DBML*), e o diagrama abaixo é o mesmo esquema em Mermaid.

```mermaid
erDiagram
    CLIENTE ||--o{ VEICULO : possui
    VEICULO ||--o{ ORDEM_SERVICO : recebe
    EQUIPE ||--o{ ORDEM_SERVICO : "avalia e executa"
    EQUIPE ||--|{ EQUIPE_MECANICO : formada_por
    MECANICO ||--o{ EQUIPE_MECANICO : participa
    ORDEM_SERVICO ||--o{ OS_SERVICO : lista
    SERVICO_REFERENCIA ||--o{ OS_SERVICO : "precifica"
    MECANICO |o--o{ OS_SERVICO : executa
    ORDEM_SERVICO ||--o{ OS_PECA : usa
    PECA ||--o{ OS_PECA : "entra em"

    CLIENTE {
        int id_cliente PK
        varchar nome
        varchar documento UK "CPF ou CNPJ"
        varchar telefone
        varchar endereco
    }
    VEICULO {
        int id_veiculo PK
        int id_cliente FK
        char placa UK
        varchar marca
        varchar modelo
        int ano
    }
    MECANICO {
        int codigo PK
        varchar nome
        varchar endereco
        varchar especialidade
    }
    EQUIPE {
        int id_equipe PK
        varchar nome UK
    }
    EQUIPE_MECANICO {
        int id_equipe PK, FK
        int codigo_mecanico PK, FK
    }
    ORDEM_SERVICO {
        int numero PK
        int id_veiculo FK
        int id_equipe FK
        varchar tipo "CONSERTO ou REVISAO"
        date data_emissao
        date data_conclusao
        decimal valor
        varchar status
        timestamp autorizada_em
    }
    SERVICO_REFERENCIA {
        int codigo PK
        varchar descricao
        decimal valor_mao_obra
    }
    OS_SERVICO {
        int numero_os PK, FK
        int codigo_servico PK, FK
        int quantidade
        decimal valor_unitario
        int executado_por FK
        timestamp executado_em
    }
    PECA {
        int codigo PK
        varchar descricao
        decimal valor
    }
    OS_PECA {
        int numero_os PK, FK
        int codigo_peca PK, FK
        int quantidade
        decimal valor_unitario
    }
```
