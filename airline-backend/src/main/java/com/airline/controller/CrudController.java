package com.airline.controller;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.airline.service.CrudService;

public abstract class CrudController<T> {

    protected final JpaRepository<T, Long> repository;
    protected final CrudService service;

    public CrudController(
            JpaRepository<T, Long> repository,
            CrudService service) {
        this.repository = repository;
        this.service = service;
    }

    @GetMapping
    public List<T> getAll() {
        return service.getAll(repository);
    }

    @GetMapping("/{id}")
    public T getById(@PathVariable Long id) {
        return service.getById(repository, id);
    }

    @PostMapping
    public T create(@RequestBody T entity) {
        return service.save(repository, entity);
    }

    @PutMapping("/{id}")
    public T update(
            @PathVariable Long id,
            @RequestBody T entity) {
        return service.update(repository, id, entity);
    }

    @DeleteMapping("/{id}")
    public String delete(@PathVariable Long id) {
        service.delete(repository, id);
        return "Record deleted successfully";
    }
}
