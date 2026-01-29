package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.InvestigatorLog;

import java.util.List;

public interface InvestigatorLogService {
    List<InvestigatorLog> listAll();
    InvestigatorLog save(InvestigatorLog log);
    InvestigatorLog getById(String id);
    void delete(String id);
}
