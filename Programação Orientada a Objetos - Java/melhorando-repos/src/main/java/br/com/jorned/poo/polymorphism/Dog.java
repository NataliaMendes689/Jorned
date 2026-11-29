package br.com.jorned.poo.polymorphism;

public record Dog(String name) implements Animal {
    @Override
    public String makeSound() {
        return "Au au!";
    }

    public String wagTail() {
        return name + " abanou o rabo";
    }
}
