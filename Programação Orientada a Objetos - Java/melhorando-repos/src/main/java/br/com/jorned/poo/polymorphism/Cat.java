package br.com.jorned.poo.polymorphism;

public record Cat(String name) implements Animal {
    @Override
    public String makeSound() {
        return "Miau!";
    }

    public String scratchFurniture() {
        return name + " arranhou o arranhador";
    }
}
