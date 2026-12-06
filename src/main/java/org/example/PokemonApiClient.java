package org.example;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

public class PokemonApiClient {
    private static final URI DEFAULT_BASE_URI = URI.create("https://pokeapi.co/api/v2/pokemon/");
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI baseUri;

    public PokemonApiClient() {
        this(HttpClient.newHttpClient(), new ObjectMapper(), DEFAULT_BASE_URI);
    }

    PokemonApiClient(HttpClient httpClient, ObjectMapper objectMapper, URI baseUri) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.baseUri = baseUri;
    }

    public Pokemon fetchPokemon(String pokemonNameOrId) throws IOException, InterruptedException {
        // Prepara l'indirizzo completo, per esempio .../pokemon/pikachu.
        String encodedPokemonNameOrId = URLEncoder.encode(pokemonNameOrId, StandardCharsets.UTF_8)
                .replace("+", "%20");
        URI pokemonUri = baseUri.resolve(encodedPokemonNameOrId);

        // Crea una richiesta GET: chiede a PokéAPI i dati del Pokémon in formato JSON.
        HttpRequest request = HttpRequest.newBuilder(pokemonUri)
                .header("Accept", "application/json")
                .GET()
                .build();

        // Invia la richiesta e legge la risposta del server come testo.
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            // Un codice diverso da 200 segnala che la richiesta non è riuscita.
            throw new IOException("PokéAPI ha restituito HTTP " + response.statusCode() + ".");
        }

        // Converte il testo JSON in una struttura navigabile e legge i campi principali.
        JsonNode root = objectMapper.readTree(response.body());
        JsonNode id = root.path("id");
        JsonNode name = root.path("name");
        JsonNode types = root.path("types");

        // Controlla che la risposta contenga un ID, un nome e almeno un tipo.
        if (!id.canConvertToInt() || !name.isTextual() || !types.isArray() || types.isEmpty()) {
            throw new IOException("La risposta di PokéAPI non contiene i dati Pokémon attesi.");
        }

        // Il primo elemento dell'array è il tipo principale.
        String type1 = types.get(0).path("type").path("name").asText(null);

        // Il secondo tipo esiste solo per i Pokémon che ne hanno due.
        String type2 = null;
        if (types.size() > 1) {
            type2 = types.get(1).path("type").path("name").asText(null);
        }

        // Verifica che il nome dei tipi sia presente prima di creare il Pokémon.
        if (type1 == null || type1.isBlank() || (types.size() > 1 && (type2 == null || type2.isBlank()))) {
            throw new IOException("La risposta di PokéAPI non contiene i tipi attesi.");
        }

        // Restituisce i dati estratti; il servizio si occuperà di salvarli nel database.
        return new Pokemon(id.asInt(), name.asText(), type1, type2);
    }
}
