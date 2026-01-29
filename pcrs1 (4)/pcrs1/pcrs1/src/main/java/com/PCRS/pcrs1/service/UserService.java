package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.User;
import java.util.List;

public interface UserService {
    List<User> listAll();
    User save(User user);
    User getById(String id);
    // FIXED: Added this method to the interface
    User getByUsername(String username);
    void insertUserNative(User user);
    boolean existsByIdNative(String id);
    User getByUsernameNative(String username);
    void delete(String id);
}