package org.example;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Scanner;


public class Main {

    private Main() {
    }

    public static void main(String[] programArguments) throws SQLException {
        // indica il file SQLite da usare; altrimenti il file
        // pokemon.db viene creato nella directory da cui viene avviato il programma.
        Path databasePath;
        if (programArguments.length > 0) {
            databasePath = Path.of(programArguments[0]);
        } else {
            databasePath = Path.of("pokemon.db");
        }

        // Crea un oggetto SQLitePokemonRepository, passando il percorso del database
        // al suo costruttore. Lo assegna a una variabile dichiarata con il tipo
        // PokemonRepository, cioè l'interfaccia comune a tutti i repository.
        PokemonRepository pokemonRepository = new SQLitePokemonRepository(databasePath);

        // Crea un oggetto PokemonService e gli passa le dipendenze di cui ha bisogno:
        // il repository per leggere e salvare i dati e un nuovo client per chiamare PokéAPI.
        PokemonService pokemonService = new PokemonService(pokemonRepository, new PokemonApiClient());

        System.out.println("Ricerca Pokémon per nome o ID. Digita 'esci' per terminare.");
        // try-with-resources chiude automaticamente Scanner quando si esce dal ciclo.
        try (Scanner inputScanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("> ");
                // Termina anche se l'input standard viene chiuso senza digitare "esci".
                if (!inputScanner.hasNextLine()) {
                    break;
                }

                String pokemonNameOrId = inputScanner.nextLine().trim();
                // Il comando di uscita non distingue tra maiuscole e minuscole.
                if (pokemonNameOrId.equalsIgnoreCase("esci")) {
                    break;
                }
                // Ignora le righe vuote senza invocare servizio, database o API.
                if (pokemonNameOrId.isEmpty()) {
                    continue;
                }

                try {
                    // findPokemon cerca prima nel database e usa PokéAPI solo in caso di cache miss.
                    Pokemon pokemon = pokemonService.findPokemon(pokemonNameOrId);
                    System.out.println(pokemon);
                // IOException: problema di rete o Pokémon non trovato su PokéAPI.
                // SQLException: problema durante la lettura o il salvataggio nel database.
                // IllegalArgumentException: input non valido.
                } catch (IOException | SQLException | IllegalArgumentException errore) {
                    // Mostra il motivo dell'errore e permette di effettuare un'altra ricerca.
                    System.out.println("Errore: " + errore.getMessage());
                }
            }
        }
    }
}
