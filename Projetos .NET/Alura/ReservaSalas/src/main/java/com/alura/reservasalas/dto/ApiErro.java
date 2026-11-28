package com.alura.reservasalas.dto;

import java.time.Instant;

public record ApiErro(Instant timestamp, int status, String erro, String mensagem, String campo) {
}
