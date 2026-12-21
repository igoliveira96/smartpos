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
            throw AccessDeniedException("Unidade sem acesso")
        }

        return chatClient.prompt()
            .system(
                """
                Você é o assistente do SmartPOS.
                Utilize as ferramentas para consultar os dados da loja.
                Responda em português.
                Considere 5 unidades como limite padrão de estoque baixo.
                Informe quando os dados estiverem indisponíveis.
                """.trimIndent()
            )
            .user(message)
            .tools(stockTools)
            .toolContext(mapOf("unitId" to unitId))
            .call()
            .content()
            ?: "Não foi possível gerar uma resposta."
    }
}
