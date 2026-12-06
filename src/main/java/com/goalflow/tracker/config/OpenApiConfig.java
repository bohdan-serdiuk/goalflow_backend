package com.goalflow.tracker.config;

import com.goalflow.tracker.controller.AuthController;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Arrays;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI goalTrackerOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Goal Tracker API")
                        .version("1.0.0")
                        .description("Керування особистими цілями із завданнями, щоденним прогресом, нотатками та аналітикою. "
                                + "Щоб спробувати захищені методи: виконайте POST /api/v1/auth/login, скопіюйте "
                                + "accessToken з відповіді та вставте його у вікні Authorize. "
                                + "Усі відповіді мають вигляд {success, data, message, errors}."))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT-токен доступу з відповіді на вхід або реєстрацію")));
    }

    @Bean
    public OperationCustomizer commonErrorResponses() {
        return (operation, handlerMethod) -> {
            if (handlerMethod.getBeanType().equals(AuthController.class)) {
                return operation;
            }
            ApiResponses responses = operation.getResponses();
            responses.addApiResponse("400", error("Некоректні дані запиту", "Назва обов’язкова"));
            responses.addApiResponse("401", error("Токен відсутній, недійсний або прострочений",
                    "Потрібна автентифікація"));
            boolean addressesResource = Arrays.stream(handlerMethod.getMethodParameters())
                    .anyMatch(p -> p.hasParameterAnnotation(PathVariable.class)
                            || p.hasParameterAnnotation(RequestBody.class));
            if (addressesResource) {
                responses.addApiResponse("404", error("Не знайдено (або належить іншому користувачеві)",
                        "Ціль не знайдено"));
            }
            responses.addApiResponse("500", error("Непередбачена помилка сервера", "Внутрішня помилка сервера"));
            return operation;
        };
    }

    private static ApiResponse error(String description, String exampleMessage) {
        Schema<?> body = new ObjectSchema()
                .addProperty("success", new BooleanSchema().example(false)
                        .description("Завжди false для помилок"))
                .addProperty("message", new StringSchema().example(exampleMessage)
                        .description("Повідомлення про помилку"))
                .addProperty("errors", new ArraySchema().items(new StringSchema())
                        .description("Перелік помилок валідації (лише для 400)"));
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType("application/json", new MediaType().schema(body)));
    }
}
