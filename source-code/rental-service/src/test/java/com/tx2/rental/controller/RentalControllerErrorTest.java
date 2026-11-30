package com.tx2.rental.controller;

import com.tx2.rental.exception.GlobalExceptionHandler;
import com.tx2.rental.service.RentalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RentalController.class)
@Import(GlobalExceptionHandler.class)
class RentalControllerErrorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RentalService rentalService;

    @Test
    void invalidInputReturnsBadRequestJson() throws Exception {
        mockMvc.perform(post("/api/v1/rentals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerName": "",
                                  "customerPhone": "bad",
                                  "vehicleId": 0,
                                  "rentalDays": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value("/api/v1/rentals"));
    }

    @Test
    void providerNotFoundReturnsNotFoundJson() throws Exception {
        when(rentalService.createRental(any())).thenThrow(notFound());

        mockMvc.perform(validRentalRequest())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message")
                        .value("Không tìm thấy xe với mã ID tương ứng bên Vehicle Service"));
    }

    @Test
    void providerConnectionFailureReturnsServiceUnavailableJson() throws Exception {
        when(rentalService.createRental(any()))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(validRentalRequest())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message")
                        .value("Dịch vụ Vehicle Service hiện không khả dụng hoặc quá thời gian phản hồi"));
    }

    @Test
    void otherProviderHttpErrorsReturnBadGatewayJson() throws Exception {
        when(rentalService.createRental(any())).thenThrow(serverError());

        mockMvc.perform(validRentalRequest())
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message")
                        .value("Vehicle Service trả về lỗi HTTP ngoài hợp đồng"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder validRentalRequest() {
        return post("/api/v1/rentals")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "customerName": "Nguyen Van A",
                          "customerPhone": "0901234567",
                          "vehicleId": 1,
                          "rentalDays": 2
                        }
                        """);
    }

    private HttpClientErrorException.NotFound notFound() {
        return (HttpClientErrorException.NotFound) HttpClientErrorException.create(
                HttpStatus.NOT_FOUND,
                "Not Found",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
    }

    private HttpServerErrorException.InternalServerError serverError() {
        return (HttpServerErrorException.InternalServerError) HttpServerErrorException.create(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
    }
}
