package org.example;

import java.sql.SQLException;

public interface PokemonRepository {
    // Cerca il Pokémon. "throws SQLException" indica che un errore del database
    // può essere segnalato a chi chiama questo metodo.
    Pokemon findByNameOrId(String pokemonNameOrId) throws SQLException;

    // Salva il Pokémon. Anche questa operazione può segnalare un errore del database.
    void save(Pokemon pokemon) throws SQLException;
}
