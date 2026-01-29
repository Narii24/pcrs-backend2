package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.AssignedCase;

import java.util.List;

public interface AssignedCaseService {
    List<AssignedCase> listAll();
    AssignedCase save(AssignedCase assignedCase);
    AssignedCase getById(Integer id);
    void delete(Integer id);
}