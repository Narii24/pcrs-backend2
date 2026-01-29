package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.Case;
import com.PCRS.pcrs1.model.User;

import java.util.List;

public interface CaseService {
    List<Case> listAll();
    Case save(Case caseEntity);
    Case getById(String id);
    Case getByCaseNumber(Integer caseNumber);
    Case getLatestForUser(User user);

    Case getByIdNative(String id);

    int updateCaseNative(Case c);

    void delete(String id);
    
    int deleteByIdNative(String id);
}
