package com.hba.api_gateway.route;

import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.FilterFunctions.setPath;

@Configuration
public class InventoryServiceRoutes {

    @Bean
    public RouterFunction<ServerResponse> inventoryRoutes() {
        return GatewayRouterFunctions.route("inventory-service")
                .route(RequestPredicates.path("/api/v1/inventory/events"),
                        HandlerFunctions.http("http://localhost:8080"))
                .route(RequestPredicates.path("/api/v1/inventory/venue/{venueId}"),
                        request -> forwardWithPathVariable(request, "venueId",
                                "http://localhost:8080/api/v1/inventory/venue/"))
                .route(RequestPredicates.path("/api/v1/inventory/event/{eventId}"),
                        request -> forwardWithPathVariable(request, "eventId",
                                "http://localhost:8080/api/v1/inventory/event/"))
                .route(RequestPredicates.path("/api/v1/inventory/event/{eventId}/capacity/{capacity}"),
                        request -> forwardWithTwoPathVariables(request, "eventId", "capacity",
                                "http://localhost:8080/api/v1/inventory/event/"))
                .build();

    }

    private ServerResponse forwardWithPathVariable(ServerRequest request, String pathVariable, String baseURL)
            throws Exception {
        String value = request.pathVariable(pathVariable);
        return HandlerFunctions.http(baseURL + value).handle(request);
    }

    private ServerResponse forwardWithTwoPathVariables(ServerRequest request, String pathVariable1,
            String pathVariable2, String baseURL) throws Exception {
        String value1 = request.pathVariable(pathVariable1);
        String value2 = request.pathVariable(pathVariable2);
        return HandlerFunctions.http(baseURL + value1 + "/capacity/" + value2).handle(request);
    }

    @Bean
    public RouterFunction<ServerResponse> inventoryServiceApiDocs() {
        return GatewayRouterFunctions.route("inventory-service-api-docs")
                .route(RequestPredicates.path("/docs/inventoryservice/v3/api-docs"),
                        HandlerFunctions.http("http://localhost:8080"))
                .filter(setPath("/v3/api-docs"))
                .build();
    }
}
