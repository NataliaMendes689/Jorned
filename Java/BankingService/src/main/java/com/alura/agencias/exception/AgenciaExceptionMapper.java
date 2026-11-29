package com.alura.agencias.exception;

import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Map;

public class AgenciaExceptionMapper {

    @ServerExceptionMapper
    public RestResponse<Map<String, Object>> mapAgenciaInativaOuNaoEncontrada(
            AgenciaNaoAtivaOuNaoEncontradaException ex
    ) {
        return RestResponse.ResponseBuilder
                .<Map<String, Object>>create(422)
                .entity(Map.of("status", 422, "erro", ex.getMessage()))
                .build();
    }
}
