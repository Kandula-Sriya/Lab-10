package com.internlink.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Generic Create / Read / Update / Delete contract. The caller supplies the connection so that several
 * DAO calls can share one transaction.
 */
public interface CrudDao<T> {

    T insert(Connection c, T entity) throws SQLException;

    Optional<T> findById(Connection c, long id) throws SQLException;

    void update(Connection c, T entity) throws SQLException;

    boolean delete(Connection c, long id) throws SQLException;
}
