package com.vortex.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import org.springframework.stereotype.Service;

/**
 * Cifrado de contraseñas sin librerias extra (solo clases de Java):
 *  - una sal aleatoria de 16 bytes por usuario (SecureRandom)
 *  - hash = SHA-256(sal + contraseña) (MessageDigest)
 * En la base de datos solo quedan la sal y el hash, nunca la contraseña.
 */
@Service
public class PasswordService {

    private final SecureRandom random = new SecureRandom();

    public String nuevaSal() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public String hash(String password, String sal) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] resultado = digest.digest((sal + password).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resultado);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    /** Compara en tiempo constante para no dar pistas por el tiempo de respuesta. */
    public boolean coincide(String password, String sal, String hashGuardado) {
        byte[] a = hash(password, sal).getBytes(StandardCharsets.UTF_8);
        byte[] b = hashGuardado.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(a, b);
    }

    /** Politica: minimo 8 caracteres, al menos una letra y un numero. */
    public static boolean cumplePolitica(String password) {
        return password != null && password.length() >= 8
                && password.chars().anyMatch(Character::isLetter)
                && password.chars().anyMatch(Character::isDigit);
    }
}
