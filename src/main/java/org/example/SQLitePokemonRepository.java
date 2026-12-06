package org.example;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;


public class SQLitePokemonRepository implements PokemonRepository {
    private final String jdbcUrl;

    // Prepara il collegamento al file del database e crea la tabella se manca.
    // "throws SQLException" indica che un errore del database viene segnalato a chi chiama il costruttore.
    public SQLitePokemonRepository(Path databasePath) throws SQLException {
        this.jdbcUrl = "jdbc:sqlite:" + databasePath.toAbsolutePath();
        initializeDatabase();
    }

    @Override
    // Cerca il Pokémon nel database usando il nome oppure l'ID.
    // "throws SQLException" indica che un errore durante la ricerca viene segnalato al chiamante.
    public Pokemon findByNameOrId(String pokemonNameOrId) throws SQLException {
        // Controlla se l'utente ha scritto solo numeri: in quel caso cerca per ID.
        boolean searchingById = pokemonNameOrId.matches("\\d+");

        // La query è il comando che SQLite esegue.
        // SELECT indica quali colonne leggere; FROM indica la tabella; WHERE stabilisce cosa cercare.
        // Il punto interrogativo sarà sostituito più sotto con l'ID o il nome inserito.
        String sqlQuery;
        if (searchingById) {
            // Cerca nella tabella pokemon la riga con l'ID richiesto.
            sqlQuery = "SELECT id, name, type1, type2 FROM pokemon WHERE id = ?";
        } else {
            // Cerca la riga con il nome richiesto; NOCASE ignora maiuscole e minuscole.
            sqlQuery = "SELECT id, name, type1, type2 FROM pokemon WHERE name = ? COLLATE NOCASE";
        }

        // Apre il database e prepara la ricerca. Le risorse vengono chiuse automaticamente.
        try (Connection connection = openConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sqlQuery)) {
            if (searchingById) {
                // Inserisce l'ID nella query.
                preparedStatement.setInt(1, Integer.parseInt(pokemonNameOrId));
            } else {
                // Inserisce il nome nella query.
                preparedStatement.setString(1, pokemonNameOrId);
            }
            try (ResultSet resultSet = preparedStatement.executeQuery()) {
                if (!resultSet.next()) {
                    // Nessun Pokémon trovato.
                    return null;
                }
                // Crea un oggetto Pokemon con i dati letti dalla riga del database.
                return new Pokemon(
                        resultSet.getInt("id"),
                        resultSet.getString("name"),
                        resultSet.getString("type1"),
                        resultSet.getString("type2"));
            }
        }
    }

    @Override
    // Salva il Pokémon nel database. "throws SQLException" segnala eventuali errori di scrittura.
    public void save(Pokemon pokemon) throws SQLException {
        // Aggiunge il Pokémon; se il suo ID esiste già, aggiorna i dati salvati.
        String sqlQuery = """
                INSERT INTO pokemon (id, name, type1, type2) VALUES (?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    name = excluded.name,
                    type1 = excluded.type1,
                    type2 = excluded.type2
                """;
        try (Connection connection = openConnection();
             PreparedStatement preparedStatement = connection.prepareStatement(sqlQuery)) {
            // Inserisce nella query ID, nome e tipi del Pokémon.
            preparedStatement.setInt(1, pokemon.id());
            preparedStatement.setString(2, pokemon.name());
            preparedStatement.setString(3, pokemon.type1());
            preparedStatement.setString(4, pokemon.type2());
            preparedStatement.executeUpdate();
        }
    }

    private void initializeDatabase() throws SQLException {
        try (Connection connection = openConnection();
             Statement statement = connection.createStatement()) {
            // Crea la tabella solo se non esiste già. Il secondo tipo può mancare.
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS pokemon (
                        id INTEGER PRIMARY KEY,
                        name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                        type1 TEXT NOT NULL,
                        type2 TEXT
                    )
                    """);
        }
    }

    private Connection openConnection() throws SQLException {
        // Apre il file SQLite.
        return DriverManager.getConnection(jdbcUrl);
    }
}
