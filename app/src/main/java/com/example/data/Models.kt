package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// ---------------- UI State ----------------

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// ---------------- Firestore Entities ----------------

@Keep
@IgnoreExtraProperties
data class TrainerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Ranger",
    val trainerLevel: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 500L,
    val starterId: Long = 25L,
    val pokeBalls: Long = 20L,
    val greatBalls: Long = 6L,
    val ultraBalls: Long = 2L,
    val masterBalls: Long = 0L,
    val hairStyle: Long = 0L,
    val outfitColor: Long = 0L,
    val capColor: Long = 0L,
    val throwStyle: Long = 0L,
    val activePartnerId: String = "",
    val megaIslandUnlocked: Boolean = false,
    val battleWins: Long = 0L,
    val duelWins: Long = 0L,
    val totalCatches: Long = 0L,
    val totalShinies: Long = 0L,
    val megaStones: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CaughtCreature(
    @DocumentId val id: String = "",
    val userId: String = "",
    val speciesId: Long = 25L,
    val nickname: String = "Pikachu",
    val level: Long = 5L,
    val xp: Long = 0L,
    val friendship: Long = 70L,
    val shiny: Boolean = false,
    val inTeam: Boolean = false,
    val megaUnlocked: Boolean = false,
    val maxHp: Long = 110L,
    val attackStat: Long = 55L,
    val defenseStat: Long = 40L,
    val speedStat: Long = 90L,
    val wins: Long = 0L,
    val biomeCaught: String = "Grass Island",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PokedexEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val speciesId: Long = 25L,
    val seen: Boolean = false,
    val caught: Boolean = false,
    val shinySeen: Boolean = false,
    val shinyCaught: Boolean = false,
    val megaSeen: Boolean = false,
    val catchCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val questKey: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val completed: Boolean = false,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "PUBLIC",
    val trainerName: String = "Ranger",
    val trainerLevel: Long = 1L,
    val battleWins: Long = 0L,
    val duelWins: Long = 0L,
    val pokedexCount: Long = 0L,
    val shinyCount: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradeListing(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val sellerName: String = "Ranger",
    val offeredSpeciesId: Long = 25L,
    val offeredLevel: Long = 5L,
    val offeredShiny: Boolean = false,
    val wantedType: String = "FIRE",
    val status: String = "OPEN", // OPEN, ACCEPTED, COMPLETED, CANCELLED
    val buyerUid: String = "",
    val buyerName: String = "",
    val buyerSpeciesId: Long = 0L,
    val buyerLevel: Long = 0L,
    val buyerShiny: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoopPresence(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = "PUBLIC",
    val trainerName: String = "Ranger",
    val trainerLevel: Long = 1L,
    val currentBiomeId: String = "grass_island",
    val currentWeather: String = "SUNNY",
    val eventClears: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---------------- Game Domain Enums & Models ----------------

enum class GraphicsQuality(val label: String, val meshSteps: Int, val maxParticles: Int, val showSunbeams: Boolean) {
    LOW("Low", 26, 36, false),
    MEDIUM("Medium", 38, 75, true),
    HIGH("High", 50, 130, true)
}

enum class TrainerActionState(val label: String) {
    IDLE("Standing"),
    WALK("Walking"),
    RUN("Running"),
    SNEAK("Sneaking"),
    JUMP("Jumping"),
    SWIM("Swimming"),
    CLIMB("Climbing"),
    THROW("Throwing")
}

enum class TrainerGender(val label: String) {
    MALE("Boy"),
    FEMALE("Girl")
}

data class TrainerAppearance(
    val gender: TrainerGender = TrainerGender.MALE,
    val skinToneIdx: Int = 1,
    val eyeColorIdx: Int = 0,
    val hairCutIdx: Int = 0,
    val outfitStyleIdx: Int = 0
)

data class ThrownBall3D(
    val active: Boolean = false,
    val startX: Float = 0f,
    val startY: Float = 0f,
    val startZ: Float = 0f,
    val targetSpawnId: String = "",
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val targetZ: Float = 0f,
    val progress: Float = 0f,
    val ballType: BallType = BallType.POKE_BALL
)

data class DustPuff3D(
    val id: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val age: Float = 0f,
    val color: Color = Color(0xFFF3F4F6),
    val scale: Float = 0.5f
)

data class ImpactFlash3D(
    val id: Long,
    val x: Float,
    val y: Float,
    val z: Float,
    val age: Float = 0f,
    val color: Color = SunGold
)

data class SpeedFluxPad(
    val x: Float,
    val z: Float,
    val yawDeg: Float = 0f
)

data class FranchiseEraInfo(
    val eraLabel: String,
    val titles: String,
    val highlight: String,
    val color: Color,
    val enemySpeciesId: Int,
    val isDuel: Boolean = false,
    val isBoss: Boolean = false
)

data class ArenaChallengeDef(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val enemySpeciesId: Int,
    val levelOffset: Int,
    val accentColor: Color,
    val isBoss: Boolean = false,
    val isDuel: Boolean = false,
    val opponentLabel: String? = null,
    val rewardStoneId: String? = null
)

enum class PokemonType(val label: String, val color: Color) {
    GRASS("Grass", TypeGrass),
    POISON("Poison", TypePoison),
    FIRE("Fire", TypeFire),
    FLYING("Flying", TypeFlying),
    WATER("Water", TypeWater),
    ELECTRIC("Electric", TypeElectric),
    GHOST("Ghost", TypeGhost),
    DARK("Dark", TypeDark),
    BUG("Bug", TypeBug),
    NORMAL("Normal", TypeNormal),
    DRAGON("Dragon", TypeDragon),
    PSYCHIC("Psychic", TypePsychic),
    FIGHTING("Fighting", TypeFighting),
    STEEL("Steel", TypeSteel),
    ICE("Ice", TypeIce),
    ROCK("Rock", Color(0xFFB4A17A)),
    GROUND("Ground", Color(0xFFD4A359))
}

enum class BattleRole(val label: String, val color: Color) {
    ATTACKER("Attacker", CoralFlame),
    DEFENDER("Defender", EmeraldPrimary),
    SPEEDSTER("Speedster", ArcaneCyan),
    ALL_ROUNDER("All-Rounder", SunGold),
    SUPPORTER("Supporter", ShinyMagenta)
}

enum class Rarity(val label: String, val stars: Int, val catchBaseRate: Float, val xpReward: Int, val color: Color) {
    COMMON("Common", 1, 0.78f, 140, TextSecondary),
    UNCOMMON("Uncommon", 2, 0.62f, 210, EmeraldPrimary),
    RARE("Rare", 3, 0.45f, 340, ArcaneCyan),
    VERY_RARE("Very Rare", 4, 0.30f, 520, ArcaneViolet),
    LEGENDARY("Legendary", 5, 0.16f, 1100, SunGold),
    MYTHICAL("Mythical", 5, 0.12f, 1400, ShinyMagenta)
}

enum class BallType(val label: String, val bonusMultiplier: Float, val color: Color, val minLevel: Int, val cost: Int) {
    POKE_BALL("Poké Ball", 1.0f, CoralFlame, 1, 40),
    GREAT_BALL("Great Ball", 1.5f, ArcaneCyan, 1, 90),
    ULTRA_BALL("Ultra Ball", 2.1f, SunGold, 10, 180),
    MASTER_BALL("Master Ball", 100.0f, ArcaneViolet, 25, 0)
}

enum class Biome(
    val id: String,
    val title: String,
    val subtitle: String,
    val groundColor: Color,
    val groundAltColor: Color,
    val canopyColor: Color,
    val waterColor: Color,
    val minTrainerLevel: Int,
    val speciesPool: List<Int>,
    val defaultWeather: Weather,
    val isIsland: Boolean = false,
    val mapX: Float = 0.5f,
    val mapY: Float = 0.5f,
    val skyTopColor: Color = Color(0xFF1E6FA8),
    val skyHorizonColor: Color = Color(0xFFA7E8C9),
    val fogColor: Color = Color(0xFF6CB5A1),
    val lavaWater: Boolean = false,
    val dungeonName: String = "Ancient Ruin"
) {
    VIRIDIAN(
        id = "grass_island",
        title = "Grass Island",
        subtitle = "Twin-waterfall arch, bioluminescent crystal forest, shrine tree & Grass/Bug Pokémon",
        groundColor = Color(0xFF2E7D32),
        groundAltColor = Color(0xFF4CAF50),
        canopyColor = Color(0xFF1B5E20),
        waterColor = Color(0xFF1CA3C8),
        minTrainerLevel = 1,
        speciesPool = listOf(1, 3, 123, 254, 389, 724, 908),
        defaultWeather = Weather.SUNNY,
        mapX = 0.27f,
        mapY = 0.44f,
        skyTopColor = Color(0xFF1A648F),
        skyHorizonColor = Color(0xFFCDEBD2),
        fogColor = Color(0xFF70BAAC),
        dungeonName = "Verdant Shrine"
    ),
    WATER(
        id = "water_island",
        title = "Water Island",
        subtitle = "White-sand lagoon, karst sea stacks & sunken Atlantis coral ruins",
        groundColor = Color(0xFFE7D3A2),
        groundAltColor = Color(0xFF2B9C86),
        canopyColor = Color(0xFF1F7E59),
        waterColor = Color(0xFF00BCD4),
        minTrainerLevel = 5,
        speciesPool = listOf(7, 9, 130, 131, 160, 245, 260, 395, 658, 914),
        defaultWeather = Weather.SUNNY,
        mapX = 0.44f,
        mapY = 0.78f,
        skyTopColor = Color(0xFF0288D1),
        skyHorizonColor = Color(0xFFBDF1FF),
        fogColor = Color(0xFF5FCDE4),
        dungeonName = "Atlantis Ruins"
    ),
    ELECTRIC(
        id = "electric_island",
        title = "Electric Island",
        subtitle = "Lightning maelstrom cliffs, floating shards & home of Pikachu",
        groundColor = Color(0xFF3E444D),
        groundAltColor = Color(0xFF555E6B),
        canopyColor = Color(0xFF242833),
        waterColor = Color(0xFF4F46E5),
        minTrainerLevel = 10,
        speciesPool = listOf(25, 145, 181, 243, 405, 807, 1008),
        defaultWeather = Weather.THUNDERSTORM,
        mapX = 0.48f,
        mapY = 0.16f,
        skyTopColor = Color(0xFF201D3D),
        skyHorizonColor = Color(0xFFD97736),
        fogColor = Color(0xFF4A3D64),
        dungeonName = "Thunder Spire"
    ),
    FIRE(
        id = "fire_island",
        title = "Fire Island",
        subtitle = "Jagged obsidian crags, smoking volcano caldera & molten magma rivers",
        groundColor = Color(0xFF2D2527),
        groundAltColor = Color(0xFF5E3228),
        canopyColor = Color(0xFF1E1718),
        waterColor = Color(0xFFFF6D00),
        minTrainerLevel = 15,
        speciesPool = listOf(4, 6, 38, 59, 146, 157, 244, 250, 257, 392, 637, 815, 911, 936),
        defaultWeather = Weather.HEAT_HAZE,
        mapX = 0.17f,
        mapY = 0.78f,
        skyTopColor = Color(0xFF2B1316),
        skyHorizonColor = Color(0xFFE6672E),
        fogColor = Color(0xFF6B3227),
        lavaWater = true,
        dungeonName = "Magma Vault"
    ),
    CRYSTAL(
        id = "ice_island",
        title = "Ice Island",
        subtitle = "Snow peaks, frozen cliff waterfalls & glowing Amethyst Crystal Cave",
        groundColor = Color(0xFFDDEEF7),
        groundAltColor = Color(0xFF91C2DE),
        canopyColor = Color(0xFF4A789C),
        waterColor = Color(0xFF7DD3FC),
        minTrainerLevel = 20,
        speciesPool = listOf(131, 144, 471, 646, 647),
        defaultWeather = Weather.SNOW,
        mapX = 0.79f,
        mapY = 0.13f,
        skyTopColor = Color(0xFF557FA1),
        skyHorizonColor = Color(0xFFE8F6FC),
        fogColor = Color(0xFFB5D2E0),
        dungeonName = "Amethyst Cave"
    ),
    DRAGON(
        id = "dragon_island",
        title = "Dragon Island",
        subtitle = "Floating sky waterfall pillars, golden desert aqueduct oasis & Steel ruins",
        groundColor = Color(0xFFCA9C4F),
        groundAltColor = Color(0xFF786B55),
        canopyColor = Color(0xFF4B4232),
        waterColor = Color(0xFF2DD4BF),
        minTrainerLevel = 25,
        speciesPool = listOf(6, 149, 248, 306, 373, 384, 445, 483, 635, 643, 644, 646, 647, 718, 887, 1007),
        defaultWeather = Weather.SUNNY,
        mapX = 0.86f,
        mapY = 0.46f,
        skyTopColor = Color(0xFF31608A),
        skyHorizonColor = Color(0xFFF3C87B),
        fogColor = Color(0xFFD1B37D),
        dungeonName = "Oasis Sanctum"
    ),
    DARK(
        id = "shadow_cavern",
        title = "Shadow Ruins",
        subtitle = "Toxic emerald-fissure swamp, gothic spire citadel & torchlit abyss dungeon",
        groundColor = Color(0xFF21242B),
        groundAltColor = Color(0xFF3E3159),
        canopyColor = Color(0xFF14171D),
        waterColor = Color(0xFF10B981),
        minTrainerLevel = 30,
        speciesPool = listOf(65, 94, 197, 359, 487, 491, 571, 609, 681, 717, 778, 792, 937),
        defaultWeather = Weather.STARLIGHT,
        mapX = 0.78f,
        mapY = 0.78f,
        skyTopColor = Color(0xFF10131C),
        skyHorizonColor = Color(0xFF56326E),
        fogColor = Color(0xFF25383E),
        dungeonName = "Torchlit Crypt"
    ),
    MEGA_ISLAND(
        id = "mega_island",
        title = "Mega Stone Island",
        subtitle = "Floating cyan-magenta crystal peak & cosmic golden-waterfall prism altar (Lv 45)",
        groundColor = Color(0xFF3B2E70),
        groundAltColor = Color(0xFF7C4DCC),
        canopyColor = Color(0xFF211847),
        waterColor = Color(0xFF38BDF8),
        minTrainerLevel = 45,
        speciesPool = listOf(3, 6, 9, 65, 94, 130, 150, 151, 181, 248, 254, 257, 260, 282, 373, 376, 384, 445, 448, 493, 646, 647, 716, 791, 888, 889),
        defaultWeather = Weather.STARLIGHT,
        isIsland = true,
        mapX = 0.65f,
        mapY = 0.36f,
        skyTopColor = Color(0xFF170B3A),
        skyHorizonColor = Color(0xFFD946EF),
        fogColor = Color(0xFF4F2B82),
        dungeonName = "Cosmic Prism Altar"
    )
}

enum class Weather(val label: String, val accentHex: Long) {
    SUNNY("Clear", 0xFFFACC15),
    RAIN("Rain", 0xFF38BDF8),
    THUNDERSTORM("Storm", 0xFFA78BFA),
    SNOW("Snow", 0xFFBAE6FD),
    HEAT_HAZE("Heat Haze", 0xFFFB923C),
    STARLIGHT("Aurora", 0xFFE879F9)
}

data class WeatherEffect(
    val boostedTypes: List<PokemonType>,
    val dampenedTypes: List<PokemonType>,
    val spawnBoostPercent: Int,
    val shinyBonusPercent: Int,
    val catchBonusMultiplier: Float,
    val fleeSpeedMultiplier: Float,
    val summary: String
)

data class ElementalEgg(
    val id: String,
    val biome: Biome,
    val speciesId: Int,
    val stepsWalked: Float,
    val targetSteps: Float,
    val eggColor: Color,
    val spotColor: Color
)

data class TournamentRoundDef(
    val roundNumber: Int,
    val title: String,
    val opponentName: String,
    val enemySpeciesId: Int,
    val levelOffset: Int,
    val weather: Weather
)

data class TournamentCupDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val coinReward: Int,
    val xpReward: Int,
    val stoneRewardId: String? = null,
    val rounds: List<TournamentRoundDef>
)

enum class TimeOfDay(val label: String) {
    DAY("Day"),
    DUSK("Dusk"),
    NIGHT("Night")
}

enum class Behavior(val label: String) {
    WANDER("Roaming"),
    SHY("Shy"),
    AGGRESSIVE("Bold"),
    FLY("Soaring"),
    SWIM("Gliding"),
    SLEEP("Resting")
}

enum class AnimState {
    IDLE, WALK, RUN, JUMP, ATTACK, SPECIAL, DODGE, HURT, FAINT, VICTORY, MEGA
}

enum class StatusEffect(val label: String, val color: Color) {
    NONE("", Color.Transparent),
    BURN("Burn", TypeFire),
    PARALYZE("Paralyze", TypeElectric),
    SLOW("Slow", TypeWater),
    SHIELD("Guard", EmeraldPrimary)
}

data class MoveDef(
    val id: String,
    val name: String,
    val type: PokemonType,
    val power: Int,
    val cooldownSec: Float,
    val range: Float,
    val statusEffect: StatusEffect = StatusEffect.NONE,
    val isSpecial: Boolean = true,
    val isUltimate: Boolean = false
)

data class PokemonSpecies(
    val id: Int,
    val name: String,
    val primaryType: PokemonType,
    val secondaryType: PokemonType? = null,
    val role: BattleRole,
    val rarity: Rarity,
    val heightM: Float,
    val weightKg: Float,
    val ability: String,
    val description: String,
    val habitat: String,
    val baseHp: Int,
    val baseAttack: Int,
    val baseDefense: Int,
    val baseSpeed: Int,
    val primaryColor: Color,
    val accentColor: Color,
    val shinyPrimaryColor: Color,
    val shinyAccentColor: Color,
    val spriteRes: Int? = null,
    val spriteUrl: String? = null,
    val worldScale: Float = 1.0f,
    val evolveToId: Int? = null,
    val evolveLevel: Int? = null,
    val evolveMethod: String? = null,
    val megaStoneId: String? = null,
    val megaName: String? = null,
    val megaColor: Color? = null,
    val megaAccent: Color? = null,
    val behavior: Behavior = Behavior.WANDER,
    val generation: Int = 1,
    val duelMp: Int = 2,
    val duelPower: Int = 60,
    val moves: List<MoveDef>
)

data class MegaStoneDef(
    val id: String,
    val name: String,
    val speciesId: Int,
    val speciesName: String,
    val color: Color,
    val guardianLevel: Int
)

data class QuestDef(
    val key: String,
    val title: String,
    val category: String,
    val description: String,
    val target: Int,
    val xpReward: Int,
    val coinReward: Int,
    val ballReward: Int,
    val stoneRewardId: String? = null
)

data class LevelMilestone(
    val level: Int,
    val title: String,
    val description: String,
    val highlight: Boolean = false
)

data class DungeonTreasure(
    val id: String,
    val biome: Biome,
    val title: String,
    val x: Float,
    val z: Float,
    val isPuzzle: Boolean,
    val rewardCoins: Int,
    val rewardBalls: Int,
    val rewardXp: Int,
    val stoneRewardId: String? = null
)

data class WildSpawn(
    val spawnId: String,
    val speciesId: Int,
    val x: Float,
    val y: Float, // represents world Z coordinate in 3D space
    val vx: Float = 0f,
    val vy: Float = 0f, // represents world VZ velocity
    val facingRight: Boolean = true,
    val level: Int,
    val shiny: Boolean,
    val behavior: Behavior,
    val phaseOffset: Float,
    val hpFraction: Float = 1f,
    val isBoss: Boolean = false,
    val alerted: Boolean = false,
    val fleeing: Boolean = false,
    val alertFlashTimer: Float = 0f,
    val stateTimer: Float = 2f
)

enum class GameTab(val label: String) {
    EXPLORE("Explore"),
    ARENA("Battle"),
    DEX("Pokédex"),
    TEAM("Team"),
    TRAINER("Trainer")
}

sealed interface GameModal {
    data object None : GameModal
    data object StarterPicker : GameModal
    data class WildCatch(val spawn: WildSpawn) : GameModal
    data class CatchSummary(
        val species: PokemonSpecies,
        val level: Int,
        val shiny: Boolean,
        val xpGain: Int,
        val coinGain: Int,
        val addedToTeam: Boolean
    ) : GameModal
    data class RealTimeBattle(
        val enemySpeciesId: Int,
        val enemyLevel: Int,
        val enemyShiny: Boolean = false,
        val isWildWeakening: Boolean = false,
        val linkedSpawn: WildSpawn? = null,
        val isBossRaid: Boolean = false,
        val rewardStoneId: String? = null,
        val opponentLabel: String? = null,
        val tournamentCupId: String? = null,
        val tournamentRound: Int = 0,
        val weather: Weather = Weather.SUNNY
    ) : GameModal
    data class DuelBoard(val opponentName: String = "Ace Rival Mara", val difficulty: Int = 1) : GameModal
    data object BiomePicker : GameModal
    data object MegaIslandCinematic : GameModal
    data class DungeonPuzzle(val treasure: DungeonTreasure) : GameModal
    data class ShinyAlert(val species: PokemonSpecies) : GameModal
    data class EvolutionCinematic(val fromSpecies: PokemonSpecies, val toSpecies: PokemonSpecies, val shiny: Boolean) : GameModal
    data object ResearchLab : GameModal
    data object GuildTradeBoard : GameModal
}

data class DuelPiece(
    val uid: String,
    val speciesId: Int,
    val isPlayer: Boolean,
    val shiny: Boolean,
    val row: Int,
    val col: Int,
    val mp: Int,
    val power: Int,
    val hp: Int,
    val maxHp: Int,
    val knockedOutTurns: Int = 0
)

data class DuelSpinResult(
    val playerSpeciesName: String,
    val enemySpeciesName: String,
    val playerAttack: String,
    val enemyAttack: String,
    val playerPower: Int,
    val enemyPower: Int,
    val winner: String,
    val typeNote: String
)

data class FloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val age: Float = 0f
)
