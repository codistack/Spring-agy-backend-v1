package com.andres.course.agy.springboot.springapi.app.repositories;

import com.andres.course.agy.springboot.springapi.app.models.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = {"customer", "items"})
    List<Invoice> findByCustomerIdOrderByIdAsc(Long customerId);

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findWithDetailsById(Long id);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);
}
