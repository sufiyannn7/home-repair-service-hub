package edu.sst.homerepairservicehub.validation;

import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CustomerProfilePatchValidator implements ConstraintValidator<ValidCustomerProfilePatch, CustomerProfilePatchRequest> {

    @Override
    public boolean isValid(CustomerProfilePatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isNameSet() && request.getName() == null) {
            addViolation(context, "name", "Name must not be null");
            valid = false;
        }
        if (request.isEmailSet() && (request.getEmail() == null || request.getEmail().isBlank())) {
            addViolation(context, "email", "Email must not be null or blank");
            valid = false;
        }
        if (request.isServiceAreaSet() && request.getServiceArea() == null) {
            addViolation(context, "serviceArea", "Service area must not be null");
            valid = false;
        }
        if (request.isTagsSet() && request.getTags() == null) {
            addViolation(context, "tags", "Tags must not be null");
            valid = false;
        }

        return valid;
    }

    private void addViolation(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
