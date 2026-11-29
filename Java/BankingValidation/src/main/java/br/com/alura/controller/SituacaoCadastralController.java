package br.com.alura.controller;

import br.com.alura.domain.Agencia;
import br.com.alura.service.SituacaoCadastralService;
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

@Path("/situacao-cadastral")
public class SituacaoCadastralController {

    private final SituacaoCadastralService situacaoCadastralService;

    SituacaoCadastralController(SituacaoCadastralService situacaoCadastralService) {
        this.situacaoCadastralService = situacaoCadastralService;
    }

    @POST
    @NonBlocking
    public Uni<RestResponse<Void>> cadastrar(@Valid Agencia agencia, @Context UriInfo uriInfo) {
        return situacaoCadastralService.cadastrar(agencia)
                .replaceWith(RestResponse.created(uriInfo.getAbsolutePathBuilder().build()));
    }

    @GET
    @NonBlocking
    public Uni<RestResponse<List<Agencia>>> buscarTodos() {
        return situacaoCadastralService.buscarTodos().map(RestResponse::ok);
    }

    @GET
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @NonBlocking
    public Multi<Agencia> buscarTodosStream() {
        return situacaoCadastralService.buscarTodosStream();
    }

    @GET
    @Path("{cnpj}")
    @NonBlocking
    public Uni<RestResponse<Agencia>> buscarPorCnpj(@PathParam("cnpj") String cnpj) {
        return situacaoCadastralService.buscarPorCnpj(cnpj)
                .onItem().ifNotNull().transform(RestResponse::ok)
                .onItem().ifNull().continueWith(RestResponse::noContent);
    }

    @PUT
    @NonBlocking
    public Uni<RestResponse<Void>> alterar(@Valid Agencia agencia) {
        return situacaoCadastralService.alterar(agencia)
                .map(atualizadas -> atualizadas != null && atualizadas > 0
                        ? RestResponse.ok()
                        : RestResponse.notFound());
    }
}
