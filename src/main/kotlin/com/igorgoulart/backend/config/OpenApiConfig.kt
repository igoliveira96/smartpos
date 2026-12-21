package com.igorgoulart.backend.config

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.media.ArraySchema
import io.swagger.v3.oas.models.media.Content
import io.swagger.v3.oas.models.media.IntegerSchema
import io.swagger.v3.oas.models.media.MediaType
import io.swagger.v3.oas.models.media.ObjectSchema
import io.swagger.v3.oas.models.media.StringSchema
import io.swagger.v3.oas.models.responses.ApiResponse
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus

@Configuration
@Profile("dev")
class OpenApiConfig {

    @Bean
    fun openAPI(): OpenAPI {
        return OpenAPI()
            .info(
                Info()
                    .title("SmartPOS API")
                    .version("v1")
                    .description(
                        "API for SmartPOS authentication, users, roles, permissions, store units, products, stock, payment methods, sales and assistant. " +
                            "Protected operations require a Bearer access token. " +
                            "Administrative operations require the ADMIN role. " +
                            "Login, token renewal and logout do not require an access token."
                    )
            )
            .components(
                components().addSecuritySchemes(
                    "bearerAuth",
                    SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Access token returned by POST /api/v1/auth/login or /api/v1/auth/refresh.")
                )
            )
            .addSecurityItem(
                SecurityRequirement().addList("bearerAuth")
            )
    }

