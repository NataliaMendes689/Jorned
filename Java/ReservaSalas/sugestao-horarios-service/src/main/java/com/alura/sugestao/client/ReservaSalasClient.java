package com.alura.sugestao.client;

import com.alura.sugestao.dto.CriarReservaClientRequest;
import com.alura.sugestao.dto.PaginaDisponibilidadeDto;
import com.alura.sugestao.dto.ReservaCriadaDto;
import com.alura.sugestao.dto.SugestaoAceitaEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/api/v1")
@ApplicationScoped
@RegisterRestClient(configKey = "reserva-salas-api")
public interface ReservaSalasClient {

    @GET
    @Path("/reativo/disponibilidade")
    PaginaDisponibilidadeDto consultarDisponibilidade(
            @QueryParam("inicio") String inicio,
            @QueryParam("fim") String fim,
            @QueryParam("capacidadeMinima") Integer capacidadeMinima,
            @QueryParam("localizacao") String localizacao,
            @QueryParam("page") int page,
            @QueryParam("size") int size);

    @POST
    @Path("/reservas")
    ReservaCriadaDto criarReserva(CriarReservaClientRequest request);

    @POST
    @Path("/eventos/sugestoes-aceitas")
    void publicarSugestaoAceita(SugestaoAceitaEvent evento);
}
