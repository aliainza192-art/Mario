package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val completed: Boolean = false,
    val bestStars: Int = 0,
    val bestCoins: Int = 0,
    val bestTimeSeconds: Int = 0,
    val bestScore: Int = 0
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val totalCoins: Int = 0,
    val highestLevelReached: Int = 1,
    val lastPlayedLevel: Int = 1,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val selectedSkinId: String = "classic_red",
    val unlockedSkinsCsv: String = "classic_red",
    val totalRespawns: Int = 0,
    val totalBossesDefeated: Int = 0
)

enum class AmbientType {
    POLLEN,
    FIREFLIES,
    SAND_SPARKS,
    CRYSTAL_DUST,
    CLOUD_PUFFS,
    SPORES,
    SNOW,
    SUN_FLARES,
    STEAM_SPARKS,
    EMBERS
}

data class BiomeTheme(
    val worldIndex: Int,
    val titleFa: String,
    val bossNameFa: String,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val sunColor: Color,
    val farMountain: Color,
    val nearHill: Color,
    val tileTop: Color,
    val tileBody: Color,
    val tileBodyDark: Color,
    val accent: Color,
    val hazardColor: Color,
    val ambientType: AmbientType
)

val WorldBiomes: List<BiomeTheme> = listOf(
    BiomeTheme(
        worldIndex = 1,
        titleFa = "چمنزار سپیده",
        bossNameFa = "پادشاه قارچ‌ها",
        skyTop = Color(0xFF1D4ED8),
        skyMid = Color(0xFF38BDF8),
        skyBottom = Color(0xFFBAE6FD),
        sunColor = Color(0xFFFFF3B0),
        farMountain = Color(0xFF3B82A6),
        nearHill = Color(0xFF15803D),
        tileTop = Color(0xFF4ADE80),
        tileBody = Color(0xFF92400E),
        tileBodyDark = Color(0xFF78350F),
        accent = Color(0xFFFDE047),
        hazardColor = Color(0xFFDC2626),
        ambientType = AmbientType.POLLEN
    ),
    BiomeTheme(
        worldIndex = 2,
        titleFa = "جنگل شب‌تاب",
        bossNameFa = "جغد سایه",
        skyTop = Color(0xFF062C30),
        skyMid = Color(0xFF05595B),
        skyBottom = Color(0xFF134E4A),
        sunColor = Color(0xFFA7F3D0),
        farMountain = Color(0xFF0F3D3E),
        nearHill = Color(0xFF065F46),
        tileTop = Color(0xFF2DD4BF),
        tileBody = Color(0xFF3F2E21),
        tileBodyDark = Color(0xFF291D14),
        accent = Color(0xFFBEF264),
        hazardColor = Color(0xFFF43F5E),
        ambientType = AmbientType.FIREFLIES
    ),
    BiomeTheme(
        worldIndex = 3,
        titleFa = "بیابان زرین",
        bossNameFa = "عقرب شنی",
        skyTop = Color(0xFFB45309),
        skyMid = Color(0xFFF59E0B),
        skyBottom = Color(0xFFFDE68A),
        sunColor = Color(0xFFFFFBEB),
        farMountain = Color(0xFFD97706),
        nearHill = Color(0xFFB45309),
        tileTop = Color(0xFFFCD34D),
        tileBody = Color(0xFFA16207),
        tileBodyDark = Color(0xFF713F12),
        accent = Color(0xFF22D3EE),
        hazardColor = Color(0xFF991B1B),
        ambientType = AmbientType.SAND_SPARKS
    ),
    BiomeTheme(
        worldIndex = 4,
        titleFa = "غار بلورین",
        bossNameFa = "غول یاقوت",
        skyTop = Color(0xFF1E1B4B),
        skyMid = Color(0xFF312E81),
        skyBottom = Color(0xFF4C1D95),
        sunColor = Color(0xFFE879F9),
        farMountain = Color(0xFF2E1065),
        nearHill = Color(0xFF4338CA),
        tileTop = Color(0xFF38BDF8),
        tileBody = Color(0xFF334155),
        tileBodyDark = Color(0xFF1E293B),
        accent = Color(0xFFF472B6),
        hazardColor = Color(0xFFE11D48),
        ambientType = AmbientType.CRYSTAL_DUST
    ),
    BiomeTheme(
        worldIndex = 5,
        titleFa = "قلعه ابرها",
        bossNameFa = "ارباب طوفان",
        skyTop = Color(0xFF0369A1),
        skyMid = Color(0xFF7DD3FC),
        skyBottom = Color(0xFFF0F9FF),
        sunColor = Color(0xFFFFFBEB),
        farMountain = Color(0xFFBAE6FD),
        nearHill = Color(0xFFE0F2FE),
        tileTop = Color(0xFFF8FAFC),
        tileBody = Color(0xFF64748B),
        tileBodyDark = Color(0xFF475569),
        accent = Color(0xFFFBBF24),
        hazardColor = Color(0xFF7C3AED),
        ambientType = AmbientType.CLOUD_PUFFS
    ),
    BiomeTheme(
        worldIndex = 6,
        titleFa = "مرداب بنفش",
        bossNameFa = "وزغ سمی",
        skyTop = Color(0xFF2E1065),
        skyMid = Color(0xFF581C87),
        skyBottom = Color(0xFF3B0764),
        sunColor = Color(0xFFC084FC),
        farMountain = Color(0xFF4C1D95),
        nearHill = Color(0xFF166534),
        tileTop = Color(0xFFA3E635),
        tileBody = Color(0xFF3B2F4A),
        tileBodyDark = Color(0xFF241B30),
        accent = Color(0xFFE879F9),
        hazardColor = Color(0xFF84CC16),
        ambientType = AmbientType.SPORES
    ),
    BiomeTheme(
        worldIndex = 7,
        titleFa = "قله یخ‌زده",
        bossNameFa = "یتی یخ‌شکن",
        skyTop = Color(0xFF0F172A),
        skyMid = Color(0xFF1E3A8A),
        skyBottom = Color(0xFF7DD3FC),
        sunColor = Color(0xFFE0F2FE),
        farMountain = Color(0xFF334155),
        nearHill = Color(0xFF60A5FA),
        tileTop = Color(0xFFE0F2FE),
        tileBody = Color(0xFF1E40AF),
        tileBodyDark = Color(0xFF172554),
        accent = Color(0xFF67E8F9),
        hazardColor = Color(0xFF06B6D4),
        ambientType = AmbientType.SNOW
    ),
    BiomeTheme(
        worldIndex = 8,
        titleFa = "معبد غروب",
        bossNameFa = "محافظ خورشید",
        skyTop = Color(0xFF4A044E),
        skyMid = Color(0xFFC2410C),
        skyBottom = Color(0xFFFBBF24),
        sunColor = Color(0xFFFEF08A),
        farMountain = Color(0xFF7C2D12),
        nearHill = Color(0xFF9A3412),
        tileTop = Color(0xFFFB923C),
        tileBody = Color(0xFF57534E),
        tileBodyDark = Color(0xFF292524),
        accent = Color(0xFFFDE047),
        hazardColor = Color(0xFFEA580C),
        ambientType = AmbientType.SUN_FLARES
    ),
    BiomeTheme(
        worldIndex = 9,
        titleFa = "کارخانه بخار",
        bossNameFa = "ربات آهنین",
        skyTop = Color(0xFF18181B),
        skyMid = Color(0xFF3F3F46),
        skyBottom = Color(0xFF713F12),
        sunColor = Color(0xFFFDBA74),
        farMountain = Color(0xFF27272A),
        nearHill = Color(0xFF52525B),
        tileTop = Color(0xFFF59E0B),
        tileBody = Color(0xFF3F3F46),
        tileBodyDark = Color(0xFF18181B),
        accent = Color(0xFF38BDF8),
        hazardColor = Color(0xFFEF4444),
        ambientType = AmbientType.STEAM_SPARKS
    ),
    BiomeTheme(
        worldIndex = 10,
        titleFa = "دژ آتشین",
        bossNameFa = "اژدهای امپراتور",
        skyTop = Color(0xFF1C0505),
        skyMid = Color(0xFF7F1D1D),
        skyBottom = Color(0xFFEA580C),
        sunColor = Color(0xFFFDE047),
        farMountain = Color(0xFF450A0A),
        nearHill = Color(0xFF7F1D1D),
        tileTop = Color(0xFFEF4444),
        tileBody = Color(0xFF27272A),
        tileBodyDark = Color(0xFF09090B),
        accent = Color(0xFFFACC15),
        hazardColor = Color(0xFFF97316),
        ambientType = AmbientType.EMBERS
    )
)

