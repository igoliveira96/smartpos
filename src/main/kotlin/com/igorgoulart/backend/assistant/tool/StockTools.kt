package com.igorgoulart.backend.assistant.tool

import com.igorgoulart.backend.assistant.dto.LowStockItem
import com.igorgoulart.backend.stock.service.StockService
import org.springframework.ai.chat.model.ToolContext
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class StockTools(
    private val stockService: StockService
) {

    @Tool(
        description = "Consulta produtos com estoque abaixo de uma quantidade informada"
    )
    fun getLowStock(
        @ToolParam(description = "Limite de quantidade em estoque")
        threshold: Int,
        context: ToolContext
    ): List<LowStockItem> {

        require(threshold > 0)

        val unitId = context.context["unitId"] as UUID

        return stockService.findLowStock(
            unitId,
            threshold.toBigDecimal()
        )
    }
}
