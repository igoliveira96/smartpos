package com.igorgoulart.backend.assistant.controller

import com.igorgoulart.backend.assistant.dto.AssistantRequest
import com.igorgoulart.backend.assistant.dto.AssistantResponse
import com.igorgoulart.backend.assistant.service.AssistantService
import com.igorgoulart.backend.authorization.annotation.AdminOnly
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@AdminOnly
@Tag(name = "Assistant", description = "AI assistant for store units. Requires the ADMIN role and access to the selected unit.")
@RequestMapping(value = ["/api/v1/units/{unitId}/assistant"], produces = ["application/json"])
class AssistantController(
    private val assistantService: AssistantService
) {

    @PostMapping("/chat")
    @Operation(
        operationId = "chatWithAssistant",
        summary = "Chat with the assistant",
        description = "Answers a question in Portuguese using the available store data tools. Each request is independent. Requires the ADMIN role and an active unit assigned to the authenticated user."
    )
    @ApiResponses(value = [
        ApiResponse(responseCode = "200", description = "Assistant answer generated.",
            useReturnTypeSchema = true, content = [Content(mediaType = "application/json")]),
        ApiResponse(responseCode = "400", ref = "#/components/responses/InvalidRequest"),
        ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthenticated"),
        ApiResponse(responseCode = "403", description = "The user lacks the ADMIN role or access to the active unit.", content = [Content()]),
        ApiResponse(responseCode = "404", ref = "#/components/responses/UserNotFound"),
        ApiResponse(responseCode = "500", description = "The assistant request failed during processing.", content = [Content()])
    ])
    fun chat(
        @Parameter(description = "Store unit identifier.", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @PathVariable unitId: UUID,
        @RequestBody @Valid request: AssistantRequest,
        @Parameter(hidden = true) @AuthenticationPrincipal jwt: Jwt
    ): AssistantResponse {

        val answer = assistantService.chat(
            message = request.message,
            unitId = unitId,
            userId = UUID.fromString(jwt.subject)
        )

        return AssistantResponse(answer)
    }
}
