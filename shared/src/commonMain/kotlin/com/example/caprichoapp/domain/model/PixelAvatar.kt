package com.example.caprichoapp.domain.model

/** Personajes pixel para el avatar del perfil ('X' = color elegido, 'o' = detalles oscuros). */
enum class AvatarCharacter(val label: String, val rows: List<String>) {
    Cat(
        "Gato",
        listOf(
            "X........X",
            "XX......XX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XXoXXXXoXX",
            "XXoXXXXoXX",
            "XXXXXXXXXX",
            "XXXXooXXXX",
            ".XXXXXXXX.",
            "..XXXXXX..",
        ),
    ),
    Robot(
        "Robot",
        listOf(
            "....XX....",
            "....XX....",
            "XXXXXXXXXX",
            "XXooXXooXX",
            "XXooXXooXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XXooooooXX",
            "XXXXXXXXXX",
            ".XX....XX.",
        ),
    ),
    Ghost(
        "Fantasma",
        listOf(
            "...XXXX...",
            ".XXXXXXXX.",
            "XXXXXXXXXX",
            "XXooXXooXX",
            "XXooXXooXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "X.XX..XX.X",
        ),
    ),
    Alien(
        "Alien",
        listOf(
            ".X......X.",
            "..X....X..",
            "..XXXXXX..",
            ".XXXXXXXX.",
            "XXoXXXXoXX",
            "XXooXXooXX",
            "XXXXXXXXXX",
            ".XXXooXXX.",
            "..XXXXXX..",
            "...X..X...",
        ),
    ),
    Frog(
        "Rana",
        listOf(
            ".XXX..XXX.",
            "XXoX..XoXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "XooooooooX",
            "XXXXXXXXXX",
            ".XXXXXXXX.",
            "XX.XXXX.XX",
            "XX......XX",
        ),
    ),
    Mushroom(
        "Hongo",
        listOf(
            "...XXXX...",
            ".XXooXXXX.",
            "XXooXXXooX",
            "XXXXXXXXXX",
            "XXXXXXXXXX",
            "...XXXX...",
            "..XoXXoX..",
            "..XXXXXX..",
            "..XXXXXX..",
            "...XXXX...",
        ),
    ),
}

/** Colores del avatar (ARGB): todos se leen bien sobre las tarjetas claras y oscuras. */
enum class AvatarColor(val label: String, val argb: Long) {
    Lime("Lima", 0xFFC8F25F),
    Pink("Rosa", 0xFFFF9BB5),
    Sky("Celeste", 0xFF5CC8F2),
    Amber("Ámbar", 0xFFFBBF24),
    Violet("Violeta", 0xFFA78BFA),
    Snow("Blanco", 0xFFE8EDE4),
}

/** Avatar del perfil: un personaje y un color. Se guarda como "Cat:Lime". */
data class PixelAvatar(val character: AvatarCharacter, val color: AvatarColor) {
    val key: String get() = "${character.name}:${color.name}"

    companion object {
        val Default = PixelAvatar(AvatarCharacter.Cat, AvatarColor.Lime)

        /** Lee la clave guardada; si falta o es de una versión vieja, vuelve al avatar por defecto. */
        fun fromKey(key: String?): PixelAvatar {
            val parts = key?.split(":") ?: return Default
            val character = AvatarCharacter.entries.firstOrNull { it.name == parts.getOrNull(0) } ?: return Default
            val color = AvatarColor.entries.firstOrNull { it.name == parts.getOrNull(1) } ?: return Default
            return PixelAvatar(character, color)
        }
    }
}
