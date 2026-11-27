package io.virinchi.photojournalapp.security;

import io.virinchi.photojournalapp.repository.AuthRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailService implements UserDetailsService {
    private final AuthRepo authRepo;
    @Override public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return authRepo.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }
}
