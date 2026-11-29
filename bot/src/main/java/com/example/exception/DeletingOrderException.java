package com.example.exception;

public class DeletingOrderException extends RuntimeException {
  public DeletingOrderException(String message) {
    super(message);
  }
}
