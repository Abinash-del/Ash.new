package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.*

object GameCatalog {

    val speciesList: List<PokemonSpecies> = listOf(
        // -------- 8 Featured Reference-Matched 3D Pokémon --------
        PokemonSpecies(
            id = 25,
            name = "Pikachu",
            primaryType = PokemonType.ELECTRIC,
            role = BattleRole.SPEEDSTER,
            rarity = Rarity.COMMON,
            heightM = 0.4f,
            weightKg = 6.0f,
            ability = "Static",
            description = "Energetic lightning-cheek Pokémon that sprints across sunlit forest trails, cracking electric arcs from its bolt tail.",
            habitat = "Electric Island",
            baseHp = 112, baseAttack = 60, baseDefense = 44, baseSpeed = 96,
            primaryColor = Color(0xFFFACC15), accentColor = Color(0xFFEF4444),
            shinyPrimaryColor = Color(0xFFF59E0B), shinyAccentColor = Color(0xFFFF6D00),
            spriteRes = R.drawable.spr_pikachu,
            worldScale = 0.85f,
            behavior = Behavior.WANDER, duelMp = 3, duelPower = 60,
            moves = listOf(
                MoveDef("spark_jab", "Quick Bolt", PokemonType.ELECTRIC, 16, 0.35f, 140f, isSpecial = false),
                MoveDef("thunderbolt", "Thunderbolt", PokemonType.ELECTRIC, 34, 3.0f, 240f, StatusEffect.PARALYZE),
                MoveDef("volt_tackle", "Electro Ball", PokemonType.ELECTRIC, 30, 4.2f, 210f, StatusEffect.PARALYZE),
                MoveDef("storm_nova", "1000-Volt Nova", PokemonType.ELECTRIC, 68, 11.5f, 300f, StatusEffect.PARALYZE, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 133,
            name = "Eevee",
            primaryType = PokemonType.NORMAL,
            role = BattleRole.ALL_ROUNDER,
            rarity = Rarity.UNCOMMON,
            heightM = 0.3f,
            weightKg = 6.5f,
            ability = "Adaptability",
            description = "Velvet-collared woodland fox carrying rich evolutionary potential that adapts effortlessly to any trainer's journey.",
            habitat = "Grass, Water & Ice Island",
            baseHp = 118, baseAttack = 56, baseDefense = 52, baseSpeed = 68,
            primaryColor = Color(0xFFC28E5C), accentColor = Color(0xFFFEF3C7),
            shinyPrimaryColor = Color(0xFFE2E8F0), shinyAccentColor = Color(0xFFFFFFFF),
            spriteRes = R.drawable.spr_eevee,
            worldScale = 0.8f,
            evolveToId = 448, evolveLevel = 20, evolveMethod = "High Bond Training",
            behavior = Behavior.SHY, duelMp = 2, duelPower = 58,
            moves = listOf(
                MoveDef("swift_star", "Swift Star", PokemonType.NORMAL, 16, 0.4f, 160f, isSpecial = false),
                MoveDef("star_pulse", "Prism Dash", PokemonType.NORMAL, 28, 3.0f, 210f, StatusEffect.SHIELD),
                MoveDef("adapt_bite", "Crunch Leap", PokemonType.DARK, 27, 4.0f, 150f, StatusEffect.SLOW),
                MoveDef("harmony_burst", "Evo Harmony", PokemonType.NORMAL, 62, 11.0f, 270f, StatusEffect.SHIELD, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 181,
            name = "Ampharos",
            primaryType = PokemonType.ELECTRIC,
            role = BattleRole.ATTACKER,
            rarity = Rarity.RARE,
            heightM = 1.4f,
            weightKg = 61.5f,
            ability = "Static",
            description = "Radiant lighthouse Pokémon whose glowing crimson tail orb illuminates stormy seas and channels fierce thunder beams.",
            habitat = "Electric Island",
            baseHp = 152, baseAttack = 80, baseDefense = 68, baseSpeed = 62,
            primaryColor = Color(0xFFFDE047), accentColor = Color(0xFFEF4444),
            shinyPrimaryColor = Color(0xFFF472B6), shinyAccentColor = Color(0xFF60A5FA),
            spriteRes = R.drawable.spr_ampharos,
            worldScale = 1.15f,
            megaStoneId = "ampharosite", megaName = "Mega Ampharos",
            megaColor = Color(0xFFFEF08A), megaAccent = Color(0xFFF472B6),
            behavior = Behavior.WANDER, duelMp = 2, duelPower = 78,
            moves = listOf(
                MoveDef("charge_jab", "Signal Tap", PokemonType.ELECTRIC, 18, 0.42f, 150f, isSpecial = false),
                MoveDef("discharge", "Discharge", PokemonType.ELECTRIC, 38, 3.1f, 250f, StatusEffect.PARALYZE),
                MoveDef("dragon_pulse", "Beacon Pulse", PokemonType.DRAGON, 36, 4.2f, 240f, StatusEffect.SHIELD),
                MoveDef("thunder_flare", "Solar Beacon", PokemonType.ELECTRIC, 74, 12.0f, 320f, StatusEffect.PARALYZE, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 143,
            name = "Snorlax",
            primaryType = PokemonType.NORMAL,
            role = BattleRole.DEFENDER,
            rarity = Rarity.RARE,
            heightM = 2.1f,
            weightKg = 460.0f,
            ability = "Thick Fat",
            description = "Colossal peaceful giant that lounges in sunlit clearings before unleashing earth-shaking slams when roused.",
            habitat = "Grass, Water & Ice Island",
            baseHp = 215, baseAttack = 82, baseDefense = 78, baseSpeed = 35,
            primaryColor = Color(0xFF0E6C85), accentColor = Color(0xFFF5E6C8),
            shinyPrimaryColor = Color(0xFF1D4ED8), shinyAccentColor = Color(0xFFFEF3C7),
            spriteRes = R.drawable.spr_snorlax,
            worldScale = 1.48f,
            behavior = Behavior.SLEEP, duelMp = 1, duelPower = 90,
            moves = listOf(
                MoveDef("tackle_slam", "Heavy Slam", PokemonType.NORMAL, 22, 0.55f, 130f, isSpecial = false),
                MoveDef("body_slam", "Body Slam", PokemonType.NORMAL, 40, 3.4f, 185f, StatusEffect.SLOW),
                MoveDef("rest_guard", "Thick Guard", PokemonType.NORMAL, 20, 4.8f, 140f, StatusEffect.SHIELD),
                MoveDef("giga_impact", "Giga Impact", PokemonType.NORMAL, 84, 12.5f, 260f, StatusEffect.SLOW, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 248,
            name = "Tyranitar",
            primaryType = PokemonType.ROCK,
            secondaryType = PokemonType.DARK,
            role = BattleRole.DEFENDER,
            rarity = Rarity.VERY_RARE,
            heightM = 2.0f,
            weightKg = 202.0f,
            ability = "Sand Stream",
            description = "Armored mountain titan strong enough to shatter cliffside boulders and command raging storms across Dragon Island.",
            habitat = "Dragon, Fire & Shadow Ruins",
            baseHp = 186, baseAttack = 96, baseDefense = 88, baseSpeed = 61,
            primaryColor = Color(0xFF8DB074), accentColor = Color(0xFF3B82F6),
            shinyPrimaryColor = Color(0xFFA68B5B), shinyAccentColor = Color(0xFF7C3AED),
            spriteRes = R.drawable.spr_tyranitar,
            worldScale = 1.5f,
            megaStoneId = "tyranitarite", megaName = "Mega Tyranitar",
            megaColor = Color(0xFF5B7D48), megaAccent = Color(0xFFEF4444),
            behavior = Behavior.AGGRESSIVE, duelMp = 2, duelPower = 98,
            moves = listOf(
                MoveDef("rock_jaw", "Crunch Jaw", PokemonType.DARK, 22, 0.44f, 135f, isSpecial = false),
                MoveDef("stone_edge", "Stone Edge", PokemonType.ROCK, 42, 3.2f, 235f, StatusEffect.SLOW),
                MoveDef("dark_pulse", "Dark Pulse", PokemonType.DARK, 38, 4.0f, 250f, StatusEffect.SHIELD),
                MoveDef("sand_quake", "Titan Quake", PokemonType.GROUND, 86, 12.8f, 300f, StatusEffect.SLOW, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 448,
            name = "Lucario",
            primaryType = PokemonType.FIGHTING,
            secondaryType = PokemonType.STEEL,
            role = BattleRole.ALL_ROUNDER,
            rarity = Rarity.RARE,
            heightM = 1.2f,
            weightKg = 54.0f,
            ability = "Inner Focus",
            description = "Noble aura sentinel reading the life currents of every living creature. Strikes with blazing cobalt Aura Spheres.",
            habitat = "Dragon & Mega Island",
            baseHp = 148, baseAttack = 86, baseDefense = 66, baseSpeed = 92,
            primaryColor = Color(0xFF2563EB), accentColor = Color(0xFF1E293B),
            shinyPrimaryColor = Color(0xFFEAB308), shinyAccentColor = Color(0xFF1E3A8A),
            spriteRes = R.drawable.spr_lucario,
            worldScale = 1.15f,
            megaStoneId = "lucarionite", megaName = "Mega Lucario",
            megaColor = Color(0xFF1D4ED8), megaAccent = Color(0xFFEF4444),
            behavior = Behavior.AGGRESSIVE, duelMp = 3, duelPower = 84,
            moves = listOf(
                MoveDef("bullet_punch", "Bone Rush", PokemonType.FIGHTING, 21, 0.38f, 135f, isSpecial = false),
                MoveDef("aura_sphere", "Aura Sphere", PokemonType.FIGHTING, 40, 2.9f, 270f, StatusEffect.NONE),
                MoveDef("extreme_speed", "Extreme Dash", PokemonType.STEEL, 32, 4.2f, 220f, StatusEffect.SHIELD),
                MoveDef("aura_cannon", "Aura Storm", PokemonType.FIGHTING, 80, 12.0f, 310f, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 646,
            name = "Black Kyurem",
            primaryType = PokemonType.DRAGON,
            secondaryType = PokemonType.ICE,
            role = BattleRole.ATTACKER,
            rarity = Rarity.LEGENDARY,
            heightM = 3.3f,
            weightKg = 325.0f,
            ability = "Teravolt",
            description = "Overcharged legend fused with crackling jet-black lightning and frozen glacier armor. Commands Freeze Shock storms.",
            habitat = "Ice, Dragon & Mega Island",
            baseHp = 198, baseAttack = 114, baseDefense = 84, baseSpeed = 96,
            primaryColor = Color(0xFF27272A), accentColor = Color(0xFF7DD3FC),
            shinyPrimaryColor = Color(0xFF1E3A8A), shinyAccentColor = Color(0xFF2DD4BF),
            spriteRes = R.drawable.spr_kyurem_black,
            worldScale = 1.72f,
            behavior = Behavior.FLY, duelMp = 3, duelPower = 114,
            moves = listOf(
                MoveDef("dragon_claw_b", "Claw Rend", PokemonType.DRAGON, 26, 0.4f, 175f, isSpecial = false),
                MoveDef("fusion_bolt", "Fusion Bolt", PokemonType.ELECTRIC, 48, 3.0f, 290f, StatusEffect.PARALYZE),
                MoveDef("freeze_shock", "Freeze Shock", PokemonType.ICE, 46, 4.4f, 280f, StatusEffect.SLOW),
                MoveDef("overdrive_b", "Glacier Bolt", PokemonType.ICE, 98, 13.0f, 340f, StatusEffect.PARALYZE, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 647,
            name = "White Kyurem",
            primaryType = PokemonType.DRAGON,
            secondaryType = PokemonType.ICE,
            role = BattleRole.ATTACKER,
            rarity = Rarity.LEGENDARY,
            heightM = 3.6f,
            weightKg = 325.0f,
            ability = "Turboblaze",
            description = "Majestic luminous dragon burning with twin jets of frost and white-hot flare. Guards the summits of Ice Island.",
            habitat = "Ice, Dragon & Mega Island",
            baseHp = 198, baseAttack = 118, baseDefense = 80, baseSpeed = 98,
            primaryColor = Color(0xFFE2E8F0), accentColor = Color(0xFF67E8F9),
            shinyPrimaryColor = Color(0xFFF3E8FF), shinyAccentColor = Color(0xFFF472B6),
            spriteRes = R.drawable.spr_kyurem_white,
            worldScale = 1.75f,
            behavior = Behavior.FLY, duelMp = 3, duelPower = 116,
            moves = listOf(
                MoveDef("ice_fang_w", "Frost Fang", PokemonType.ICE, 26, 0.4f, 175f, isSpecial = false),
                MoveDef("fusion_flare", "Fusion Flare", PokemonType.FIRE, 48, 3.0f, 290f, StatusEffect.BURN),
                MoveDef("ice_burn", "Ice Burn", PokemonType.ICE, 46, 4.4f, 280f, StatusEffect.SLOW),
                MoveDef("overdrive_w", "Aurora Flare", PokemonType.FIRE, 100, 13.0f, 340f, StatusEffect.BURN, isUltimate = true)
            )
        ),

        // -------- Additional Habitat Species (Full Ecosystem Compatibility) --------
        PokemonSpecies(
            id = 1,
            name = "Bulbasaur",
            primaryType = PokemonType.GRASS,
            secondaryType = PokemonType.POISON,
            role = BattleRole.DEFENDER,
            rarity = Rarity.COMMON,
            heightM = 0.7f,
            weightKg = 6.9f,
            ability = "Overgrow",
            description = "A sun-soaked forest seed partner whose dorsal bulb absorbs golden light to heal allies.",
            habitat = "Grass Island",
            baseHp = 130, baseAttack = 49, baseDefense = 55, baseSpeed = 48,
            primaryColor = Color(0xFF47B39C), accentColor = Color(0xFF4ADE80),
            shinyPrimaryColor = Color(0xFF84CC16), shinyAccentColor = Color(0xFFFACC15),
            evolveToId = 2, evolveLevel = 16, evolveMethod = "Lv 16 / Leaf Resonance",
            megaStoneId = "venusaurite", megaName = "Mega Bulbasaur",
            megaColor = Color(0xFF10B981), megaAccent = Color(0xFFF472B6),
            behavior = Behavior.WANDER, duelMp = 2, duelPower = 55,
            moves = listOf(
                MoveDef("vine_lash", "Vine Lash", PokemonType.GRASS, 16, 0.45f, 150f, isSpecial = false),
                MoveDef("razor_leaf", "Razor Leaf", PokemonType.GRASS, 28, 3.0f, 220f, StatusEffect.SLOW),
                MoveDef("sleep_spore", "Bloom Shield", PokemonType.GRASS, 18, 5.0f, 140f, StatusEffect.SHIELD),
                MoveDef("solar_beam", "Solar Beam", PokemonType.GRASS, 58, 12.0f, 310f, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 4,
            name = "Charmander",
            primaryType = PokemonType.FIRE,
            role = BattleRole.ATTACKER,
            rarity = Rarity.UNCOMMON,
            heightM = 0.6f,
            weightKg = 8.5f,
            ability = "Blaze",
            description = "A spirited ember lizard whose burning tail flame flares brighter during fierce battles.",
            habitat = "Fire Island",
            baseHp = 112, baseAttack = 62, baseDefense = 43, baseSpeed = 68,
            primaryColor = Color(0xFFF97316), accentColor = Color(0xFFFDE047),
            shinyPrimaryColor = Color(0xFFFBBF24), shinyAccentColor = Color(0xFFFEF08A),
            evolveToId = 6, evolveLevel = 16, evolveMethod = "Lv 16 → Charizard",
            behavior = Behavior.AGGRESSIVE, duelMp = 2, duelPower = 62,
            moves = listOf(
                MoveDef("scratch", "Ember Claw", PokemonType.FIRE, 18, 0.4f, 110f, isSpecial = false),
                MoveDef("flame_burst", "Flame Burst", PokemonType.FIRE, 32, 3.2f, 210f, StatusEffect.BURN),
                MoveDef("smokescreen", "Flare Dash", PokemonType.FIRE, 24, 4.5f, 180f, StatusEffect.SHIELD),
                MoveDef("inferno_orb", "Inferno Spiral", PokemonType.FIRE, 62, 12.0f, 280f, StatusEffect.BURN, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 6,
            name = "Charizard",
            primaryType = PokemonType.FIRE,
            secondaryType = PokemonType.FLYING,
            role = BattleRole.ATTACKER,
            rarity = Rarity.VERY_RARE,
            heightM = 1.7f,
            weightKg = 90.5f,
            ability = "Solar Power",
            description = "Majestic winged titan soaring over volcanic peaks and breathing azure dragonfire when Mega Evolved.",
            habitat = "Fire & Dragon Island",
            baseHp = 156, baseAttack = 84, baseDefense = 66, baseSpeed = 92,
            primaryColor = Color(0xFFEA580C), accentColor = Color(0xFF14B8A6),
            shinyPrimaryColor = Color(0xFF27272A), shinyAccentColor = Color(0xFFEF4444),
            megaStoneId = "charizardite_x", megaName = "Mega Charizard X",
            megaColor = Color(0xFF1E293B), megaAccent = Color(0xFF38BDF8),
            behavior = Behavior.FLY, duelMp = 3, duelPower = 90,
            moves = listOf(
                MoveDef("wing_slash", "Fire Fang", PokemonType.FIRE, 22, 0.4f, 130f, isSpecial = false),
                MoveDef("flamethrower", "Flamethrower", PokemonType.FIRE, 40, 3.2f, 260f, StatusEffect.BURN),
                MoveDef("air_slash", "Dragon Swoop", PokemonType.DRAGON, 36, 4.5f, 220f, StatusEffect.SHIELD),
                MoveDef("seismic_slam", "Seismic Inferno", PokemonType.FIRE, 78, 12.5f, 320f, StatusEffect.BURN, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 7,
            name = "Squirtle",
            primaryType = PokemonType.WATER,
            role = BattleRole.DEFENDER,
            rarity = Rarity.COMMON,
            heightM = 0.5f,
            weightKg = 9.0f,
            ability = "Torrent",
            description = "An agile coastal turtle sheltered by a hydro-dynamic shell firing pressurized water jets.",
            habitat = "Water Island",
            baseHp = 128, baseAttack = 48, baseDefense = 64, baseSpeed = 52,
            primaryColor = Color(0xFF38BDF8), accentColor = Color(0xFFB45309),
            shinyPrimaryColor = Color(0xFF2DD4BF), shinyAccentColor = Color(0xFF84CC16),
            evolveToId = 9, evolveLevel = 18, evolveMethod = "Lv 18 / Hydro Bond",
            behavior = Behavior.SWIM, duelMp = 2, duelPower = 54,
            moves = listOf(
                MoveDef("tackle", "Shell Bash", PokemonType.WATER, 15, 0.45f, 110f, isSpecial = false),
                MoveDef("water_gun", "Hydro Pulse", PokemonType.WATER, 29, 2.8f, 230f, StatusEffect.SLOW),
                MoveDef("withdraw", "Bubble Guard", PokemonType.WATER, 16, 4.8f, 130f, StatusEffect.SHIELD),
                MoveDef("surf_wave", "Tidal Vortex", PokemonType.WATER, 56, 11.5f, 280f, StatusEffect.SLOW, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 94,
            name = "Gengar",
            primaryType = PokemonType.GHOST,
            secondaryType = PokemonType.POISON,
            role = BattleRole.SPEEDSTER,
            rarity = Rarity.RARE,
            heightM = 1.5f,
            weightKg = 40.5f,
            ability = "Cursed Body",
            description = "Mischievous shadow phantom phasing through Shadow Ruins before ambushing with spectral orbs.",
            habitat = "Shadow Ruins",
            baseHp = 132, baseAttack = 78, baseDefense = 54, baseSpeed = 106,
            primaryColor = Color(0xFF7C3AED), accentColor = Color(0xFFEF4444),
            shinyPrimaryColor = Color(0xFF94A3B8), shinyAccentColor = Color(0xFFF43F5E),
            megaStoneId = "gengarite", megaName = "Mega Gengar",
            megaColor = Color(0xFF581C87), megaAccent = Color(0xFFF472B6),
            behavior = Behavior.SHY, duelMp = 3, duelPower = 78,
            moves = listOf(
                MoveDef("lick_slash", "Shadow Claw", PokemonType.GHOST, 20, 0.38f, 125f, isSpecial = false),
                MoveDef("shadow_ball", "Shadow Ball", PokemonType.GHOST, 38, 2.9f, 255f, StatusEffect.SLOW),
                MoveDef("hex_blink", "Phantom Phase", PokemonType.GHOST, 30, 4.5f, 200f, StatusEffect.SHIELD),
                MoveDef("void_eclipse", "Phantom Eclipse", PokemonType.GHOST, 74, 12.0f, 310f, StatusEffect.SLOW, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 123,
            name = "Scyther",
            primaryType = PokemonType.BUG,
            secondaryType = PokemonType.FLYING,
            role = BattleRole.SPEEDSTER,
            rarity = Rarity.UNCOMMON,
            heightM = 1.5f,
            weightKg = 56.0f,
            ability = "Technician",
            description = "Razor-winged forest mantis darting between ancient trunks with blurred green streaks.",
            habitat = "Grass Island",
            baseHp = 122, baseAttack = 74, baseDefense = 56, baseSpeed = 102,
            primaryColor = Color(0xFF84CC16), accentColor = Color(0xFFECFCCB),
            shinyPrimaryColor = Color(0xFF22C55E), shinyAccentColor = Color(0xFFF87171),
            behavior = Behavior.FLY, duelMp = 3, duelPower = 68,
            moves = listOf(
                MoveDef("fury_cut", "Twin Scythe", PokemonType.BUG, 18, 0.34f, 125f, isSpecial = false),
                MoveDef("x_scissor", "X-Scissor", PokemonType.BUG, 34, 3.0f, 165f, StatusEffect.NONE),
                MoveDef("agility", "Wind Guard", PokemonType.FLYING, 22, 4.4f, 190f, StatusEffect.SHIELD),
                MoveDef("tempest_cut", "Emerald Cyclone", PokemonType.FLYING, 64, 11.5f, 260f, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 149,
            name = "Dragonite",
            primaryType = PokemonType.DRAGON,
            secondaryType = PokemonType.FLYING,
            role = BattleRole.ALL_ROUNDER,
            rarity = Rarity.VERY_RARE,
            heightM = 2.2f,
            weightKg = 210.0f,
            ability = "Multiscale",
            description = "Gentle sky sovereign capable of circling the ocean archipelago and summoning draconic meteors.",
            habitat = "Dragon Island",
            baseHp = 178, baseAttack = 88, baseDefense = 76, baseSpeed = 80,
            primaryColor = Color(0xFFF59E0B), accentColor = Color(0xFF10B981),
            shinyPrimaryColor = Color(0xFF4ADE80), shinyAccentColor = Color(0xFFA855F7),
            behavior = Behavior.FLY, duelMp = 2, duelPower = 94,
            moves = listOf(
                MoveDef("dragon_claw", "Dragon Claw", PokemonType.DRAGON, 22, 0.42f, 130f, isSpecial = false),
                MoveDef("hyper_beam", "Hyper Gale", PokemonType.FLYING, 42, 3.6f, 280f, StatusEffect.SLOW),
                MoveDef("dragon_dance", "Multiscale Ward", PokemonType.DRAGON, 22, 5.2f, 160f, StatusEffect.SHIELD),
                MoveDef("draco_meteor", "Draco Impact", PokemonType.DRAGON, 82, 13.0f, 320f, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 150,
            name = "Mewtwo",
            primaryType = PokemonType.PSYCHIC,
            role = BattleRole.ATTACKER,
            rarity = Rarity.LEGENDARY,
            heightM = 2.0f,
            weightKg = 122.0f,
            ability = "Pressure",
            description = "Apex psychic legend awakened within crystal sanctuaries and Mega Stone Island.",
            habitat = "Ice & Mega Island",
            baseHp = 186, baseAttack = 104, baseDefense = 72, baseSpeed = 115,
            primaryColor = Color(0xFFE2E8F0), accentColor = Color(0xFFA855F7),
            shinyPrimaryColor = Color(0xFFECFDF5), shinyAccentColor = Color(0xFF22C55E),
            megaStoneId = "mewtwonite_y", megaName = "Mega Mewtwo Y",
            megaColor = Color(0xFFF5D0FE), megaAccent = Color(0xFFD946EF),
            behavior = Behavior.FLY, duelMp = 3, duelPower = 112,
            moves = listOf(
                MoveDef("psy_cut", "Psycho Cut", PokemonType.PSYCHIC, 26, 0.38f, 190f, isSpecial = false),
                MoveDef("psystrike", "Psystrike", PokemonType.PSYCHIC, 48, 3.2f, 290f, StatusEffect.PARALYZE),
                MoveDef("future_sight", "Barrier Pulse", PokemonType.PSYCHIC, 30, 4.8f, 200f, StatusEffect.SHIELD),
                MoveDef("infinite_nova", "Infinite Psynova", PokemonType.PSYCHIC, 96, 13.5f, 340f, isUltimate = true)
            )
        ),
        PokemonSpecies(
            id = 658,
            name = "Greninja",
            primaryType = PokemonType.WATER,
            secondaryType = PokemonType.DARK,
            role = BattleRole.SPEEDSTER,
            rarity = Rarity.RARE,
            heightM = 1.5f,
            weightKg = 40.0f,
            ability = "Protean",
            description = "Fluid shadow shinobi crafting spinning Water Shurikens across coastal waves.",
            habitat = "Water Island & Shadow Ruins",
            baseHp = 134, baseAttack = 80, baseDefense = 56, baseSpeed = 112,
            primaryColor = Color(0xFF1D4ED8), accentColor = Color(0xFFF43F5E),
            shinyPrimaryColor = Color(0xFF18181B), shinyAccentColor = Color(0xFFEF4444),
            behavior = Behavior.SWIM, duelMp = 3, duelPower = 80,
            moves = listOf(
                MoveDef("night_slash", "Night Slash", PokemonType.DARK, 21, 0.34f, 135f, isSpecial = false),
                MoveDef("water_shuriken", "Water Shuriken", PokemonType.WATER, 39, 2.7f, 290f, StatusEffect.SLOW),
                MoveDef("double_team", "Mist Clone", PokemonType.WATER, 28, 4.2f, 200f, StatusEffect.SHIELD),
                MoveDef("hydro_kunai", "Giant Shuriken", PokemonType.WATER, 76, 11.8f, 330f, StatusEffect.SLOW, isUltimate = true)
            )
        )
    )

    private val enrichedSpeciesList: List<PokemonSpecies> = speciesList.map { sp ->
        if (sp.spriteUrl != null) sp
        else sp.copy(spriteUrl = UnlimitedPokemonCatalog.officialArtworkUrl(sp.id))
    }

    val speciesMap: Map<Int, PokemonSpecies> = enrichedSpeciesList.associateBy { it.id }

    init {
        UnlimitedPokemonCatalog.ensureInitialized(enrichedSpeciesList)
    }

    fun generationOf(speciesId: Int): Int = UnlimitedPokemonCatalog.generationFromId(speciesId)

    fun getSpecies(id: Int): PokemonSpecies {
        UnlimitedPokemonCatalog.ensureInitialized(enrichedSpeciesList)
        return UnlimitedPokemonCatalog.get(id) ?: speciesMap[id] ?: speciesMap[25]!!
    }

    // Exact starter lineup: Pikachu, Bulbasaur, Squirtle, Charmander — nothing else!
    val starters: List<PokemonSpecies> = listOf(25, 1, 7, 4).map { getSpecies(it) }

    val megaStones: List<MegaStoneDef> = listOf(
        MegaStoneDef("lucarionite", "Lucarionite", 448, "Lucario", Color(0xFF60A5FA), 45),
        MegaStoneDef("tyranitarite", "Tyranitarite", 248, "Tyranitar", Color(0xFF84CC16), 46),
        MegaStoneDef("ampharosite", "Ampharosite", 181, "Ampharos", Color(0xFFFDE047), 45),
        MegaStoneDef("charizardite_x", "Charizardite X", 6, "Charizard", Color(0xFF38BDF8), 47),
        MegaStoneDef("gengarite", "Gengarite", 94, "Gengar", Color(0xFFA78BFA), 46),
        MegaStoneDef("mewtwonite_y", "Mewtwonite Y", 150, "Mewtwo", Color(0xFFF472B6), 50),
        MegaStoneDef("venusaurite", "Venusaurite", 1, "Bulbasaur", Color(0xFF34D399), 45)
    )

    val levelMilestones: List<LevelMilestone> = listOf(
        LevelMilestone(1, "Adventure Begins", "Choose your starter & explore 3D Grass Island"),
        LevelMilestone(5, "Water Island & Battles", "Unlock coastal coves & Real-Time 3D Arena"),
        LevelMilestone(10, "Electric Island & Ultra Balls", "Thunderstorm spires & stronger capture gear"),
        LevelMilestone(15, "Fire Island & Duels", "Volcanic caldera & 5×5 Strategic Duel Board"),
        LevelMilestone(20, "Ice Island & Shinies", "Glacial summits with Kyurem sightings"),
        LevelMilestone(25, "Dragon Island & Master Ball", "Ancient peaks & Legendary encounters"),
        LevelMilestone(30, "Shadow Ruins", "Twilight dungeons & hidden Mega relics"),
        LevelMilestone(40, "Master Trials", "High-tier Guardian prep & elite challenges"),
        LevelMilestone(45, "MEGA STONE ISLAND", "Cinematic unlock of the celestial Mega sanctuary!", highlight = true),
        LevelMilestone(50, "Elite Champion", "Apex Champion status on the global leaderboard", highlight = true)
    )

    val quests: List<QuestDef> = listOf(
        QuestDef("catch_3", "Island Explorer", "Daily", "Catch 3 wild Pokémon on any 3D island.", 3, 450, 220, 5),
        QuestDef("battle_2", "Arena Striker", "Battle", "Win 2 Real-Time Arena battles.", 2, 600, 300, 4),
        QuestDef("duel_1", "Board Tactician", "Duel", "Win 1 Strategic Duel Board match.", 1, 750, 350, 3),
        QuestDef("shiny_1", "Prismatic Finder", "Rare", "Discover and catch a Shiny Pokémon.", 1, 1500, 800, 6),
        QuestDef("train_5", "Bond Builder", "Daily", "Feed, play, or train your team 5 times.", 5, 500, 260, 4),
        QuestDef("mega_guardian", "Island Guardian", "Mega", "Defeat a Mega Stone Island Guardian Raid.", 1, 2500, 1400, 5, stoneRewardId = "lucarionite")
    )

    fun dungeonTreasuresFor(biome: Biome): List<DungeonTreasure> = listOf(
        DungeonTreasure(
            id = "${biome.id}_chest_1",
            biome = biome,
            title = "${biome.dungeonName} Relic",
            x = -12f,
            z = -14f,
            isPuzzle = true,
            rewardCoins = 250 + biome.minTrainerLevel * 12,
            rewardBalls = 4,
            rewardXp = 320 + biome.minTrainerLevel * 18,
            stoneRewardId = if (biome == Biome.MEGA_ISLAND) "ampharosite" else null
        ),
        DungeonTreasure(
            id = "${biome.id}_chest_2",
            biome = biome,
            title = "Hidden Cove Chest",
            x = 15f,
            z = -8f,
            isPuzzle = false,
            rewardCoins = 180 + biome.minTrainerLevel * 8,
            rewardBalls = 3,
            rewardXp = 220 + biome.minTrainerLevel * 10
        )
    )

    fun typeMultiplier(attackType: PokemonType, defender: PokemonSpecies): Float {
        var mult = 1f
        val targets = listOfNotNull(defender.primaryType, defender.secondaryType)
        for (def in targets) {
            mult *= singleTypeChart(attackType, def)
        }
        return mult.coerceIn(0.5f, 2.0f)
    }

    private fun singleTypeChart(atk: PokemonType, def: PokemonType): Float = when (atk) {
        PokemonType.FIRE -> when (def) {
            PokemonType.GRASS, PokemonType.BUG, PokemonType.ICE, PokemonType.STEEL -> 1.6f
            PokemonType.WATER, PokemonType.FIRE, PokemonType.DRAGON, PokemonType.ROCK -> 0.65f
            else -> 1f
        }
        PokemonType.WATER -> when (def) {
            PokemonType.FIRE, PokemonType.ROCK, PokemonType.GROUND -> 1.6f
            PokemonType.GRASS, PokemonType.WATER, PokemonType.DRAGON -> 0.65f
            else -> 1f
        }
        PokemonType.GRASS -> when (def) {
            PokemonType.WATER, PokemonType.ROCK, PokemonType.GROUND -> 1.6f
            PokemonType.FIRE, PokemonType.FLYING, PokemonType.BUG, PokemonType.DRAGON, PokemonType.POISON -> 0.65f
            else -> 1f
        }
        PokemonType.ELECTRIC -> when (def) {
            PokemonType.WATER, PokemonType.FLYING -> 1.6f
            PokemonType.GRASS, PokemonType.ELECTRIC, PokemonType.DRAGON, PokemonType.GROUND -> 0.65f
            else -> 1f
        }
        PokemonType.ICE -> when (def) {
            PokemonType.DRAGON, PokemonType.GRASS, PokemonType.FLYING, PokemonType.GROUND -> 1.6f
            PokemonType.FIRE, PokemonType.WATER, PokemonType.STEEL, PokemonType.ICE -> 0.65f
            else -> 1f
        }
        PokemonType.FIGHTING -> when (def) {
            PokemonType.NORMAL, PokemonType.STEEL, PokemonType.DARK, PokemonType.ICE, PokemonType.ROCK -> 1.6f
            PokemonType.PSYCHIC, PokemonType.FLYING, PokemonType.GHOST -> 0.65f
            else -> 1f
        }
        PokemonType.ROCK -> when (def) {
            PokemonType.FIRE, PokemonType.ICE, PokemonType.FLYING, PokemonType.BUG -> 1.6f
            PokemonType.FIGHTING, PokemonType.GROUND, PokemonType.STEEL -> 0.65f
            else -> 1f
        }
        PokemonType.GROUND -> when (def) {
            PokemonType.FIRE, PokemonType.ELECTRIC, PokemonType.ROCK, PokemonType.STEEL, PokemonType.POISON -> 1.6f
            PokemonType.GRASS, PokemonType.BUG -> 0.65f
            else -> 1f
        }
        PokemonType.PSYCHIC -> when (def) {
            PokemonType.FIGHTING, PokemonType.POISON -> 1.6f
            PokemonType.DARK, PokemonType.STEEL, PokemonType.PSYCHIC -> 0.65f
            else -> 1f
        }
        PokemonType.GHOST -> when (def) {
            PokemonType.GHOST, PokemonType.PSYCHIC -> 1.6f
            PokemonType.DARK -> 0.65f
            else -> 1f
        }
        PokemonType.DARK -> when (def) {
            PokemonType.GHOST, PokemonType.PSYCHIC -> 1.6f
            PokemonType.FIGHTING, PokemonType.DARK -> 0.65f
            else -> 1f
        }
        PokemonType.DRAGON -> when (def) {
            PokemonType.DRAGON -> 1.6f
            PokemonType.STEEL -> 0.65f
            else -> 1f
        }
        PokemonType.BUG -> when (def) {
            PokemonType.GRASS, PokemonType.PSYCHIC, PokemonType.DARK -> 1.6f
            PokemonType.FIRE, PokemonType.FLYING, PokemonType.FIGHTING -> 0.65f
            else -> 1f
        }
        PokemonType.FLYING -> when (def) {
            PokemonType.GRASS, PokemonType.BUG, PokemonType.FIGHTING -> 1.6f
            PokemonType.ELECTRIC, PokemonType.STEEL, PokemonType.ROCK -> 0.65f
            else -> 1f
        }
        else -> 1f
    }

    // Trainer XP curve
    fun xpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        return ((level - 1) * 180L) + ((level - 1) * (level - 1) * 14L)
    }

    fun levelFromXp(xp: Long): Int {
        var lvl = 1
        while (lvl < 50 && xp >= xpForLevel(lvl + 1)) {
            lvl++
        }
        return lvl
    }

    val skinTones = listOf(
        Color(0xFFFFDFC4), // Fair Peach
        Color(0xFFF3C69F), // Warm Light
        Color(0xFFD9A077), // Honey Tan
        Color(0xFFB57A4F), // Bronze
        Color(0xFF8D5533), // Rich Umber
        Color(0xFF5E3720)  // Deep Espresso
    )
    val eyeColors = listOf(
        Color(0xFF1E3A8A), // Sapphire
        Color(0xFF047857), // Emerald
        Color(0xFF92400E), // Amber
        Color(0xFF7C3AED), // Amethyst
        Color(0xFFDC2626), // Crimson
        Color(0xFF0F172A)  // Obsidian
    )
    val hairCutLabels = listOf("Spiky", "Bob", "Ponytail", "Swept", "Flowing")
    val outfitStyleLabels = listOf("Ranger", "UNITE", "Ace Vest", "Coat")
    val hairColors = listOf(Color(0xFF78350F), Color(0xFF1E293B), Color(0xFFEAB308), Color(0xFFDC2626), Color(0xFF38BDF8), Color(0xFFA855F7))
    val outfitColors = listOf(Color(0xFF10B981), Color(0xFFEF4444), Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFFF59E0B), Color(0xFF14B8A6))
    val capColors = listOf(Color(0xFF047857), Color(0xFFDC2626), Color(0xFF1D4ED8), Color(0xFF18181B), Color(0xFFD97706), Color(0xFFEC4899))
    val throwStyleLabels = listOf("Classic Arc", "Curve Spin", "Aura Flip", "Meteor Lob")

    val arenaChallenges: List<ArenaChallengeDef> = listOf(
        ArenaChallengeDef(
            id = "unite_lane",
            tag = "UNITE ARENA",
            title = "Aeos Sanctuary Rush",
            subtitle = "High-tempo lane dash, speed-flux boosts & explosive energy finishers.",
            enemySpeciesId = 448,
            levelOffset = 2,
            accentColor = EmeraldPrimary,
            opponentLabel = "UNITE Lucario"
        ),
        ArenaChallengeDef(
            id = "legends_alpha",
            tag = "LEGENDS HUNT",
            title = "Alpha Titan Showdown",
            subtitle = "Inspired by Legends: Arceus & Z-A — dodge wide bursts vs Alpha Tyranitar.",
            enemySpeciesId = 248,
            levelOffset = 6,
            accentColor = SunGold,
            isBoss = true,
            opponentLabel = "Alpha Tyranitar",
            rewardStoneId = "tyranitarite"
        ),
        ArenaChallengeDef(
            id = "stadium_cup",
            tag = "STADIUM CUP",
            title = "Champions Showcase",
            subtitle = "Competitive spotlight duel inspired by Stadium & Pokémon Champions.",
            enemySpeciesId = 181,
            levelOffset = 5,
            accentColor = ArcaneCyan,
            opponentLabel = "Champion Ampharos"
        ),
        ArenaChallengeDef(
            id = "mystery_trial",
            tag = "RELIC TRIAL",
            title = "Mystery Dungeon Phantom",
            subtitle = "Shadow chamber clash inspired by Mystery Dungeon expeditions.",
            enemySpeciesId = 94,
            levelOffset = 4,
            accentColor = ArcaneViolet,
            opponentLabel = "Umbra Gengar"
        ),
        ArenaChallengeDef(
            id = "kyurem_apex",
            tag = "APEX RAID",
            title = "Black Kyurem Surge",
            subtitle = "Legendary Dragon/Ice boss battle from Generation V Unova lore.",
            enemySpeciesId = 646,
            levelOffset = 8,
            accentColor = TypeIce,
            isBoss = true,
            opponentLabel = "Apex Black Kyurem"
        )
    )

    val franchiseEras: List<FranchiseEraInfo> = listOf(
        FranchiseEraInfo("Gen I • Kanto", "Red, Green, Blue, Yellow", "Classic monster catching & original legends", Color(0xFFEF4444), 6),
        FranchiseEraInfo("Gen II • Johto", "Gold, Silver, Crystal", "Real-time clocks, Ampharos & Tyranitar", Color(0xFFF59E0B), 248),
        FranchiseEraInfo("Gen III • Hoenn", "Ruby, Sapphire, Emerald, FRLG", "Abilities, Natures & double-battle tempo", Color(0xFF10B981), 149),
        FranchiseEraInfo("Gen IV • Sinnoh", "Diamond, Pearl, Platinum, HGSS", "Lucario aura combat & online battles", Color(0xFF3B82F6), 448),
        FranchiseEraInfo("Gen V • Unova", "Black, White, B2 & W2", "Animated battles & Black/White Kyurem", Color(0xFF64748B), 646, isBoss = true),
        FranchiseEraInfo("Gen VI • Kalos", "X, Y, Omega Ruby, Alpha Sapphire", "3D worlds, Greninja & Mega Evolution", Color(0xFFA855F7), 658),
        FranchiseEraInfo("Gen VII–VIII", "Sun/Moon, Sword/Shield, Arceus", "Open zones, Alpha hunts & agile combat", Color(0xFF14B8A6), 143),
        FranchiseEraInfo("Gen IX & New", "Scarlet/Violet, Legends: Z-A, Pokopia, Champions", "Modern arenas & open exploration", Color(0xFFEC4899), 150, isBoss = true)
    )

    // ---------------- Dynamic Island Weather Engine ----------------

    fun weatherCycleFor(biome: Biome): List<Weather> = when (biome) {
        Biome.VIRIDIAN -> listOf(Weather.SUNNY, Weather.RAIN, Weather.STARLIGHT)
        Biome.WATER -> listOf(Weather.SUNNY, Weather.RAIN, Weather.THUNDERSTORM)
        Biome.ELECTRIC -> listOf(Weather.THUNDERSTORM, Weather.RAIN, Weather.STARLIGHT)
        Biome.FIRE -> listOf(Weather.HEAT_HAZE, Weather.SUNNY, Weather.STARLIGHT)
        Biome.CRYSTAL -> listOf(Weather.SNOW, Weather.STARLIGHT, Weather.SUNNY)
        Biome.DRAGON -> listOf(Weather.SUNNY, Weather.THUNDERSTORM, Weather.HEAT_HAZE)
        Biome.DARK -> listOf(Weather.STARLIGHT, Weather.RAIN, Weather.THUNDERSTORM)
        Biome.MEGA_ISLAND -> listOf(Weather.STARLIGHT, Weather.SUNNY, Weather.THUNDERSTORM)
    }

    fun forecastWeatherAt(biome: Biome, cycleIndex: Int): Weather {
        val list = weatherCycleFor(biome)
        val idx = ((cycleIndex + biome.ordinal) % list.size + list.size) % list.size
        return list[idx]
    }

    fun weatherEffect(weather: Weather): WeatherEffect = when (weather) {
        Weather.SUNNY -> WeatherEffect(
            boostedTypes = listOf(PokemonType.GRASS, PokemonType.FIRE),
            dampenedTypes = emptyList(),
            spawnBoostPercent = 25,
            shinyBonusPercent = 2,
            catchBonusMultiplier = 1.08f,
            fleeSpeedMultiplier = 0.90f,
            summary = "Grass/Fire +25% • Moves ×1.25 • Easy Sneak"
        )
        Weather.RAIN -> WeatherEffect(
            boostedTypes = listOf(PokemonType.WATER, PokemonType.ELECTRIC),
            dampenedTypes = listOf(PokemonType.FIRE),
            spawnBoostPercent = 30,
            shinyBonusPercent = 4,
            catchBonusMultiplier = 1.12f,
            fleeSpeedMultiplier = 1.0f,
            summary = "Water +30% • Shiny +4% • Fire ×0.85"
        )
        Weather.THUNDERSTORM -> WeatherEffect(
            boostedTypes = listOf(PokemonType.ELECTRIC, PokemonType.FLYING),
            dampenedTypes = listOf(PokemonType.GRASS),
            spawnBoostPercent = 35,
            shinyBonusPercent = 6,
            catchBonusMultiplier = 1.05f,
            fleeSpeedMultiplier = 1.28f,
            summary = "Electric +35% • Shiny +6% • Fast Flee"
        )
        Weather.SNOW -> WeatherEffect(
            boostedTypes = listOf(PokemonType.ICE, PokemonType.STEEL),
            dampenedTypes = listOf(PokemonType.FIRE),
            spawnBoostPercent = 30,
            shinyBonusPercent = 5,
            catchBonusMultiplier = 1.14f,
            fleeSpeedMultiplier = 0.85f,
            summary = "Ice +30% • Shiny +5% • Calm Roaming"
        )
        Weather.HEAT_HAZE -> WeatherEffect(
            boostedTypes = listOf(PokemonType.FIRE, PokemonType.ROCK, PokemonType.GROUND),
            dampenedTypes = listOf(PokemonType.WATER, PokemonType.ICE),
            spawnBoostPercent = 30,
            shinyBonusPercent = 4,
            catchBonusMultiplier = 1.04f,
            fleeSpeedMultiplier = 1.15f,
            summary = "Fire/Rock +30% • Shiny +4% • Water ×0.85"
        )
        Weather.STARLIGHT -> WeatherEffect(
            boostedTypes = listOf(PokemonType.GHOST, PokemonType.DARK, PokemonType.DRAGON, PokemonType.PSYCHIC),
            dampenedTypes = emptyList(),
            spawnBoostPercent = 40,
            shinyBonusPercent = 7,
            catchBonusMultiplier = 1.18f,
            fleeSpeedMultiplier = 0.95f,
            summary = "Rare/Dragon +40% • Shiny +7% • Cosmic Glow"
        )
    }

    fun weatherMoveMultiplier(weather: Weather, moveType: PokemonType): Float {
        val effect = weatherEffect(weather)
        return when {
            moveType in effect.boostedTypes -> 1.25f
            moveType in effect.dampenedTypes -> 0.85f
            else -> 1.0f
        }
    }

    // ---------------- Elemental Egg Discovery Stumps ----------------

    fun eggStumpCoordsFor(biome: Biome): List<Pair<Float, Float>> = listOf(
        Pair(11.5f, 10.5f),
        Pair(-13.5f, 4.5f)
    )

    // ---------------- Arena Hub 3-Round Tournament Cups ----------------

    val tournamentCups: List<TournamentCupDef> = listOf(
        TournamentCupDef(
            id = "rookie_forest_cup",
            title = "Rookie Forest Cup",
            subtitle = "3-round crystal amphitheater bracket across sunlit & rainy weather",
            accentColor = EmeraldPrimary,
            coinReward = 650,
            xpReward = 900,
            rounds = listOf(
                TournamentRoundDef(1, "Quarterfinal", "Scout Lin", 1, 1, Weather.SUNNY),
                TournamentRoundDef(2, "Semifinal", "Diver Ren", 7, 3, Weather.RAIN),
                TournamentRoundDef(3, "Grand Final", "Ranger Ivy", 123, 5, Weather.SUNNY)
            )
        ),
        TournamentCupDef(
            id = "storm_surge_cup",
            title = "Storm Surge Cup",
            subtitle = "High-voltage maelstrom cup rewarding Ampharosite",
            accentColor = ArcaneViolet,
            coinReward = 1100,
            xpReward = 1500,
            stoneRewardId = "ampharosite",
            rounds = listOf(
                TournamentRoundDef(1, "Quarterfinal", "Spark Kai", 25, 4, Weather.THUNDERSTORM),
                TournamentRoundDef(2, "Semifinal", "Pyro Ash", 4, 6, Weather.HEAT_HAZE),
                TournamentRoundDef(3, "Grand Final", "Bolt Master", 181, 8, Weather.THUNDERSTORM)
            )
        ),
        TournamentCupDef(
            id = "dragon_apex_cup",
            title = "Dragon Apex Cup",
            subtitle = "Starlit cosmic champion cup against legendary titans",
            accentColor = SunGold,
            coinReward = 2200,
            xpReward = 2800,
            stoneRewardId = "charizardite_x",
            rounds = listOf(
                TournamentRoundDef(1, "Quarterfinal", "Knight Sora", 448, 7, Weather.STARLIGHT),
                TournamentRoundDef(2, "Semifinal", "Elder Vance", 149, 9, Weather.SNOW),
                TournamentRoundDef(3, "Grand Final", "Champion Zera", 646, 11, Weather.STARLIGHT)
            )
        )
    )
}
