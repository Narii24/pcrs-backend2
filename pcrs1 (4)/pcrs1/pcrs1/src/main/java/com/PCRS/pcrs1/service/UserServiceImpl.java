package com.PCRS.pcrs1.service;

import com.PCRS.pcrs1.model.User;
import com.PCRS.pcrs1.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public List<User> listAll() {
        return userRepository.findAll();
    }

    @Override
    public User save(User user) {
        return userRepository.saveAndFlush(user);
    }

    @Override
    public User getById(String id) {
        return userRepository.findById(id).orElse(null);
    }

    // FIXED: Implemented the missing method
    @Override
    public User getByUsername(String username) {
        return userRepository.findByUsername(username).orElse(null);
    }

    @Override
    public void insertUserNative(User user) {
        userRepository.insertUserNative(
            user.getUserId(),
            user.getFirstName(),
            user.getLastName(),
            user.getUsername(),
            user.getPassword(),
            user.getRole(),
            user.getCreatedAt(),
            user.getIsActive()
        );
    }

    @Override
    public boolean existsByIdNative(String id) {
        return userRepository.existsByIdNative(id);
    }

    @Override
    public User getByUsernameNative(String username) {
        return userRepository.findByUsernameNative(username).orElse(null);
    }

    @Override
    public void delete(String id) {
        userRepository.deleteById(id);
    }
}
