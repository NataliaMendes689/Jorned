package com.alura.sugestao.resource;

import com.alura.sugestao.dto.AceitarSugestaoRequest;
import com.alura.sugestao.dto.SugestaoAceitaEvent;
import com.alura.sugestao.dto.SugestaoHorarioResponse;
import com.alura.sugestao.dto.SugestaoRequest;
import com.alura.sugestao.service.SugestaoHorarioService;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/api/v1/sugestoes")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class SugestaoResource {

    private final SugestaoHorarioService sugestaoHorarioService;

    public SugestaoResource(SugestaoHorarioService sugestaoHorarioService) {
        this.sugestaoHorarioService = sugestaoHorarioService;
    }

    @POST
    public List<SugestaoHorarioResponse> sugerir(@Valid SugestaoRequest request) {
        return sugestaoHorarioService.sugerir(request);
    }

    @POST
    @Path("/{sugestaoId}/aceitar")
    public Response aceitar(
            @PathParam("sugestaoId") String sugestaoId,
            @Valid AceitarSugestaoRequest request) {
        SugestaoAceitaEvent evento = sugestaoHorarioService.aceitarSugestao(sugestaoId, request);
        return Response.status(Response.Status.CREATED).entity(evento).build();
    }

    @GET
    @Path("/eventos")
    public List<SugestaoAceitaEvent> listarEventos() {
        return sugestaoHorarioService.listarEventosAceitos();
    }
}
