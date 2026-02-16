package com.checkout.payment.gateway.client;

import com.checkout.payment.gateway.exception.BankUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

@Component
public class BankSimulatorClient {

  private final RestTemplate restTemplate;
  private final String bankUrl;

  public BankSimulatorClient(RestTemplate restTemplate,
      @Value("${bank.simulator.url:http://localhost:8080}") String bankUrl) {
    this.restTemplate = restTemplate;
    this.bankUrl = bankUrl;
  }

  public BankResponse processPayment(BankRequest request) {
    String url = bankUrl + "/payments";
    try {
      ResponseEntity<BankResponse> response = restTemplate.postForEntity(url, request, BankResponse.class);
      return response.getBody();
    } catch (HttpStatusCodeException e) {
      HttpStatusCode status = e.getStatusCode();
      if (status.value() == 503) {
        throw new BankUnavailableException("Bank service unavailable", e);
      }
      throw e;
    }
  }
}
