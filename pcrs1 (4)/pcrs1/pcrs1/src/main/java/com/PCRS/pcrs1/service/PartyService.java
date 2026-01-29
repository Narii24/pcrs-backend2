package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Party;

import java.util.List;

public interface PartyService {
    List<Party> listAll();
    List<Party> listByCaseId(String caseId);
    Party save(Party party);
    Party getById(String id);
    void delete(String id);
}