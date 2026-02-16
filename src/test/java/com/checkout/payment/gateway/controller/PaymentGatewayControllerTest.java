package com.checkout.payment.gateway.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.client.BankResponse;
import com.checkout.payment.gateway.client.BankSimulatorClient;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankUnavailableException;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private PaymentsRepository paymentsRepository;

  @MockBean
  private BankSimulatorClient bankSimulatorClient;

  @Test
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(UUID.randomUUID());
    payment.setAmount(10);
    payment.setCurrency("USD");
    payment.setStatus(PaymentStatus.AUTHORIZED);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2027);
    payment.setCardNumberLastFour(4321);

    paymentsRepository.add(payment);

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + payment.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status").value(payment.getStatus().getName()))
        .andExpect(jsonPath("$.cardNumberLastFour").value(payment.getCardNumberLastFour()))
        .andExpect(jsonPath("$.expiryMonth").value(payment.getExpiryMonth()))
        .andExpect(jsonPath("$.expiryYear").value(payment.getExpiryYear()))
        .andExpect(jsonPath("$.currency").value(payment.getCurrency()))
        .andExpect(jsonPath("$.amount").value(payment.getAmount()));
  }

  @Test
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    mvc.perform(MockMvcRequestBuilders.get("/payment/" + UUID.randomUUID()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value("Payment not found"));
  }

  @Test
  void whenValidPaymentRequestThenReturnsAuthorized() throws Exception {
    BankResponse bankResponse = new BankResponse();
    bankResponse.setAuthorized(true);
    bankResponse.setAuthorizationCode("auth-123");
    when(bankSimulatorClient.processPayment(any())).thenReturn(bankResponse);

    String requestBody = """
        {
          "card_number": "4532015112830366",
          "expiry_month": 12,
          "expiry_year": 2027,
          "currency": "USD",
          "amount": 1000,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value(366))
        .andExpect(jsonPath("$.expiryMonth").value(12))
        .andExpect(jsonPath("$.expiryYear").value(2027))
        .andExpect(jsonPath("$.currency").value("USD"))
        .andExpect(jsonPath("$.amount").value(1000));
  }

  @Test
  void whenValidPaymentRequestThenReturnsDeclined() throws Exception {
    BankResponse bankResponse = new BankResponse();
    bankResponse.setAuthorized(false);
    when(bankSimulatorClient.processPayment(any())).thenReturn(bankResponse);

    String requestBody = """
        {
          "card_number": "4532015112830368",
          "expiry_month": 6,
          "expiry_year": 2028,
          "currency": "GBP",
          "amount": 500,
          "cvv": "456"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.status").value("Declined"));
  }

  @Test
  void whenInvalidCardNumberThenReturns400WithValidationErrors() throws Exception {
    String requestBody = """
        {
          "card_number": "123",
          "expiry_month": 12,
          "expiry_year": 2027,
          "currency": "USD",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  void whenInvalidCurrencyThenReturns400WithValidationErrors() throws Exception {
    String requestBody = """
        {
          "card_number": "4532015112830366",
          "expiry_month": 12,
          "expiry_year": 2027,
          "currency": "XXX",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  void whenExpiryInPastThenReturns400WithValidationErrors() throws Exception {
    String requestBody = """
        {
          "card_number": "4532015112830366",
          "expiry_month": 1,
          "expiry_year": 2020,
          "currency": "USD",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  void whenBankUnavailableThenReturns503() throws Exception {
    when(bankSimulatorClient.processPayment(any()))
        .thenThrow(new BankUnavailableException("Bank service unavailable"));

    String requestBody = """
        {
          "card_number": "4532015112830360",
          "expiry_month": 12,
          "expiry_year": 2027,
          "currency": "USD",
          "amount": 100,
          "cvv": "123"
        }
        """;

    mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("Bank service unavailable"));
  }

  @Test
  void whenPaymentProcessedThenCanBeRetrieved() throws Exception {
    BankResponse bankResponse = new BankResponse();
    bankResponse.setAuthorized(true);
    when(bankSimulatorClient.processPayment(any())).thenReturn(bankResponse);

    String requestBody = """
        {
          "card_number": "4532015112830367",
          "expiry_month": 3,
          "expiry_year": 2029,
          "currency": "EUR",
          "amount": 2500,
          "cvv": "789"
        }
        """;

    String postResponse = mvc.perform(MockMvcRequestBuilders.post("/payment")
            .contentType(APPLICATION_JSON)
            .content(requestBody))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();

    String paymentId = com.jayway.jsonpath.JsonPath.parse(postResponse).read("$.id");

    mvc.perform(MockMvcRequestBuilders.get("/payment/" + paymentId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(paymentId))
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value(367))
        .andExpect(jsonPath("$.currency").value("EUR"))
        .andExpect(jsonPath("$.amount").value(2500));
  }
}
