package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Evidence;

import java.util.List;

public interface EvidenceService {
    List<Evidence> listAll();
    Evidence save(Evidence evidence);
    Evidence getById(String id);
    void delete(String id);
}
