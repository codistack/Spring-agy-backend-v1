package com.andres.course.agy.springboot.springapi.app.dto;

import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InvoiceDto(
        Long id,

        Long customerId,

        String customerName,

        @NotBlank(message = "Invoice number is mandatory")
        @Size(max = 50, message = "Invoice number must be at most 50 characters")
        String invoiceNumber,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description,

        @DecimalMin(value = "0.00", message = "Total must be non-negative")
        BigDecimal total,

        InvoiceStatus status,

        LocalDate issueDate,

        LocalDate dueDate,

        @Valid
        List<InvoiceItemDto> items
) {
}
