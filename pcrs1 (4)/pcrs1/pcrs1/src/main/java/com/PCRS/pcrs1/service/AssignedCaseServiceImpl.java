package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.AssignedCase;
import com.PCRS.pcrs1.repository.AssignedCaseRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AssignedCaseServiceImpl implements AssignedCaseService {

    @Autowired
    private AssignedCaseRepository repository;

    @Override
    public List<AssignedCase> listAll() {
        return repository.findAll();
    }

    @Override
    public AssignedCase save(AssignedCase assignedCase) {
        return repository.save(assignedCase);
    }

    @Override
    public AssignedCase getById(Integer id) {
        return repository.findById(id).orElseThrow(() -> new RuntimeException("AssignedCase not found"));
    }

    @Override
    public void delete(Integer id) {
        repository.deleteById(id);
    }
}