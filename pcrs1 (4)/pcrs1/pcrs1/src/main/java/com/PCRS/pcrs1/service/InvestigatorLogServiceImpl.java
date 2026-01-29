package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.InvestigatorLog;
import com.PCRS.pcrs1.repository.InvestigatorLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InvestigatorLogServiceImpl implements InvestigatorLogService {

    @Autowired
    private InvestigatorLogRepository repository;

    @Override
    public List<InvestigatorLog> listAll() {
        return repository.findAll();
    }

    @Override
    public InvestigatorLog save(InvestigatorLog log) {
        return repository.save(log);
    }

    @Override
    public InvestigatorLog getById(String id) {
        return repository.findById(id).orElseThrow(() -> new RuntimeException("InvestigatorLog not found"));
    }

    @Override
    public void delete(String id) {
        repository.deleteById(id);
    }
}