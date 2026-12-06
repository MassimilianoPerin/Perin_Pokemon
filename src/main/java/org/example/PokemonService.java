package org.example;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;

public class PokemonService {
    private final PokemonRepository pokemonRepository;
    private final PokemonApiClient pokemonApiClient;

    // Salva gli strumenti che servono al servizio:
    // uno per il database e uno per chiedere i dati a PokéAPI.
    public PokemonService(PokemonRepository repository, PokemonApiClient apiClient) {
        this.pokemonRepository = repository;
        this.pokemonApiClient = apiClient;
    }

    // Cerca prima nel database. Se non trova il Pokémon, lo chiede a PokéAPI e lo salva.
    // "throws IOException, SQLException" significa che eventuali errori di rete
    // o del database vengono segnalati a chi usa questo metodo.
    public Pokemon findPokemon(String pokemonNameOrId) throws IOException, SQLException {
        String normalizedPokemonNameOrId = normalizePokemonNameOrId(pokemonNameOrId);

        Pokemon cachedPokemon = pokemonRepository.findByNameOrId(normalizedPokemonNameOrId);
        if (cachedPokemon != null) {
            return cachedPokemon;
        }

        try {
            Pokemon pokemon = pokemonApiClient.fetchPokemon(normalizedPokemonNameOrId);
            pokemonRepository.save(pokemon);
            return pokemon;
        } catch (InterruptedException errore) {
            // La richiesta è stata interrotta: segnala il problema come errore di rete.
            Thread.currentThread().interrupt();
            throw new IOException("La richiesta a PokéAPI è stata interrotta.", errore);
        }
    }

    // Sistema il testo inserito prima di usarlo nella ricerca.
    private String normalizePokemonNameOrId(String pokemonNameOrId) {
        if (pokemonNameOrId == null || pokemonNameOrId.isBlank()) {
            // "throw" interrompe la ricerca e segnala che l'utente non ha inserito un valore.
            throw new IllegalArgumentException("Inserisci un nome o un ID.");
        }

        // Toglie gli spazi esterni e rende il testo minuscolo.
        String normalizedPokemonNameOrId = pokemonNameOrId.trim().toLowerCase(Locale.ROOT);
        if (normalizedPokemonNameOrId.matches("\\d+")) {
            // Se contiene solo cifre, è un ID: lo restituisce senza modificarlo.
            return normalizedPokemonNameOrId;
        } else {
            // Nei nomi composti PokéAPI usa il trattino al posto dello spazio.
            return normalizedPokemonNameOrId.replace(' ', '-');
        }
    }
}
