package br.com.jorned.poo.polymorphism;

public sealed interface Animal permits Dog, Cat {
    String name();

    String makeSound();
}
