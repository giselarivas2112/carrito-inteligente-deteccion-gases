package com.pdm0126.smartair.model

enum class Direction(val command: String, val label: String) {
    FORWARD("FORWARD", "Avanzando"),
    BACK("BACK", "Retrocediendo"),
    LEFT("LEFT", "Girando a la izquierda"),
    RIGHT("RIGHT", "Girando a la derecha")
}