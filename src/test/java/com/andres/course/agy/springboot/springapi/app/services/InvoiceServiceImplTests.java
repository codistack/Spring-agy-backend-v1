package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.CustomerNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNumberAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.mappers.InvoiceMapper;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.andres.course.agy.springboot.springapi.app.repositories.CustomerRepository;
import com.andres.course.agy.springboot.springapi.app.repositories.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceImplTests {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private CustomerRepository customerRepository;

    private InvoiceMapper invoiceMapper;
    private InvoiceServiceImpl invoiceService;

    @BeforeEach
    void setUp() {
        invoiceMapper = new InvoiceMapper();
        invoiceService = new InvoiceServiceImpl(invoiceRepository, customerRepository, invoiceMapper);
    }

    private Customer sampleCustomer(Long id) {
        Customer customer = new Customer("John", "Doe", "john@example.com", "123", "Main St");
        customer.setId(id);
        return customer;
    }

    @Test
    void testCreateInvoiceComputesItemSubtotalsAndTotal() {
        Customer customer = sampleCustomer(1L);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(invoiceRepository.findByInvoiceNumber("INV-100")).thenReturn(Optional.empty());
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        InvoiceDto request = new InvoiceDto(
                null,
                1L,
                null,
                "INV-100",
                "API Services",
                null,
                null,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 24),
                List.of(
                        new InvoiceItemDto(null, "Design", 2, new BigDecimal("150.00"), null),
                        new InvoiceItemDto(null, "Development", 1, new BigDecimal("500.00"), null)
                )
        );

        InvoiceDto result = invoiceService.create(request);

        assertEquals(10L, result.id());
        assertEquals(1L, result.customerId());
        assertEquals("John Doe", result.customerName());
        assertEquals(InvoiceStatus.PENDING, result.status());
        assertEquals(new BigDecimal("800.00"), result.total());
        assertEquals(2, result.items().size());
        assertEquals(new BigDecimal("300.00"), result.items().get(0).subtotal());
        assertEquals(new BigDecimal("500.00"), result.items().get(1).subtotal());
    }

    @Test
    void testCreateInvoiceThrowsWhenCustomerIdMissing() {
        InvoiceDto request = new InvoiceDto(null, null, null, "INV-101", "Test", BigDecimal.TEN, null, null, null, List.of());

        assertThrows(IllegalArgumentException.class, () -> invoiceService.create(request));
        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void testCreateInvoiceThrowsWhenDuplicateNumber() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer(1L)));
        when(invoiceRepository.findByInvoiceNumber("INV-DUP")).thenReturn(Optional.of(new Invoice()));

        InvoiceDto request = new InvoiceDto(null, 1L, null, "INV-DUP", "Test", BigDecimal.TEN, null, null, null, List.of());

        assertThrows(InvoiceNumberAlreadyExistsException.class, () -> invoiceService.create(request));
    }

    @Test
    void testFindByCustomerIdThrowsWhenCustomerMissing() {
        when(customerRepository.existsById(999L)).thenReturn(false);

        assertThrows(CustomerNotFoundException.class, () -> invoiceService.findByCustomerId(999L));
        verify(invoiceRepository, never()).findByCustomerIdOrderByIdAsc(any());
    }

    @Test
    void testUpdateInvoiceRecalculatesTotal() {
        Customer customer = sampleCustomer(1L);
        Invoice existing = new Invoice();
        existing.setId(5L);
        existing.setCustomer(customer);
        existing.setInvoiceNumber("INV-500");
        existing.setStatus(InvoiceStatus.PENDING);
        existing.setTotal(new BigDecimal("100.00"));

        when(invoiceRepository.findWithDetailsById(5L)).thenReturn(Optional.of(existing));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceDto updateRequest = new InvoiceDto(
                null,
                1L,
                null,
                "INV-500",
                "Updated description",
                null,
                InvoiceStatus.PAID,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 30),
                List.of(new InvoiceItemDto(null, "Consulting", 3, new BigDecimal("200.00"), null))
        );

        InvoiceDto updated = invoiceService.update(5L, updateRequest);

        assertEquals(InvoiceStatus.PAID, updated.status());
        assertEquals("Updated description", updated.description());
        assertEquals(new BigDecimal("600.00"), updated.total());
        assertEquals(1, updated.items().size());
    }

    @Test
    void testDeleteInvoiceNotFound() {
        when(invoiceRepository.existsById(77L)).thenReturn(false);

        assertThrows(InvoiceNotFoundException.class, () -> invoiceService.delete(77L));
    }
}
