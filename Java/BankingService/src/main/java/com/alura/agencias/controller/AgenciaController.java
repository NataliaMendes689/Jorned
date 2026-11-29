package com.alura.agencias.controller;

import com.alura.agencias.domain.Agencia;
import com.alura.agencias.service.AgenciaService;
import io.smallrye.common.annotation.NonBlocking;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.UriInfo;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Path("/agencias")
public class AgenciaController {

    private final AgenciaService agenciaService;

    AgenciaController(AgenciaService agenciaService) {
        this.agenciaService = agenciaService;
    }

    @POST
    @NonBlocking
    public Uni<RestResponse<Void>> cadastrar(@Valid Agencia agencia, @Context UriInfo uriInfo) {
        return this.agenciaService.cadastrar(agencia)
                .replaceWith(RestResponse.created(uriInfo.getAbsolutePathBuilder().build()));
    }

    @GET
    @NonBlocking
    public Uni<RestResponse<List<Agencia>>> listarTodas() {
        return this.agenciaService.listarTodas().map(RestResponse::ok);
    }

    @GET
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @NonBlocking
    public Multi<Agencia> listarComoStream() {
        return this.agenciaService.listarComoStream();
    }

    @GET
    @Path("{id}")
    @NonBlocking
    public Uni<RestResponse<Agencia>> buscarPorId(@PathParam("id") Long id) {
        return this.agenciaService.buscarPorId(id)
                .map(agencia -> agencia != null ? RestResponse.ok(agencia) : RestResponse.notFound());
    }

    @DELETE
    @Path("{id}")
    @NonBlocking
    public Uni<RestResponse<Void>> deletar(@PathParam("id") Long id) {
        return this.agenciaService.deletar(id)
                .map(deletado -> Boolean.TRUE.equals(deletado)
                        ? RestResponse.noContent()
                        : RestResponse.notFound());
    }

    @PUT
    @NonBlocking
    public Uni<RestResponse<Void>> alterar(@Valid Agencia agencia) {
        return this.agenciaService.alterar(agencia)
                .map(atualizadas -> atualizadas != null && atualizadas > 0
                        ? RestResponse.ok()
                        : RestResponse.notFound());
    }
}
