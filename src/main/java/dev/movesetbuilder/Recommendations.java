package dev.movesetbuilder;

import com.cobblemon.mod.common.api.moves.BenchedMove;
import com.cobblemon.mod.common.api.moves.Move;
import com.cobblemon.mod.common.api.moves.MoveSet;
import com.cobblemon.mod.common.api.moves.MoveTemplate;
import com.cobblemon.mod.common.api.moves.categories.DamageCategories;
import com.cobblemon.mod.common.api.pokemon.moves.Learnset;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.types.ElementalType;
import com.cobblemon.mod.common.pokemon.Pokemon;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class Recommendations {
    public enum Role {
        ATTACK, DEFENSE, SUPPORT, CAPTURE;

        public String key() {
            return "moveset_builder.role." + name().toLowerCase(Locale.ROOT);
        }
    }

    private enum Effect {
        SAFE_HIT("falseswipe holdback"),
        HALF_HP("superfang naturesmadness ruination"),
        SLEEP("spore sleeppowder hypnosis lovelykiss sing grasswhistle darkvoid yawn"),
        PARALYSIS("thunderwave stunspore glare nuzzle"),
        RECOVERY("recover roost softboiled slackoff milkdrink shoreup synthesis moonlight morningsun strengthsap healorder rest"),
        GUARD("protect detect kingsshield spikyshield banefulbunker silktrap obstruct burningbulwark wideguard quickguard"),
        WEAKEN("willowisp charm featherdance babydolleyes scaryface thunderwave nuzzle snarl partingshot reflect lightscreen auroraveil"),
        TEAM("tailwind helpinghand followme ragepowder healpulse lifedew coaching decorate afteryou"),
        FIELD("stealthrock spikes toxicspikes stickyweb rapidspin defog mortalspin courtchange"),
        BOOST("swordsdance nastyplot calmmind dragondance quiverdance bulkup agility coil growth victorydance tidyup shellsmash bellydrum workup");

        private final Set<String> moves;

        Effect(String moves) {
            this.moves = Set.of(moves.split(" "));
        }
    }

    public record Change(MoveTemplate outgoing, MoveTemplate incoming) {}

    private Recommendations() {}

    public static Set<MoveTemplate> benched(Pokemon pokemon) {
        Set<MoveTemplate> result = new HashSet<>();
        for (BenchedMove move : pokemon.getBenchedMoves()) {
            result.add(move.getMoveTemplate());
        }
        return result;
    }

    public static List<MoveTemplate> recommend(Pokemon pokemon, Role role) {
        Set<MoveTemplate> pool = new HashSet<>(pokemon.getForm().getMoves().getAllLegalMoves());
        pool.addAll(benched(pokemon));
        pool.addAll(pokemon.getMoveSet().getMoveTemplates());
        List<MoveTemplate> picks = new ArrayList<>();
        Set<ElementalType> attackTypes = new HashSet<>();

        switch (role) {
            case ATTACK -> {
                pickAttack(pokemon, pool, picks, attackTypes, pokemon.getPrimaryType(), true);
                if (pokemon.getSecondaryType() != null) {
                    pickAttack(pokemon, pool, picks, attackTypes, pokemon.getSecondaryType(), true);
                }
                pickAttack(pokemon, pool, picks, attackTypes, null, true);
                pickEffect(pool, picks, Effect.BOOST);
            }
            case DEFENSE -> {
                pickEffect(pool, picks, Effect.RECOVERY);
                pickEffect(pool, picks, Effect.GUARD);
                if (!pickEffect(pool, picks, Effect.WEAKEN)) pickEffect(pool, picks, Effect.PARALYSIS);
            }
            case SUPPORT -> {
                pickEffect(pool, picks, Effect.TEAM);
                pickEffect(pool, picks, Effect.FIELD);
                if (!pickEffect(pool, picks, Effect.PARALYSIS)) pickEffect(pool, picks, Effect.WEAKEN);
            }
            case CAPTURE -> {
                if (!pickEffect(pool, picks, Effect.SAFE_HIT)) pickEffect(pool, picks, Effect.HALF_HP);
                pickEffect(pool, picks, Effect.SLEEP);
                pickEffect(pool, picks, Effect.PARALYSIS);
                if (!picks.isEmpty()) {
                    if (!pickEffect(pool, picks, Effect.RECOVERY)) pickEffect(pool, picks, Effect.GUARD);
                }
                return List.copyOf(picks);
            }
        }

        while (picks.size() < MoveSet.MOVE_COUNT && pickAttack(pokemon, pool, picks, attackTypes, null, true)) {
            // Prefer coverage before permitting another attack from a type in the set.
        }
        while (picks.size() < MoveSet.MOVE_COUNT && pickAttack(pokemon, pool, picks, attackTypes, null, false)) {
            // A small learnset may only offer attacks of one type.
        }
        if (picks.isEmpty()) {
            pool.stream().sorted(Comparator.comparing(MoveTemplate::getName)).limit(MoveSet.MOVE_COUNT)
                    .forEach(picks::add);
        }
        return List.copyOf(picks);
    }

    private static boolean pickEffect(Set<MoveTemplate> pool, List<MoveTemplate> picks, Effect effect) {
        MoveTemplate best = pool.stream().filter(move -> effect.moves.contains(move.getName()))
                .max(Comparator.comparingDouble(Recommendations::accuracy)
                        .thenComparingInt(MoveTemplate::getPp).thenComparing(MoveTemplate::getName)).orElse(null);
        if (best == null || picks.size() == MoveSet.MOVE_COUNT) return false;
        picks.add(best);
        pool.remove(best);
        return true;
    }

    private static boolean pickAttack(Pokemon pokemon, Set<MoveTemplate> pool, List<MoveTemplate> picks,
                                      Set<ElementalType> attackTypes, ElementalType type, boolean diverse) {
        MoveTemplate best = pool.stream()
                .filter(move -> move.getDamageCategory() != DamageCategories.INSTANCE.getSTATUS())
                .filter(move -> move.getPower() > 0)
                .filter(move -> type == null || move.getElementalType().equals(type))
                .filter(move -> !diverse || !attackTypes.contains(move.getElementalType()))
                .max(Comparator.comparingDouble((MoveTemplate move) -> damage(pokemon, move))
                        .thenComparing(MoveTemplate::getName)).orElse(null);
        if (best == null || picks.size() == MoveSet.MOVE_COUNT) return false;
        picks.add(best);
        attackTypes.add(best.getElementalType());
        pool.remove(best);
        return true;
    }

    private static double accuracy(MoveTemplate move) {
        return move.getAccuracy() > 0 ? Math.min(move.getAccuracy(), 100) : 100;
    }

    private static double damage(Pokemon pokemon, MoveTemplate move) {
        Stats stat = move.getDamageCategory() == DamageCategories.INSTANCE.getPHYSICAL()
                ? Stats.ATTACK : Stats.SPECIAL_ATTACK;
        boolean sameType = move.getElementalType().equals(pokemon.getPrimaryType())
                || move.getElementalType().equals(pokemon.getSecondaryType());
        double powerPerHit = move.getPower();
        if (powerPerHit <= 60 && pokemon.getAbility().getName().equals("technician")) powerPerHit *= 1.5;
        double successfulHits = accuracy(move) / 100;
        successfulHits *= switch (move.getName()) {
            // Each successive hit of Population Bomb needs its own accuracy roll.
            case "populationbomb" -> successfulHits == 1 ? 10
                    : (1 - Math.pow(successfulHits, 10)) / (1 - successfulHits);
            case "doublehit", "dualchop", "dualwingbeat", "twineedle", "doubleironbash" -> 2;
            case "bulletseed", "iciclespear", "rockblast", "pinmissile", "tailslap", "armthrust" ->
                    pokemon.getAbility().getName().equals("skilllink") ? 5 : 3;
            case "gigaimpact", "hyperbeam", "blastburn", "hydrocannon", "frenzyplant", "rockwrecker",
                 "roaroftime", "meteorassault", "eternabeam", "prismaticlaser" -> 0.5;
            default -> 1;
        };
        return powerPerHit * successfulHits * pokemon.getStat(stat) * (sameType ? 1.5 : 1);
    }

    public static List<Change> plan(Pokemon pokemon, Role role) {
        return plan(pokemon, recommend(pokemon, role));
    }

    public static List<Change> plan(Pokemon pokemon, List<MoveTemplate> recommendations) {
        Set<MoveTemplate> benched = benched(pokemon);
        List<MoveTemplate> active = pokemon.getMoveSet().getMoveTemplates();
        List<MoveTemplate> replace = active.stream().filter(move -> !recommendations.contains(move)).toList();
        int openSlots = MoveSet.MOVE_COUNT - active.size();
        int replacement = 0;
        List<Change> changes = new ArrayList<>();
        for (MoveTemplate move : recommendations) {
            if (active.contains(move) || !benched.contains(move)) continue;
            if (openSlots > 0) {
                changes.add(new Change(null, move));
                openSlots--;
            } else {
                changes.add(new Change(replace.get(replacement++), move));
            }
        }
        return changes;
    }

    public static Component source(Pokemon pokemon, MoveTemplate move) {
        Learnset learnset = pokemon.getForm().getMoves();
        int level = learnset.getLevelUpMoves().entrySet().stream()
                .filter(entry -> entry.getValue().contains(move)).mapToInt(Map.Entry::getKey)
                .min().orElse(-1);
        if (level >= 0) return Component.translatable("moveset_builder.source.level", level);
        if (learnset.getEvolutionMoves().contains(move)) return Component.translatable("moveset_builder.source.evolution");
        if (learnset.getTmMoves().contains(move)) return Component.translatable("moveset_builder.source.tm");
        if (learnset.getEggMoves().contains(move)) return Component.translatable("moveset_builder.source.egg");
        if (learnset.getTutorMoves().contains(move)) return Component.translatable("moveset_builder.source.tutor");
        return Component.translatable("moveset_builder.source.other");
    }
}