fun biomeForLevel(level: Int): BiomeTheme {
    val worldIdx = ((level - 1).coerceIn(0, 99)) / 10
    return WorldBiomes[worldIdx]
}

data class HeroSkin(
    val id: String,
    val nameFa: String,
    val capPrimary: Color,
    val capSpot: Color,
    val bodyColor: Color,
    val gloveColor: Color,
    val shoeColor: Color,
    val auraColor: Color,
    val costCoins: Int
)

val HeroSkins: List<HeroSkin> = listOf(
    HeroSkin(
        id = "classic_red",
        nameFa = "کلاسیک قرمز",
        capPrimary = Color(0xFFE53935),
        capSpot = Color(0xFFFFF8E1),
        bodyColor = Color(0xFFFFE4C4),
        gloveColor = Color(0xFF2563EB),
        shoeColor = Color(0xFFB91C1C),
        auraColor = Color(0xFFFFD54F),
        costCoins = 0
    ),
    HeroSkin(
        id = "sky_aqua",
        nameFa = "آبی آسمانی",
        capPrimary = Color(0xFF0EA5E9),
        capSpot = Color(0xFFE0F2FE),
        bodyColor = Color(0xFFF8FAFC),
        gloveColor = Color(0xFFF59E0B),
        shoeColor = Color(0xFF0369A1),
        auraColor = Color(0xFF38BDF8),
        costCoins = 120
    ),
    HeroSkin(
        id = "emerald_glow",
        nameFa = "شب‌تاب زمردی",
        capPrimary = Color(0xFF10B981),
        capSpot = Color(0xFFD9F99D),
        bodyColor = Color(0xFFECFDF5),
        gloveColor = Color(0xFF7C3AED),
        shoeColor = Color(0xFF047857),
        auraColor = Color(0xFF34D399),
        costCoins = 280
    ),
    HeroSkin(
        id = "royal_gold",
        nameFa = "طلایی سلطنتی",
        capPrimary = Color(0xFFF59E0B),
        capSpot = Color(0xFFFFFBEB),
        bodyColor = Color(0xFFFEF3C7),
        gloveColor = Color(0xFFDC2626),
        shoeColor = Color(0xFF92400E),
        auraColor = Color(0xFFFDE047),
        costCoins = 500
    )
)

fun skinById(id: String): HeroSkin = HeroSkins.firstOrNull { it.id == id } ?: HeroSkins.first()
