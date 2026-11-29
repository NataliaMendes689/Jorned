package br.com.alura.controller;

import br.com.alura.domain.Audit;
import br.com.alura.service.BankingAuditService;
import io.smallrye.common.annotation.NonBlocking;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestResponse;

import java.util.List;

@Path("/audits")
public class BankingAuditController {

    private final BankingAuditService service;

    BankingAuditController(BankingAuditService service) {
        this.service = service;
    }

    @POST
    @NonBlocking
    public Uni<RestResponse<Audit>> cadastrar(@Valid Audit audit) {
        return service.cadastrar(audit)
                .map(saved -> RestResponse.status(RestResponse.Status.CREATED, saved));
    }

    @GET
    public Uni<RestResponse<List<Audit>>> listarTodos() {
        return service.listarTodos()
                .map(RestResponse::ok);
    }

    @GET
    @Path("/{cnpj}")
    public Uni<RestResponse<List<Audit>>> buscarPorCnpj(@PathParam("cnpj") String cnpj) {
        return service.buscarPorCnpj(cnpj)
                .map(audits -> audits.isEmpty()
                        ? RestResponse.noContent()
                        : RestResponse.ok(audits));
    }

    @GET
    @Path("/stream")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    public Multi<Audit> listarComoStream() {
        return service.listarComoStream();
    }
}