    private fun components(): Components {
        val problem = ObjectSchema()
            .description("Problem Details error. Business and validation errors include a machine-readable code.")
            .addProperty(
                "type",
                StringSchema().description("Problem type URI.").format("uri-reference").example("about:blank")
            )
            .addProperty("title", StringSchema().description("HTTP status description.").example("Bad Request"))
            .addProperty("status", IntegerSchema().description("HTTP status code.").example(400))
            .addProperty(
                "detail",
                StringSchema().description("Description of this error.").example("Request validation failed")
            )
            .addProperty(
                "instance",
                StringSchema().description("Request URI that caused the error.")
                    .format("uri-reference").example("/api/v1/users")
            )
            .addProperty(
                "code",
                StringSchema().description("Business or validation error code.").example("VALIDATION_ERROR")
            )
            .addProperty(
                "errors",
                ArraySchema().description("Field errors returned for validation failures.").items(
                    ObjectSchema()
                        .addProperty("field", StringSchema().description("Invalid field name.").example("email"))
                        .addProperty(
                            "message",
                            StringSchema().description("Field validation message.")
                                .example("must be a well-formed email address")
                        )
                )
            )
            .addProperty("roles", ArraySchema().description("Role names that were not found.").items(StringSchema()))
            .addProperty(
                "unitIds",
                ArraySchema().description("Unit identifiers that were not found or are inactive.")
                    .items(StringSchema().format("uuid"))
            )

        return Components()
            .addSchemas("ApiProblem", problem)
            .addResponses(
                "InvalidInventoryRequest",
                problemResponse(
                    "Invalid fields, pagination or movement direction; unknown or inactive unit " +
                        "(VALIDATION_ERROR, INVALID_STOCK_MOVEMENT, UNIT_NOT_FOUND or UNIT_INACTIVE)."
                )
            )
            .addResponses(
                "InventoryNotFound",
                problemResponse(
                    "Product, unit product, stock or responsible user was not found " +
                        "(PRODUCT_NOT_FOUND, UNIT_PRODUCT_NOT_FOUND, STOCK_NOT_FOUND or USER_NOT_FOUND).",
                    status = 404, code = "STOCK_NOT_FOUND", detail = "Stock not found for this unit product"
                )
            )
            .addResponses(
                "InventoryConflict",
                problemResponse(
                    "Duplicate SKU, barcode or unit assignment; inactive inventory; insufficient stock; " +
                        "balance capacity exceeded; or concurrent stock update " +
                        "(PRODUCT_ALREADY_EXISTS, UNIT_PRODUCT_ALREADY_EXISTS, INACTIVE_INVENTORY, " +
                        "INSUFFICIENT_STOCK, STOCK_CAPACITY_EXCEEDED or CONCURRENT_STOCK_UPDATE).",
                    status = 409, code = "INSUFFICIENT_STOCK", detail = "Movement would make stock negative"
                )
            )
            .addResponses("InvalidRequest", problemResponse("Invalid request body, parameter or field value."))
            .addResponses(
                "PaymentMethodNotFound",
                problemResponse(
                    "Payment method was not found (PAYMENT_METHOD_NOT_FOUND).",
                    status = 404, code = "PAYMENT_METHOD_NOT_FOUND", detail = "Payment method not found"
                )
            )
            .addResponses(
                "PaymentMethodConflict",
                problemResponse(
                    "Payment method code is already registered (PAYMENT_METHOD_ALREADY_EXISTS).",
                    status = 409, code = "PAYMENT_METHOD_ALREADY_EXISTS", detail = "Payment method code already exists"
                )
            )
            .addResponses(
                "InvalidSaleRequest",
                problemResponse(
                    "Invalid fields, pagination, items, monetary amounts or discounts; unknown or inactive unit " +
                        "(VALIDATION_ERROR, INVALID_SALE, UNIT_NOT_FOUND or UNIT_INACTIVE)."
                )
            )
            .addResponses(
                "SaleResourceNotFound",
                problemResponse(
                    "Sale in this unit, unit product, stock, payment method or responsible user was not found " +
                        "(SALE_NOT_FOUND, UNIT_PRODUCT_NOT_FOUND, STOCK_NOT_FOUND, PAYMENT_METHOD_NOT_FOUND or USER_NOT_FOUND).",
                    status = 404, code = "SALE_NOT_FOUND", detail = "Sale not found in this unit"
                )
            )
            .addResponses(
                "SaleConflict",
                problemResponse(
                    "Invalid status transition or payments; reused idempotency key with different data or a concurrent creation; " +
                        "inactive inventory or payment method; insufficient stock, balance overflow or concurrent stock update " +
                        "(INVALID_SALE_STATUS, INVALID_SALE_PAYMENT, SALE_IDEMPOTENCY_CONFLICT, INACTIVE_INVENTORY, " +
                        "INACTIVE_PAYMENT_METHOD, INSUFFICIENT_STOCK, STOCK_CAPACITY_EXCEEDED or CONCURRENT_STOCK_UPDATE). " +
                        "After concurrent creation, retry the same request. After stock conflicts, reload the balance before retrying.",
                    status = 409, code = "INVALID_SALE_STATUS", detail = "Cannot change sale status from CANCELED to COMPLETED"
                )
            )
            .addResponses(
                "SaleForbidden",
                problemResponse(
                    "Requires the ADMIN role and an active user. Role denial may have no response body; " +
                        "business access denial returns Problem Details (SALE_ACCESS_DENIED).",
                    status = 403, code = "SALE_ACCESS_DENIED", detail = "An active user with access to this unit is required"
                )
            )
            .addResponses(
                "InvalidRoleAssignment",
                problemResponse("Invalid request data or unknown roles (VALIDATION_ERROR or ROLE_NOT_FOUND).")
            )
            .addResponses(
                "InvalidUnitAssignment",
                problemResponse(
                    "Invalid request data, unknown or inactive units " +
                        "(VALIDATION_ERROR, UNIT_NOT_FOUND or UNIT_INACTIVE)."
                )
            )
            .addResponses(
                "Unauthenticated",
                ApiResponse().description("Bearer access token is missing, invalid or expired.")
            )
            .addResponses("Forbidden", ApiResponse().description("The authenticated user does not have the ADMIN role."))
            .addResponses(
                "InvalidCredentials",
                problemResponse(
                    "Invalid credentials or inactive user (INVALID_CREDENTIALS).",
                    status = 401, code = "INVALID_CREDENTIALS", detail = "Invalid credentials"
                )
            )
            .addResponses(
                "InvalidRefreshToken",
                problemResponse(
                    "Refresh token is unknown, expired, revoked or already used (INVALID_REFRESH_TOKEN).",
                    status = 401, code = "INVALID_REFRESH_TOKEN", detail = "Invalid refresh token"
                )
            )
            .addResponses(
                "UserNotFound",
                problemResponse(
                    "User was not found (USER_NOT_FOUND).",
                    status = 404, code = "USER_NOT_FOUND", detail = "User not found"
                )
            )
            .addResponses(
                "EmailConflict",
                problemResponse(
                    "Email address is already registered (EMAIL_ALREADY_EXISTS).",
                    status = 409, code = "EMAIL_ALREADY_EXISTS", detail = "Email already exists"
                )
            )
            .addResponses(
                "UnitCodeConflict",
                problemResponse(
                    "Unit code is already registered (UNIT_CODE_ALREADY_EXISTS).",
                    status = 409, code = "UNIT_CODE_ALREADY_EXISTS", detail = "Unit code already exists"
                )
            )
    }

    private fun problemResponse(
        description: String,
        status: Int = 400,
        code: String = "VALIDATION_ERROR",
        detail: String = "Request validation failed"
    ): ApiResponse = ApiResponse()
        .description(description)
        .content(
            Content().addMediaType(
                "application/problem+json",
                MediaType()
                    .schema(ObjectSchema().`$ref`("#/components/schemas/ApiProblem"))
                    .example(
                        mapOf(
                            "type" to "about:blank",
                            "title" to HttpStatus.valueOf(status).reasonPhrase,
                            "status" to status,
                            "detail" to detail,
                            "code" to code
                        )
                    )
            )
        )
}
