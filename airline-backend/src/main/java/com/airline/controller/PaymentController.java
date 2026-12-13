package com.airline.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import java.util.List;
import com.airline.dto.PaymentDetailsResponse;
import com.airline.dto.PaymentRequest;
import com.airline.service.PaymentService;
import com.airline.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;

import com.airline.entity.Payment;
import com.airline.repository.PaymentRepository;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/payments")
@CrossOrigin(origins = "http://localhost:4200")
public class PaymentController extends CrudController<Payment> {

    private final PaymentService paymentService;
    public PaymentController(PaymentRepository repository, CrudService service, PaymentService paymentService) {
        super(repository, service);
        this.paymentService = paymentService;
    }

    @PostMapping("/initiate")
    public ResponseEntity<PaymentDetailsResponse> initiate(@Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.initiate(request,
                principal.role().equals("ADMIN") ? null : principal.userId()));
    }
    @GetMapping("/history") @PreAuthorize("hasRole('ADMIN')") public List<PaymentDetailsResponse> history() { return paymentService.history(); }
    @GetMapping("/mine") @PreAuthorize("hasRole('CUSTOMER')") public List<PaymentDetailsResponse> mine(@AuthenticationPrincipal UserPrincipal principal) { return paymentService.byOwner(principal.userId()); }
    @GetMapping("/booking/{bookingId}") public List<PaymentDetailsResponse> byBooking(@PathVariable Long bookingId, @AuthenticationPrincipal UserPrincipal principal) { return paymentService.byBooking(bookingId, principal.role().equals("ADMIN") ? null : principal.userId()); }
    @GetMapping("/pnr") public List<PaymentDetailsResponse> byPnr(@RequestParam String value, @AuthenticationPrincipal UserPrincipal principal) { return paymentService.byPnr(value, principal.role().equals("ADMIN") ? null : principal.userId()); }
    @Override @GetMapping @PreAuthorize("hasRole('ADMIN')") public List<Payment> getAll() { return super.getAll(); }
    @Override @GetMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public Payment getById(@PathVariable Long id) { return super.getById(id); }
    @Override @PostMapping @PreAuthorize("hasRole('ADMIN')") public Payment create(@RequestBody Payment ignored) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Use /api/payments/initiate for simulated payments."); }
    @Override @org.springframework.web.bind.annotation.PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public Payment update(@PathVariable Long id, @RequestBody Payment ignored) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT, "Payment history is immutable."); }
    @Override @org.springframework.web.bind.annotation.DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public String delete(@PathVariable Long id) { throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT, "Payment history cannot be deleted."); }
}
