# Moveset Builder para Cobblemon

Abre el resumen de un Pokémon de tu equipo y pulsa la quinta pestaña, **Movesets**. Las tarjetas de **Ataque**, **Defensa**, **Apoyo** y **Captura** muestran hasta cuatro movimientos de la forma actual en una cuadrícula de dos por dos. Usa la rueda del ratón o arrastra la barra lateral para recorrerlas. Puedes cambiar de Pokémon en el panel **Equipo**.

- **Recomendados** combina los movimientos de nivel, MT, evolución, huevo, tutor y los que el Pokémon ya conoce.
- **Por nivel** usa únicamente el learnset por nivel de la forma actual. Incluye niveles futuros y muestra el nivel de aprendizaje al pasar el cursor.

Arriba aparece el rol principal de la especie. Las tarjetas de roles poco habituales llevan un aviso y sus movimientos siguen disponibles. Hay estrategias específicas para especies como Charmander, Maushold, Blissey y Amoonguss. Para el resto, el mod estima qué roles encajan según sus estadísticas base, su habilidad y sus movimientos. Las propuestas se ajustan al learnset cargado en Cobblemon.

| Objetivo | Qué prioriza |
| --- | --- |
| Ataque | Daño fiable, afinidad de tipo, cobertura y mejoras de combate. |
| Defensa | Recuperación, protección y movimientos que reducen la amenaza rival. |
| Apoyo | Ayuda al equipo, efectos de campo y control de estado. |
| Captura | Movimientos que dejan 1 PS, recortan PS, duermen o paralizan. |

**Activo** significa que el movimiento está equipado. **Listo** significa que Cobblemon ya lo guarda para ese Pokémon. **Info** indica que aún debe aprenderlo. Pasa el cursor por un movimiento para consultar su descripción y, cuando esté disponible, el método de aprendizaje.

**Aplicar conocidos** equipa los movimientos que aparecen como **Listo** en esa tarjeta. Pasa el cursor por el botón para ver qué movimientos entrarán y cuáles se guardarán en la reserva. Los movimientos marcados como **Info** se quedan como referencia.

## Instalar

Coloca el JAR en la carpeta `mods` con Minecraft Java 1.21.1, Java 21, Fabric Loader 0.17.2 o posterior, Fabric API 0.116.6 o posterior compatible y Cobblemon 1.8.4. Para equipar movimientos en multijugador, actualiza el mod a la misma versión en el cliente y el servidor. Puedes usarlo junto a Trailphone.

Las estrategias específicas se basan en guías competitivas y están adaptadas a los movimientos disponibles en Cobblemon. [Charmander](https://www.smogon.com/dex/sv/pokemon/charmander/) · [Charizard](https://www.smogon.com/dex/sv/pokemon/charizard/) · [Maushold](https://www.smogon.com/dex/sv/pokemon/maushold/) · [Blissey](https://www.smogon.com/dex/sv/pokemon/blissey/) · [Amoonguss](https://www.smogon.com/forums/threads/amoonguss.3760248/) · [Garchomp](https://www.smogon.com/dex/sv/pokemon/garchomp/) · [Corviknight](https://www.smogon.com/dex/sv/pokemon/corviknight/) · [Breloom](https://www.smogon.com/dex/sv/pokemon/breloom/monotype/)

## Compilar

Con Java 21, ejecuta `.\gradlew.bat build` en PowerShell o `./gradlew build` en Linux o macOS. El JAR se genera en `build/libs`.
