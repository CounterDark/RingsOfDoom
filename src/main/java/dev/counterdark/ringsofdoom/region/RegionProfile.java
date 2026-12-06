package dev.counterdark.ringsofdoom.region;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A region's rolled profile (DESIGN §3.2). Computed lazily from the region seed and cached by {@link Regions}.
 *
 * @param levelMult        multiplies k · m_dim · D in the level formula
 * @param offsetMin        lowest level offset a spawn here can get
 * @param offsetMax        highest level offset a spawn here can get
 * @param elementWeights   element id → rolled weight (used from M5)
 * @param dominantElement  the boosted element that names the region, or null
 * @param archetypeWeights archetype id → rolled weight (used from M4)
 * @param name             e.g. "Ashen Forest"
 * @param groupName        e.g. "Forest"
 */
public record RegionProfile(RegionKey key, double levelMult, int offsetMin, int offsetMax,
                            Map<Identifier, Double> elementWeights, @Nullable Identifier dominantElement,
                            Map<Identifier, Double> archetypeWeights, Component name, Component groupName) {}
