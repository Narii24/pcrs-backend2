package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Party;
import com.PCRS.pcrs1.repository.PartyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PartyServiceImpl implements PartyService {

    @Autowired
    private PartyRepository repository;

    @Override
    @Transactional(readOnly = true)
    public List<Party> listAll() {
        return repository.findAllWithCase();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Party> listByCaseId(String caseId) {
        return repository.findAllByCaseId(caseId);
    }

    @Override
    @Transactional
    public Party save(Party party) {
        return repository.save(party);
    }

    @Override
    @Transactional(readOnly = true)
    public Party getById(String id) {
        return repository.findByIdWithCase(id).orElseThrow(() -> new RuntimeException("Party not found"));
    }

    @Override
    @Transactional
    public void delete(String id) {
        repository.deleteById(id);
    }
}