package br.com.alura.reservasalas.bookings.dto;

public record MetricasResponse(int notificacoesProcessadas, int eventosAnaliticosProcessados, long totalMinutosReservados) {
}
