package com.checkout.payment.gateway.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public class BankRequest {

  @JsonProperty("card_number")
  private String cardNumber;

  @JsonProperty("expiry_date")
  private String expiryDate;

  private String currency;
  private Long amount;
  private String cvv;

  public BankRequest(String cardNumber, String expiryDate, String currency, Long amount, String cvv) {
    this.cardNumber = cardNumber;
    this.expiryDate = expiryDate;
    this.currency = currency;
    this.amount = amount;
    this.cvv = cvv;
  }

  public String getCardNumber() {
    return cardNumber;
  }

  public String getExpiryDate() {
    return expiryDate;
  }

  public String getCurrency() {
    return currency;
  }

  public Long getAmount() {
    return amount;
  }

  public String getCvv() {
    return cvv;
  }
}
