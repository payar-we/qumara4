package com.qumara.mod.entity;

/** Entidades que el renderizador puede animar. */
public interface Animated {
    default String animName() { return ""; }
    default float animSeconds(float partialTick) { return 0f; }
}
