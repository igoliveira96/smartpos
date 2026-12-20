package com.igorgoulart.backend.shared.dto

import io.swagger.v3.oas.annotations.media.Schema
import org.springframework.data.domain.Page

@Schema(description = "A bounded page of results.")
data class PageResponse<T>(
    @field:Schema(description = "Records in this page.")
    val items: List<T>,
    @field:Schema(description = "Zero-based page number.", example = "0")
    val page: Int,
    @field:Schema(description = "Maximum records per page.", example = "20")
    val size: Int,
    @field:Schema(description = "Total number of matching records.", example = "1")
    val totalElements: Long,
    @field:Schema(description = "Total number of pages.", example = "1")
    val totalPages: Int
)

fun <T : Any> Page<T>.toPageResponse() = PageResponse(content, number, size, totalElements, totalPages)
