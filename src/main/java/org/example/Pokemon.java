package org.example;


public record Pokemon(int id, String name, String type1, String type2) {
    @Override
    public String toString() {
        // Omette il tipo 2 se assente, così l'output non mostra "tipo 2: null".
        String result = "ID: " + id
                + ", nome: " + name
                + ", tipo 1: " + type1;

        if (type2 != null) {
            result += ", tipo 2: " + type2;
        }

        return result;
    }
}
