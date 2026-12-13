package com.airline.controller;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.airline.entity.BaggageItem;
import com.airline.entity.BaggageItemId;
import com.airline.repository.BaggageItemRepository;
import com.airline.service.DeletionPolicyService;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/baggage-items")
@CrossOrigin(origins = "http://localhost:4200")
public class BaggageItemController {

    private final BaggageItemRepository repository;
    private final DeletionPolicyService deletionPolicy;

    public BaggageItemController(BaggageItemRepository repository, DeletionPolicyService deletionPolicy) {
        this.repository = repository;
        this.deletionPolicy = deletionPolicy;
    }

    @GetMapping
    public List<BaggageItem> getAll() {
        return repository.findAll();
    }

    @PostMapping
    public BaggageItem create(@RequestBody BaggageItem item) {
        return repository.save(item);
    }

    @GetMapping("/{baggageId}/{sequence}")
    public BaggageItem getById(
            @PathVariable Long baggageId,
            @PathVariable Integer sequence) {

        BaggageItemId id = new BaggageItemId();
        id.baggage = baggageId;
        id.baggageSequence = sequence;

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
    }

    @DeleteMapping("/{baggageId}/{sequence}")
    @Transactional
    public String delete(
            @PathVariable Long baggageId,
            @PathVariable Integer sequence) {

        BaggageItemId id = new BaggageItemId();
        id.baggage = baggageId;
        id.baggageSequence = sequence;

        BaggageItem item = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
        // Baggage items are independently removable, but their parent history is never cascaded.
        deletionPolicy.assertCanDelete(item);
        repository.delete(item);
        return "Baggage item deleted";
    }
}
