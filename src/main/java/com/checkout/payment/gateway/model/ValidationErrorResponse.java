package com.checkout.payment.gateway.model;

import java.util.List;

public class ValidationErrorResponse {

  private final String message;
  private final List<FieldError> errors;

  public ValidationErrorResponse(String message, List<FieldError> errors) {
    this.message = message;
    this.errors = errors;
  }

  public String getMessage() {
    return message;
  }

  public List<FieldError> getErrors() {
    return errors;
  }

  public record FieldError(String field, String message) {
  }
}
