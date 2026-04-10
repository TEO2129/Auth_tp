package com.example.auth.service;

import com.example.auth.entity.User;
import com.example.auth.exception.AuthenticationFailedException;
import com.example.auth.exception.InvalidInputException;
import com.example.auth.exception.ResourceConflictException;
import com.example.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/** Service principal d'authentification */
@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;

    /** Constructeur avec injection de dépendance. */
    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Inscrit un nouvel utilisateur. */
    public User register(String email, String password) {
        // Validation email
        if (email == null || email.isBlank()) {
            throw new InvalidInputException("L'email ne peut pas être vide.");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new InvalidInputException("Format d'email invalide.");
        }

        // Validation mot de passe
        if (password == null || password.length() < 4) {
            throw new InvalidInputException("Le mot de passe doit contenir au moins 4 caractères.");
        }

        // Vérification email unique
        if (userRepository.findByEmail(email).isPresent()) {
            logger.warn("Inscription échouée – email déjà existant : {}", email);
            throw new ResourceConflictException("Cet email est déjà utilisé.");
        }

        User user = new User(email, password);
        userRepository.save(user);
        logger.info("Inscription réussie pour : {}", email);
        return user;
    }

    /** Authentifie un utilisateur par email et mot de passe */
    public String login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new InvalidInputException("Email et mot de passe sont obligatoires.");
        }

        Optional<User> optUser = userRepository.findByEmail(email);

        if (optUser.isEmpty()) {
            logger.warn("Connexion échouée – email inconnu : {}", email);
            throw new AuthenticationFailedException("Email ou mot de passe incorrect.");
        }

        User user = optUser.get();
        if (!user.getPassword().equals(password)) {
            logger.warn("Connexion échouée – mot de passe incorrect pour : {}", email);
            throw new AuthenticationFailedException("Email ou mot de passe incorrect.");
        }

        // Génération d'un token de session simple
        String token = UUID.randomUUID().toString();
        user.setSessionToken(token);
        userRepository.save(user);

        logger.info("Connexion réussie pour : {}", email);
        return token;
    }

    /**Récupère les informations d'un utilisateur via son token de session. */
    public User getMe(String token) {
        if (token == null || token.isBlank()) {
            throw new AuthenticationFailedException("Token de session manquant.");
        }
        return userRepository.findBySessionToken(token)
                .orElseThrow(() -> new AuthenticationFailedException("Token invalide ou expiré."));
    }
}