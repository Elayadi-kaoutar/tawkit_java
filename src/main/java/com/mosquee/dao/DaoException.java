package com.mosquee.dao;

/**
 * Exception technique levant une erreur d'acces aux donnees JDBC sans polluer les signatures.
 */
public class DaoException extends RuntimeException {

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
