package com.airline.service;

import java.lang.reflect.Field;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.Id;

@Service
public class CrudService {

    private final DeletionPolicyService deletionPolicy;

    public CrudService(DeletionPolicyService deletionPolicy) {
        this.deletionPolicy = deletionPolicy;
    }

    public <T, ID> List<T> getAll(JpaRepository<T, ID> repository) {
        return repository.findAll();
    }

    public <T, ID> T getById(JpaRepository<T, ID> repository, ID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Record not found: " + id));
    }

    public <T, ID> T save(JpaRepository<T, ID> repository, T entity) {
        return repository.save(entity);
    }

    /**
     * Updates the record identified by the URL ID. The URL ID is authoritative;
     * any ID sent in the JSON body is overwritten before saving.
     */
    public <T> T update(JpaRepository<T, Long> repository, Long id, T entity) {
        getById(repository, id); // Return HTTP 404 when the requested row does not exist.
        assignId(entity, id);
        return repository.save(entity);
    }

    @Transactional
    public <T, ID> void delete(JpaRepository<T, ID> repository, ID id) {
        T entity = getById(repository, id);
        deletionPolicy.assertCanDelete(entity);
        repository.delete(entity);
        repository.flush();
    }

    private void assignId(Object entity, Long id) {
        Class<?> currentType = entity.getClass();

        while (currentType != null && currentType != Object.class) {
            for (Field field : currentType.getDeclaredFields()) {
                if (field.isAnnotationPresent(Id.class)) {
                    try {
                        field.setAccessible(true);
                        field.set(entity, id);
                        return;
                    } catch (IllegalAccessException exception) {
                        throw new IllegalStateException(
                                "Unable to assign the URL ID to the entity", exception);
                    }
                }
            }
            currentType = currentType.getSuperclass();
        }

        throw new IllegalStateException(
                "No @Id field was found on " + entity.getClass().getSimpleName());
    }
}
