package com.example.bankcards.service;

import com.example.bankcards.entity.Role;
import com.example.bankcards.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
@JBossLog
public class RoleService {

    private final RoleRepository roleRepo;

    public Role findByName(String name) {
        log.debugf("role.findByName attempt name=%s", name);

        return roleRepo.findByName(name).orElseThrow(() -> {
            log.warnf("role.findByName notFound name=%s", name);
            return new NoSuchElementException(String.format("Role %s not found", name));
        });
    }

    public Role getUserRole() {
        log.debug("role.getUserRole");
        return findByName("ROLE_USER");
    }

    public Role getAdminRole() {
        log.debug("role.getAdminRole");
        return findByName("ROLE_ADMIN");
    }
}

