package br.com.alura.domain;

import io.quarkus.runtime.annotations.RegisterForReflection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;

@Entity
@RegisterForReflection
public class Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "CNPJ e obrigatorio")
    private String cnpj;

    @NotBlank(message = "Status e obrigatorio")
    private String status;

    @Column(name = "datetime")
    private LocalDateTime dateTime;

    public Audit() {
    }

    public Audit(Long id, String cnpj, String status) {
        this.id = id;
        this.cnpj = cnpj;
        this.status = status;
        this.dateTime = LocalDateTime.now();
    }

    @PrePersist
    public void prePersist() {
        if (this.dateTime == null) {
            this.dateTime = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getCnpj() {
        return cnpj;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }
}
