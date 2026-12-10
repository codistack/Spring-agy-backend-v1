package com.andres.course.agy.springboot.springapi.app.exceptions;

public class InvoiceNumberAlreadyExistsException extends RuntimeException {
    public InvoiceNumberAlreadyExistsException(String invoiceNumber) {
        super("Invoice already exists with number: " + invoiceNumber);
    }
}
