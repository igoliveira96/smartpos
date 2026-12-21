package com.igorgoulart.backend.assistant.service

import com.igorgoulart.backend.assistant.tool.StockTools
import com.igorgoulart.backend.unit.service.UnitService
import org.springframework.ai.chat.client.ChatClient
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class AssistantService(
    builder: ChatClient.Builder,
    private val stockTools: StockTools,
    private val unitService: UnitService
) {

    private val chatClient = builder.build()

    fun chat(
        message: String,
        unitId: UUID,
        userId: UUID
    ): String {

        val units = unitService.findByUserId(userId).units

        if (units.none { it.id == unitId && it.active }) {
            throw AccessDeniedException("Access to the unit is denied.")
        }

        return chatClient.prompt()
            .system(
                """
                You are the SmartPOS assistant.
                Use the available tools to retrieve store data.
                Always respond in English, regardless of the language of the user's message.
                Use 5 units as the default low-stock threshold.
                Inform the user when data is unavailable.

                Use stock modification tools only when the user explicitly requests a stock movement.

                Ask for the product name, quantity, or reason when necessary.

                Report the result of the stock movement after the tool has executed.
                """.trimIndent()
            )
            .user(message)
            .tools(stockTools)
            .toolContext(
                mapOf(
                    "unitId" to unitId,
                    "userId" to userId
                )
            )
            .call()
            .content()
            ?: "Unable to generate a response."
    }
}
