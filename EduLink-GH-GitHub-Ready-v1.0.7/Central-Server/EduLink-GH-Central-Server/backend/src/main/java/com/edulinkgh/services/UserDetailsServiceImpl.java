package com.edulinkgh.services;

import com.edulinkgh.models.User;
import com.edulinkgh.repositories.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    public UserDetailsServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
        throws UsernameNotFoundException {

        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException("User not found.");
        }

        User user = userRepository.findByEmail(
            email.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() ->
            new UsernameNotFoundException("User not found.")
        );

        boolean enabled =
            user.getStatus() != User.AccountStatus.SUSPENDED;

        return new org.springframework.security.core.userdetails.User(
            user.getEmail(),
            user.getPassword(),
            enabled,
            true,
            true,
            enabled,
            List.of(
                new SimpleGrantedAuthority(
                    "ROLE_" + user.getRole().name()
                )
            )
        );
    }
}
