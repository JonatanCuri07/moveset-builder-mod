package dev.movesetbuilder;

import com.cobblemon.mod.common.pokemon.Pokemon;
import dev.movesetbuilder.Recommendations.Role;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

import static dev.movesetbuilder.Recommendations.Role.*;

final class SpeciesStrategies {
    // Ordered alternatives for each slot, adapted to Cobblemon's learnsets.
    private static final Map<String, Map<Role, List<String>>> STRATEGIES = Map.of(
            "charmander", Map.of(ATTACK, List.of("flamethrower fireblast ember", "dragonpulse dragonbreath",
                    "scorchingsands ancientpower", "flamecharge willowisp")),
            "charizard", Map.of(ATTACK, List.of("flamethrower heatwave fireblast", "hurricane airslash",
                    "scorchingsands focusblast dragonpulse", "willowisp roost")),
            "maushold", Map.of(ATTACK, List.of("populationbomb doublehit", "tidyup", "bite bulletseed", "encore lowkick"),
                    SUPPORT, List.of("followme", "helpinghand", "encore", "superfang")),
            "blissey", Map.of(DEFENSE, List.of("softboiled", "seismictoss", "thunderwave charm", "stealthrock healbell lightscreen"),
                    SUPPORT, List.of("healpulse lifedew", "helpinghand", "thunderwave lightscreen", "softboiled")),
            "amoonguss", Map.of(SUPPORT, List.of("spore", "ragepowder", "pollenpuff gigadrain", "protect clearsmog"),
                    DEFENSE, List.of("synthesis", "spore", "clearsmog", "gigadrain")),
            "garchomp", Map.of(ATTACK, List.of("earthquake bulldoze", "scaleshot dragonclaw",
                            "swordsdance", "firefang crunch"),
                    SUPPORT, List.of("stealthrock", "dragontail", "earthquake bulldoze", "rocktomb")),
            "corviknight", Map.of(DEFENSE, List.of("roost", "irondefense", "bodypress", "bravebird drillpeck"),
                    SUPPORT, List.of("defog", "uturn", "roost", "bravebird drillpeck")),
            "breloom", Map.of(ATTACK, List.of("spore", "machpunch", "bulletseed seedbomb", "swordsdance rocktomb"))
    );

    private SpeciesStrategies() {}

    static Map<Role, List<String>> forPokemon(Pokemon pokemon) {
        ResourceLocation species = pokemon.getSpecies().getResourceIdentifier();
        if (!species.getNamespace().equals("cobblemon")) return Map.of();
        if (pokemon.getForm() != pokemon.getSpecies().getStandardForm() && !species.getPath().equals("maushold")) {
            return Map.of();
        }
        return STRATEGIES.getOrDefault(species.getPath(), Map.of());
    }
}
