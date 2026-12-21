package com.igorgoulart.backend.assistant.tool

import com.igorgoulart.backend.assistant.dto.LowStockItem
import com.igorgoulart.backend.stock.dto.CreateStockMovementRequest
import com.igorgoulart.backend.stock.dto.StockMovementResponse
import com.igorgoulart.backend.stock.entity.StockMovementType
import com.igorgoulart.backend.stock.service.StockService
import org.springframework.ai.chat.model.ToolContext
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.util.UUID

@Component
class StockTools(
    private val stockService: StockService
) {

    @Tool(
        description = "Finds products with stock below the specified quantity."
    )
    fun getLowStock(
        @ToolParam(description = "Stock quantity threshold")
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

    @Tool(
        description = "Adds a quantity to a product's stock when explicitly requested by the user."
    )
    fun increaseStock(
        @ToolParam(description = "Exact product name")
        productName: String,

        @ToolParam(description = "Quantity to add to stock")
        quantity: BigDecimal,

        @ToolParam(description = "Reason for the stock entry")
        reason: String,

        context: ToolContext
    ): StockMovementResponse {

        require(quantity.signum() > 0)
        require(quantity.stripTrailingZeros().scale() <= 3)
        require(quantity <= BigDecimal("99999999999.999"))
        require(reason.isNotBlank() && reason.length <= 500)

        val unitId = context.context["unitId"] as UUID
        val userId = context.context["userId"] as UUID

        val productId = stockService.findProductIdByName(
            unitId,
            productName
        )

        return stockService.createMovement(
            unitId = unitId,
            productId = productId,
            userId = userId,
            request = CreateStockMovementRequest(
                type = StockMovementType.ENTRY,
                quantity = quantity,
                reason = reason
            )
        )
    }
}
