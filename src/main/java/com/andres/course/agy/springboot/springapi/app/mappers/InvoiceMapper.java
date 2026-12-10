package com.andres.course.agy.springboot.springapi.app.mappers;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    /**
     * Map Invoice Entity to InvoiceDto.
     */
    public InvoiceDto entityToDto(Invoice invoice) {
        if (invoice == null) {
            return null;
        }
        Customer customer = invoice.getCustomer();
        Long customerId = customer != null ? customer.getId() : null;
        String customerName = customer != null
                ? (customer.getFirstName() + " " + customer.getLastName()).trim()
                : null;

        List<InvoiceItemDto> itemDtos = invoice.getItems() == null
                ? List.of()
                : invoice.getItems().stream().map(this::itemToDto).toList();

        return new InvoiceDto(
                invoice.getId(),
                customerId,
                customerName,
                invoice.getInvoiceNumber(),
                invoice.getDescription(),
                invoice.getTotal(),
                invoice.getStatus(),
                invoice.getIssueDate(),
                invoice.getDueDate(),
                itemDtos
        );
    }

    /**
     * Map InvoiceDto to Invoice Entity (customer association is resolved in service).
     */
    public Invoice dtoToEntity(InvoiceDto dto) {
        if (dto == null) {
            return null;
        }
        Invoice invoice = new Invoice();
        invoice.setId(dto.id());
        invoice.setInvoiceNumber(dto.invoiceNumber());
        invoice.setDescription(dto.description());
        invoice.setTotal(dto.total());
        invoice.setStatus(dto.status());
        invoice.setIssueDate(dto.issueDate());
        invoice.setDueDate(dto.dueDate());
        if (dto.items() != null) {
            List<InvoiceItem> entities = dto.items().stream().map(this::dtoToItem).toList();
            invoice.replaceItems(entities);
        }
        return invoice;
    }

    public InvoiceItemDto itemToDto(InvoiceItem item) {
        if (item == null) {
            return null;
        }
        return new InvoiceItemDto(
                item.getId(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }

    public InvoiceItem dtoToItem(InvoiceItemDto dto) {
        if (dto == null) {
            return null;
        }
        InvoiceItem item = new InvoiceItem();
        item.setId(dto.id());
        item.setDescription(dto.description());
        item.setQuantity(dto.quantity());
        item.setUnitPrice(dto.unitPrice());
        item.recalculateSubtotal();
        return item;
    }
}
