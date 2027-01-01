package edu.sst.homerepairservicehub.exception;

public class DuplicateCustomerProfileEmailException extends RuntimeException {

    public DuplicateCustomerProfileEmailException(String email) {
        super("A customer profile already exists with email: " + email);
    }
}
