package com.andres.course.agy.springboot.springapi.app.services;

import com.andres.course.agy.springboot.springapi.app.dto.InvoiceDto;
import com.andres.course.agy.springboot.springapi.app.dto.InvoiceItemDto;
import com.andres.course.agy.springboot.springapi.app.exceptions.CustomerNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNotFoundException;
import com.andres.course.agy.springboot.springapi.app.exceptions.InvoiceNumberAlreadyExistsException;
import com.andres.course.agy.springboot.springapi.app.mappers.InvoiceMapper;
import com.andres.course.agy.springboot.springapi.app.models.Customer;
import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceItem;
import com.andres.course.agy.springboot.springapi.app.models.InvoiceStatus;
import com.andres.course.agy.springboot.springapi.app.repositories.CustomerRepository;
import com.andres.course.agy.springboot.springapi.app.repositories.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final InvoiceMapper invoiceMapper;

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            CustomerRepository customerRepository,
            InvoiceMapper invoiceMapper) {
        this.invoiceRepository = invoiceRepository;
        this.customerRepository = customerRepository;
        this.invoiceMapper = invoiceMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDto> findAll() {
        return invoiceRepository.findAllByOrderByIdAsc().stream()
                .map(invoiceMapper::entityToDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceDto findById(Long id) {
        Invoice invoice = invoiceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new InvoiceNotFoundException(id));
        return invoiceMapper.entityToDto(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InvoiceDto> findByCustomerId(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException(customerId);
        }
        return invoiceRepository.findByCustomerIdOrderByIdAsc(customerId).stream()
                .map(invoiceMapper::entityToDto)
                .toList();
    }

    @Override
    @Transactional
    public InvoiceDto create(InvoiceDto invoiceDto) {
        if (invoiceDto.customerId() == null) {
            throw new IllegalArgumentException("Customer id is mandatory");
        }
        Customer customer = customerRepository.findById(invoiceDto.customerId())
                .orElseThrow(() -> new CustomerNotFoundException(invoiceDto.customerId()));

        if (invoiceRepository.findByInvoiceNumber(invoiceDto.invoiceNumber()).isPresent()) {
            throw new InvoiceNumberAlreadyExistsException(invoiceDto.invoiceNumber());
        }

        Invoice invoice = invoiceMapper.dtoToEntity(invoiceDto);
        invoice.setId(null);
        invoice.setCustomer(customer);
        if (invoice.getStatus() == null) {
            invoice.setStatus(InvoiceStatus.PENDING);
        }
        if (invoice.getIssueDate() == null) {
            invoice.setIssueDate(LocalDate.now());
        }

        applyItemsAndTotal(invoice, invoiceDto.items(), invoiceDto.total());

        Invoice savedInvoice = invoiceRepository.save(invoice);
        return invoiceMapper.entityToDto(savedInvoice);
    }

    @Override
    @Transactional
    public InvoiceDto createForCustomer(Long customerId, InvoiceDto invoiceDto) {
        InvoiceDto scopedDto = new InvoiceDto(
                null,
                customerId,
                invoiceDto.customerName(),
                invoiceDto.invoiceNumber(),
                invoiceDto.description(),
                invoiceDto.total(),
                invoiceDto.status(),
                invoiceDto.issueDate(),
                invoiceDto.dueDate(),
                invoiceDto.items());
        return create(scopedDto);
    }

    @Override
    @Transactional
    public InvoiceDto update(Long id, InvoiceDto invoiceDto) {
        Invoice existingInvoice = invoiceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new InvoiceNotFoundException(id));

        if (invoiceDto.customerId() != null
                && !invoiceDto.customerId().equals(existingInvoice.getCustomer().getId())) {
            Customer newCustomer = customerRepository.findById(invoiceDto.customerId())
                    .orElseThrow(() -> new CustomerNotFoundException(invoiceDto.customerId()));
            existingInvoice.setCustomer(newCustomer);
        }

        if (!existingInvoice.getInvoiceNumber().equalsIgnoreCase(invoiceDto.invoiceNumber())
                && invoiceRepository.findByInvoiceNumber(invoiceDto.invoiceNumber()).isPresent()) {
            throw new InvoiceNumberAlreadyExistsException(invoiceDto.invoiceNumber());
        }

        existingInvoice.setInvoiceNumber(invoiceDto.invoiceNumber());
        existingInvoice.setDescription(invoiceDto.description());
        if (invoiceDto.status() != null) {
            existingInvoice.setStatus(invoiceDto.status());
        }
        if (invoiceDto.issueDate() != null) {
            existingInvoice.setIssueDate(invoiceDto.issueDate());
        }
        existingInvoice.setDueDate(invoiceDto.dueDate());

        BigDecimal fallbackTotal = invoiceDto.total() != null
                ? invoiceDto.total()
                : existingInvoice.getTotal();
        applyItemsAndTotal(existingInvoice, invoiceDto.items(), fallbackTotal);

        Invoice updatedInvoice = invoiceRepository.save(existingInvoice);
        return invoiceMapper.entityToDto(updatedInvoice);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!invoiceRepository.existsById(id)) {
            throw new InvoiceNotFoundException(id);
        }
        invoiceRepository.deleteById(id);
    }

    private void applyItemsAndTotal(Invoice invoice, List<InvoiceItemDto> itemDtos, BigDecimal fallbackTotal) {
        if (itemDtos != null && !itemDtos.isEmpty()) {
            List<InvoiceItem> items = itemDtos.stream()
                    .map(dto -> {
                        InvoiceItem item = invoiceMapper.dtoToItem(dto);
                        item.setId(null);
                        item.recalculateSubtotal();
                        return item;
                    })
                    .toList();
            invoice.replaceItems(items);
            BigDecimal computedTotal = items.stream()
                    .map(InvoiceItem::getSubtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            invoice.setTotal(computedTotal);
        } else {
            invoice.replaceItems(List.of());
            invoice.setTotal(fallbackTotal != null ? fallbackTotal : BigDecimal.ZERO);
        }
    }
}
