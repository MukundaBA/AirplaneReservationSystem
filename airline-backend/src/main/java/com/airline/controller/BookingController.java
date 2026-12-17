package com.airline.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.airline.security.UserPrincipal;
import java.util.List;

import com.airline.dto.BookingDetailsResponse;
import com.airline.dto.AdminBookingResponse;
import com.airline.dto.CompleteBookingRequest;
import com.airline.dto.BookingDraftRequest;
import com.airline.dto.BookingOwnerRequest;
import com.airline.dto.BookingRequest;
import com.airline.entity.Booking;
import com.airline.repository.BookingRepository;
import com.airline.service.BookingService;
import com.airline.service.CrudService;

@RestController
@RequestMapping("/api/bookings")
@CrossOrigin(origins = "http://localhost:4200")
public class BookingController extends CrudController<Booking> {

    private final BookingService bookingService;

    public BookingController(
            BookingRepository repository,
            CrudService service,
            BookingService bookingService) {
        super(repository, service);
        this.bookingService = bookingService;
    }

    @PostMapping("/confirm")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<BookingDetailsResponse> confirm(@Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.confirm(request, principal.userId()));
    }

    @GetMapping("/lookup")
    public BookingDetailsResponse lookup(@RequestParam String pnr, @AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.lookupByPnr(pnr, principal.role().equals("ADMIN") ? null : principal.userId());
    }

    @GetMapping("/mine") @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingDetailsResponse> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.listOwned(principal.userId());
    }

    @PostMapping("/{bookingId}/complete")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingDetailsResponse completeDraft(
            @PathVariable Long bookingId,
            @Valid @RequestBody CompleteBookingRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.completeDraft(bookingId, request, principal.userId());
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdminBookingResponse> adminBookings() {
        return bookingService.listAdminBookings();
    }

    @PostMapping("/{bookingId}/cancel")
    public BookingDetailsResponse cancel(
            @PathVariable Long bookingId,
            @RequestBody CancellationRequest request, @AuthenticationPrincipal UserPrincipal principal) {
        return bookingService.cancel(bookingId, request == null ? null : request.reason(),
                principal.role().equals("ADMIN") ? null : principal.userId());
    }

    @Override
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Booking create(@RequestBody Booking draft) {
        return bookingService.createPendingDraft(draft.bookingDate);
    }

    @PostMapping("/drafts")
    @PreAuthorize("hasRole('ADMIN')")
    public Booking createDraft(@Valid @RequestBody BookingDraftRequest draft) {
        return bookingService.createPendingDraft(draft.bookingDate(), draft.ownerUserId());
    }

    @PutMapping("/{bookingId}/owner")
    @PreAuthorize("hasRole('ADMIN')")
    public Booking assignOwner(
            @PathVariable Long bookingId,
            @Valid @RequestBody BookingOwnerRequest request) {
        return bookingService.assignOwner(bookingId, request.ownerUserId());
    }

    @Override
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Booking update(@PathVariable Long id, @RequestBody Booking booking) {
        return bookingService.updateDraft(id, booking);
    }

    @Override
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public String delete(@PathVariable Long id) {
        bookingService.deleteDraft(id);
        return "Booking deleted";
    }

    @Override @GetMapping @PreAuthorize("hasRole('ADMIN')")
    public List<Booking> getAll() { return super.getAll(); }
    @Override @GetMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public Booking getById(@PathVariable Long id) { return super.getById(id); }

    public record CancellationRequest(String reason) {
    }
}
