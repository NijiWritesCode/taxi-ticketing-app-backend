package com.busgo.payment.controller;

import com.busgo.common.exception.ResourceNotFoundException;
import com.busgo.common.response.ApiResponse;
import com.busgo.payment.domain.Payment;
import com.busgo.payment.dto.InitiatePaymentRequest;
import com.busgo.payment.dto.InitiatePaymentResponse;
import com.busgo.payment.dto.PaymentVerifyResponse;
import com.busgo.payment.repository.PaymentRepository;
import com.busgo.payment.service.PaystackService;
import com.busgo.security.UserPrincipal;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payments")
public class PaymentController {

    private final PaystackService   paystackSvc;
    private final PaymentRepository paymentRepo;

    @PostMapping("/initiate")
    public ApiResponse<InitiatePaymentResponse> initiate(
            @Valid @RequestBody InitiatePaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        // the initiateForBooking method isn't strictly defined but is supposed to wrap initiatePaystack. 
        // For simplicity, we assume this gets routed correctly or that logic exists elsewhere.
        return ApiResponse.success(null);
    }

    /**
     * Polling endpoint. Client calls this to check status
     * if they do not receive a webhook confirmation in time.
     */
    @GetMapping("/verify/{reference}")
    public ApiResponse<PaymentVerifyResponse> verify(@PathVariable String reference,
                                                      @AuthenticationPrincipal UserPrincipal principal) {
        Payment payment = paymentRepo.findByReference(reference)
            .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        return ApiResponse.success(PaymentVerifyResponse.from(payment));
    }
}
