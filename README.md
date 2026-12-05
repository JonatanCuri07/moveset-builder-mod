# Moveset Builder para Cobblemon

Encuentra un conjunto de movimientos para tu Pokémon y equípalo desde su resumen. **Movesets** añade tarjetas de **Ataque**, **Defensa**, **Apoyo** y **Captura**, con hasta cuatro movimientos por rol.

![Movesets de Charmander en modo Por nivel. Lanzallamas está listo para equipar, Dragoaliento y Cuchillada están activos y Envite Ígneo se puede consultar.](docs/images/movesets.png)

## Cómo usarlo

1. Abre el resumen de un Pokémon de tu equipo y pulsa la quinta pestaña, **Movesets**.
2. Elige **Recomendados** para incluir movimientos por nivel, MT, evolución, huevo, tutor y los que tu Pokémon ya conoce. Elige **Por nivel** para consultar solo los que aprende al subir de nivel en su forma actual, incluidos los niveles futuros.
3. Recorre las tarjetas con la rueda o la barra lateral. Pasa el cursor sobre un movimiento para ver su descripción, tipo y método de aprendizaje cuando esté disponible.
4. Pasa el cursor sobre **Aplicar conocidos** para ver qué movimientos se equiparán y cuáles pasarán a la reserva. Pulsa el botón en la tarjeta que quieras usar.

![Flujo en Minecraft. Abre Movesets, cambia a Por nivel, consulta Envite Ígneo, recorre las tarjetas y aplica Lanzallamas.](docs/images/movesets-flujo.gif)

| Estado | Qué significa |
| --- | --- |
| **Activo** | El movimiento ya está equipado. |
| **Listo** | El Pokémon lo conoce y puede equiparlo. |
| **Info** | El Pokémon aún debe aprenderlo. La tarjeta muestra el movimiento como referencia. |

## Cómo se recomiendan los sets

La primera tarjeta propone un rol que encaja con el Pokémon. Las opciones marcadas como **Poco habitual** siguen disponibles para consultar y equipar.

| Rol | Qué prioriza |
| --- | --- |
| **Ataque** | Daño fiable, afinidad de tipo, cobertura y mejoras de combate. |
| **Defensa** | Recuperación, protección y movimientos que debilitan al rival. |
| **Apoyo** | Ayuda al equipo, efectos de campo y control de estado. |
| **Captura** | Movimientos que dejan 1 PS, recortan PS, duermen o paralizan. |

El mod usa estrategias específicas para algunas especies y estima los roles del resto a partir de sus estadísticas base, su habilidad y sus movimientos. Las propuestas se ajustan a los movimientos disponibles en Cobblemon. [Charmander](https://www.smogon.com/dex/sv/pokemon/charmander/) · [Charizard](https://www.smogon.com/dex/sv/pokemon/charizard/) · [Maushold](https://www.smogon.com/dex/sv/pokemon/maushold/) · [Blissey](https://www.smogon.com/dex/sv/pokemon/blissey/) · [Amoonguss](https://www.smogon.com/forums/threads/amoonguss.3760248/) · [Garchomp](https://www.smogon.com/dex/sv/pokemon/garchomp/) · [Corviknight](https://www.smogon.com/dex/sv/pokemon/corviknight/) · [Breloom](https://www.smogon.com/dex/sv/pokemon/breloom/monotype/)

## Instalación

- Minecraft Java **1.21.1** y Java **21**
- Fabric Loader **0.17.2** o posterior y una versión compatible de Fabric API **0.116.6** o posterior
- Cobblemon **1.8.4**

Coloca el JAR en la carpeta `mods`. En multijugador, instala la misma versión en el cliente y el servidor para equipar movimientos. Puedes usar el mod junto a Trailphone.

## Compilar

Con Java 21, ejecuta `.\gradlew.bat build` en PowerShell o `./gradlew build` en Linux o macOS. Encontrarás el JAR en `build/libs`.
