package com.caco.sitedocaco.shared.config;

import com.caco.sitedocaco.shared.dto.response.ErrorResponseDTO;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.jspecify.annotations.Nullable;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ajustes do documento OpenAPI ({@code /api/v3/api-docs}).
 *
 * <p>Regra para quem cria uma resposta nova: todo campo sai como obrigatório e não nulo. Se ele puder vir
 * {@code null}, anote com {@link Nullable}. Nas requisições, valem as anotações de validação.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";
    private static final String ERROR_SCHEMA = ErrorResponseDTO.class.getSimpleName();

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API do Site do CACo")
                        .version("1")
                        .description("""
                                Nas respostas, todo campo listado em `required` está sempre presente; os que podem \
                                vir nulos têm o tipo `null` declarado. Datas não têm fuso: são o horário local do \
                                servidor."""))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }

    /** Marca obrigatoriedade e nulidade nos esquemas de resposta. */
    @Bean
    public ModelConverter responseRequirednessConverter() {
        return (type, context, chain) -> {
            if (!chain.hasNext()) return null;
            Schema<?> resolved = chain.next().resolve(type, context, chain);
            if (resolved == null) return null;

            Class<?> raw = rawClass(type);
            if (isResponse(raw)) {
                Schema<?> model = resolved.get$ref() == null
                        ? resolved
                        : context.getDefinedModels().get(resolved.get$ref().substring(resolved.get$ref().lastIndexOf('/') + 1));
                if (model != null && model.getProperties() != null) {
                    describe(model, raw);
                }
            }
            return resolved;
        };
    }

    private static Class<?> rawClass(AnnotatedType type) {
        return Json.mapper().constructType(type.getType()).getRawClass();
    }

    private static boolean isResponse(Class<?> type) {
        String name = type.getName();
        return name.startsWith("org.springframework.data.")
                || name.startsWith("com.caco.sitedocaco.")
                && (name.contains(".dto.response.") || name.contains(".entity."));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void describe(Schema<?> model, Class<?> type) {
        Set<String> nullable = nullableFields(type);
        JsonInclude include = type.getAnnotation(JsonInclude.class);
        boolean omitsNulls = include != null && include.value() == JsonInclude.Include.NON_NULL;

        Map<String, Schema> properties = (Map) model.getProperties();
        List<String> required = new ArrayList<>();
        properties.replaceAll((name, property) -> {
            boolean mayBeNull = nullable.contains(name);
            // Campo nulo omitido do JSON é opcional, e não "obrigatório que aceita null".
            if (!(omitsNulls && mayBeNull)) required.add(name);
            return mayBeNull && !omitsNulls ? orNull(property) : property;
        });
        model.setRequired(required);
    }

    private static Set<String> nullableFields(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Field field : type.getDeclaredFields()) {
            if (field.getAnnotatedType().isAnnotationPresent(Nullable.class)) names.add(field.getName());
        }
        return names;
    }

    private static Schema<?> orNull(Schema<?> property) {
        if (isNull(property) || property.getAnyOf() != null) return property; // já ajustado
        if (property.get$ref() == null && property.getEnum() == null && property.getTypes() != null) {
            property.addType("null");
            return property;
        }
        return new JsonSchema().anyOf(List.of(property, new JsonSchema().typesItem("null")));
    }

    private static boolean isNull(Schema<?> schema) {
        return schema.getTypes() != null && schema.getTypes().contains("null");
    }

    /** Nomes estáveis e sem sufixos numéricos (ex.: {@code locationAdminCreate}), úteis para gerar clientes. */
    @Bean
    public OperationCustomizer operationIdCustomizer() {
        return (operation, handler) -> {
            String controller = handler.getBeanType().getSimpleName().replace("Controller", "");
            return operation.operationId(StringUtils.uncapitalize(controller)
                    + StringUtils.capitalize(handler.getMethod().getName()));
        };
    }

    /** Token nas rotas protegidas e formato padrão de erro em todas. */
    @Bean
    public OpenApiCustomizer authAndErrorsCustomizer() {
        return openApi -> {
            Schema<?> error = ModelConverters.getInstance(true).read(ErrorResponseDTO.class).get(ERROR_SCHEMA);
            error.setRequired(new ArrayList<>(error.getProperties().keySet()));
            openApi.getComponents().addSchemas(ERROR_SCHEMA, error);

            ApiResponse errorResponse = new ApiResponse()
                    .description("Erro")
                    .content(new Content().addMediaType("application/json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA))));

            openApi.getPaths().forEach((path, item) -> item.readOperations().forEach(operation -> {
                operation.getResponses().addApiResponse("default", errorResponse);
                if (!path.startsWith("/public/")) {
                    operation.addSecurityItem(new SecurityRequirement().addList(BEARER));
                }
            }));
        };
    }
}
