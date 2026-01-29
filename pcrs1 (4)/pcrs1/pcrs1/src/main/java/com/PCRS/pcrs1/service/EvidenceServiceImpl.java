package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Evidence;
import com.PCRS.pcrs1.repository.EvidenceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EvidenceServiceImpl implements EvidenceService {

    @Autowired
    private EvidenceRepository repository;

    @Override
    public List<Evidence> listAll() {
        return repository.findAll();
    }

    @Override
    public Evidence save(Evidence evidence) {
        return repository.save(evidence);
    }

    @Override
    public Evidence getById(String id) {
        return repository.findById(id).orElseThrow(() -> new RuntimeException("Evidence not found"));
    }

    @Override
    public void delete(String id) {
        repository.deleteById(id);
    }
}