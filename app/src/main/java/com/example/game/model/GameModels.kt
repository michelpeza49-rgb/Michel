package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class GameMap(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val description: String,
    val skyTopRgb: FloatArray,
    val skyHorizonRgb: FloatArray,
    val fogColorRgb: FloatArray,
    val groundRgb: FloatArray,
    val groundAccentRgb: FloatArray,
    val sunColorRgb: FloatArray,
    val sunDir: FloatArray,
    val fogDensity: Float,
    val accentColor: Color
) {
    ABANDONED_CITY(
        id = "abandoned_city",
        displayName = "Ville abandonnée",
        subtitle = "Secteur Ruines • Crépuscule",
        description = "Quartier urbain dévasté avec immeubles éventrés, carcasses de véhicules et épais panaches de fumée.",
        skyTopRgb = floatArrayOf(0.09f, 0.11f, 0.16f),
        skyHorizonRgb = floatArrayOf(0.42f, 0.28f, 0.20f),
        fogColorRgb = floatArrayOf(0.32f, 0.24f, 0.20f),
        groundRgb = floatArrayOf(0.22f, 0.22f, 0.23f),
        groundAccentRgb = floatArrayOf(0.16f, 0.16f, 0.17f),
        sunColorRgb = floatArrayOf(1.0f, 0.68f, 0.42f),
        sunDir = floatArrayOf(0.6f, 0.55f, -0.5f),
        fogDensity = 0.015f,
        accentColor = Color(0xFFF59E0B)
    ),
    MILITARY_DESERT(
        id = "military_desert",
        displayName = "Désert militaire",
        subtitle = "Avant-Poste Sable • Zénith",
        description = "Dunes arides fortifiées avec sacs de sable, conteneurs blindés et stations radar sous un soleil brûlant.",
        skyTopRgb = floatArrayOf(0.18f, 0.42f, 0.72f),
        skyHorizonRgb = floatArrayOf(0.84f, 0.72f, 0.52f),
        fogColorRgb = floatArrayOf(0.76f, 0.64f, 0.46f),
        groundRgb = floatArrayOf(0.66f, 0.54f, 0.35f),
        groundAccentRgb = floatArrayOf(0.56f, 0.44f, 0.28f),
        sunColorRgb = floatArrayOf(1.0f, 0.92f, 0.76f),
        sunDir = floatArrayOf(-0.4f, 0.85f, 0.35f),
        fogDensity = 0.011f,
        accentColor = Color(0xFFEAB308)
    ),
    COMBAT_FOREST(
        id = "combat_forest",
        displayName = "Forêt de combat",
        subtitle = "Vallée Émeraude • Brume",
        description = "Forêt dense parsemée de pins massifs, rochers moussus et postes d'observation en bois.",
        skyTopRgb = floatArrayOf(0.12f, 0.22f, 0.26f),
        skyHorizonRgb = floatArrayOf(0.36f, 0.48f, 0.44f),
        fogColorRgb = floatArrayOf(0.28f, 0.39f, 0.34f),
        groundRgb = floatArrayOf(0.18f, 0.28f, 0.16f),
        groundAccentRgb = floatArrayOf(0.14f, 0.21f, 0.12f),
        sunColorRgb = floatArrayOf(0.86f, 0.96f, 0.84f),
        sunDir = floatArrayOf(0.5f, 0.72f, 0.45f),
        fogDensity = 0.017f,
        accentColor = Color(0xFF10B981)
    ),
    MILITARY_BASE(
        id = "military_base",
        displayName = "Base militaire",
        subtitle = "Complexe Delta • Opération Nuit",
        description = "Tarmac sécurisé avec héliport, hangars métalliques, silos de carburant et projecteurs tactiques.",
        skyTopRgb = floatArrayOf(0.04f, 0.07f, 0.13f),
        skyHorizonRgb = floatArrayOf(0.14f, 0.20f, 0.28f),
        fogColorRgb = floatArrayOf(0.11f, 0.16f, 0.23f),
        groundRgb = floatArrayOf(0.18f, 0.20f, 0.22f),
        groundAccentRgb = floatArrayOf(0.12f, 0.14f, 0.16f),
        sunColorRgb = floatArrayOf(0.68f, 0.82f, 1.0f),
        sunDir = floatArrayOf(-0.55f, 0.7f, -0.45f),
        fogDensity = 0.013f,
        accentColor = Color(0xFF38BDF8)
    ),
    MOUNTAIN_TERRAIN(
        id = "mountain_terrain",
        displayName = "Terrain montagneux",
        subtitle = "Crête Alpine • Haute Altitude",
        description = "Relief escarpé aux falaises granitiques, plateformes rocheuses et air glacial d'altitude.",
        skyTopRgb = floatArrayOf(0.14f, 0.28f, 0.48f),
        skyHorizonRgb = floatArrayOf(0.62f, 0.72f, 0.82f),
        fogColorRgb = floatArrayOf(0.52f, 0.62f, 0.72f),
        groundRgb = floatArrayOf(0.35f, 0.37f, 0.40f),
        groundAccentRgb = floatArrayOf(0.26f, 0.28f, 0.31f),
        sunColorRgb = floatArrayOf(0.95f, 0.98f, 1.0f),
        sunDir = floatArrayOf(0.45f, 0.78f, -0.4f),
        fogDensity = 0.012f,
        accentColor = Color(0xFF60A5FA)
    )
}

enum class GameMode(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    STORY("story", "Mode Histoire", "Missions scénarisées & objectifs tactiques"),
    SURVIVAL("survival", "Mode Survie", "Vagues infinies avec ravitaillement"),
    TRAINING("training", "Entraînement", "Stand de tir & cibles tactiques illimitées"),
    MULTIPLAYER("multiplayer", "Multijoueur", "Escarmouche 4v4 & Réseau Wi-Fi LAN")
}

enum class GraphicsQuality(
    val id: String,
    val label: String,
    val description: String,
    val resolutionScale: Float,
    val particleMultiplier: Float,
    val maxDynamicLights: Int,
    val renderShadows: Boolean,
    val targetFps: Int
) {
    LOW(
        id = "low",
        label = "Éco (Faible)",
        description = "Optimisé pour téléphones anciens • Résolution 65% • 30 FPS stables",
        resolutionScale = 0.65f,
        particleMultiplier = 0.4f,
        maxDynamicLights = 1,
        renderShadows = false,
        targetFps = 30
    ),
    MEDIUM(
        id = "medium",
        label = "Équilibré (Moyen)",
        description = "Bon compromis fluidité / graphismes • Résolution 82% • 45 FPS",
        resolutionScale = 0.82f,
        particleMultiplier = 0.7f,
        maxDynamicLights = 2,
        renderShadows = true,
        targetFps = 45
    ),
    HIGH(
        id = "high",
        label = "Élevé",
        description = "Rendu 3D détaillé, ombres et lumières dynamiques • 60 FPS",
        resolutionScale = 1.0f,
        particleMultiplier = 1.0f,
        maxDynamicLights = 4,
        renderShadows = true,
        targetFps = 60
    ),
    ULTRA(
        id = "ultra",
        label = "Ultra",
        description = "Effets de fumée, particules et éclairage maximum • 60 FPS",
        resolutionScale = 1.0f,
        particleMultiplier = 1.45f,
        maxDynamicLights = 4,
        renderShadows = true,
        targetFps = 60
    );

    companion object {
        fun fromId(id: String): GraphicsQuality =
            entries.firstOrNull { it.id == id } ?: HIGH
    }
}

enum class WeaponSpec(
    val id: String,
    val displayName: String,
    val category: String,
    val damage: Int,
    val fireRateMs: Long,
    val magSize: Int,
    val reserveAmmo: Int,
    val reloadMs: Long,
    val hipSpread: Float,
    val adsSpread: Float,
    val range: Float,
    val pelletCount: Int,
    val recoilKick: Float,
    val unlockCost: Int,
    val accentRgb: FloatArray,
    val summary: String
) {
    M4_VALKYRIE(
        id = "m4_valkyrie",
        displayName = "M4-Valkyrie",
        category = "Fusil d'assaut",
        damage = 28,
        fireRateMs = 115L,
        magSize = 30,
        reserveAmmo = 180,
        reloadMs = 1450L,
        hipSpread = 0.040f,
        adsSpread = 0.011f,
        range = 85f,
        pelletCount = 1,
        recoilKick = 0.014f,
        unlockCost = 0,
        accentRgb = floatArrayOf(0.95f, 0.68f, 0.22f),
        summary = "Arme standard polyvalente de Michel. Cadence maîtrisée et précision fiable."
    ),
    KR9_VIPER(
        id = "kr9_viper",
        displayName = "KR-9 Viper",
        category = "Mitraillette CQB",
        damage = 19,
        fireRateMs = 72L,
        magSize = 40,
        reserveAmmo = 240,
        reloadMs = 1200L,
        hipSpread = 0.055f,
        adsSpread = 0.020f,
        range = 58f,
        pelletCount = 1,
        recoilKick = 0.010f,
        unlockCost = 350,
        accentRgb = floatArrayOf(0.22f, 0.78f, 0.96f),
        summary = "Cadence extrême pour combat rapproché et assauts rapides en milieu urbain."
    ),
    SG12_BASTION(
        id = "sg12_bastion",
        displayName = "SG-12 Bastion",
        category = "Fusil à pompe",
        damage = 17,
        fireRateMs = 560L,
        magSize = 8,
        reserveAmmo = 56,
        reloadMs = 1650L,
        hipSpread = 0.11f,
        adsSpread = 0.075f,
        range = 34f,
        pelletCount = 6,
        recoilKick = 0.045f,
        unlockCost = 600,
        accentRgb = floatArrayOf(0.94f, 0.34f, 0.24f),
        summary = "Six projectiles à fort impact dévastateurs à courte portée."
    ),
    MR77_PHANTOM(
        id = "mr77_phantom",
        displayName = "MR-77 Phantom",
        category = "Fusil de précision",
        damage = 88,
        fireRateMs = 680L,
        magSize = 10,
        reserveAmmo = 60,
        reloadMs = 1750L,
        hipSpread = 0.065f,
        adsSpread = 0.002f,
        range = 140f,
        pelletCount = 1,
        recoilKick = 0.050f,
        unlockCost = 900,
        accentRgb = floatArrayOf(0.45f, 0.92f, 0.56f),
        summary = "Perce-armure longue distance avec précision chirurgicale en mode visée."
    ),
    MG400_TITAN(
        id = "mg400_titan",
        displayName = "MG-400 Titan",
        category = "Mitrailleuse lourde",
        damage = 31,
        fireRateMs = 95L,
        magSize = 75,
        reserveAmmo = 300,
        reloadMs = 2300L,
        hipSpread = 0.068f,
        adsSpread = 0.025f,
        range = 92f,
        pelletCount = 1,
        recoilKick = 0.017f,
        unlockCost = 1400,
        accentRgb = floatArrayOf(0.98f, 0.55f, 0.15f),
        summary = "Puissance de suppression massive avec chargeur tambour de 75 balles."
    );

    companion object {
        fun fromId(id: String): WeaponSpec =
            entries.firstOrNull { it.id == id } ?: M4_VALKYRIE
    }
}

enum class OperatorSpec(
    val id: String,
    val callsign: String,
    val roleTitle: String,
    val bonusLabel: String,
    val maxHp: Int,
    val maxArmor: Int,
    val moveSpeedMult: Float,
    val reloadSpeedMult: Float,
    val accuracyMult: Float,
    val unlockLevel: Int,
    val armorPrimaryRgb: FloatArray,
    val armorSecondaryRgb: FloatArray,
    val visorRgb: FloatArray,
    val badgeColor: Color
) {
    MICHEL(
        id = "michel",
        callsign = "MICHEL",
        roleTitle = "Commandant d'Assaut",
        bonusLabel = "+15% Santé & commandement équilibré",
        maxHp = 115,
        maxArmor = 60,
        moveSpeedMult = 1.0f,
        reloadSpeedMult = 1.0f,
        accuracyMult = 1.0f,
        unlockLevel = 1,
        armorPrimaryRgb = floatArrayOf(0.20f, 0.27f, 0.34f),
        armorSecondaryRgb = floatArrayOf(0.13f, 0.16f, 0.20f),
        visorRgb = floatArrayOf(0.96f, 0.68f, 0.18f),
        badgeColor = Color(0xFFF59E0B)
    ),
    KAI(
        id = "kai",
        callsign = "KAI « SPECTRE »",
        roleTitle = "Éclaireur Tactique",
        bonusLabel = "+18% Vitesse de course & rechargement rapide",
        maxHp = 100,
        maxArmor = 50,
        moveSpeedMult = 1.18f,
        reloadSpeedMult = 1.22f,
        accuracyMult = 1.05f,
        unlockLevel = 2,
        armorPrimaryRgb = floatArrayOf(0.14f, 0.22f, 0.20f),
        armorSecondaryRgb = floatArrayOf(0.09f, 0.13f, 0.13f),
        visorRgb = floatArrayOf(0.20f, 0.90f, 0.65f),
        badgeColor = Color(0xFF10B981)
    ),
    ELENA(
        id = "elena",
        callsign = "ELENA « FORTERESSE »",
        roleTitle = "Spécialiste Lourd",
        bonusLabel = "+40 Armure blindée & résistance explosive",
        maxHp = 130,
        maxArmor = 100,
        moveSpeedMult = 0.94f,
        reloadSpeedMult = 0.95f,
        accuracyMult = 1.0f,
        unlockLevel = 3,
        armorPrimaryRgb = floatArrayOf(0.36f, 0.30f, 0.22f),
        armorSecondaryRgb = floatArrayOf(0.22f, 0.18f, 0.14f),
        visorRgb = floatArrayOf(0.35f, 0.78f, 1.0f),
        badgeColor = Color(0xFF38BDF8)
    ),
    REZA(
        id = "reza",
        callsign = "REZA « FAUCON »",
        roleTitle = "Tireur d'Élite",
        bonusLabel = "+25% Précision en visée & dégâts critiques",
        maxHp = 105,
        maxArmor = 55,
        moveSpeedMult = 1.05f,
        reloadSpeedMult = 1.10f,
        accuracyMult = 1.25f,
        unlockLevel = 4,
        armorPrimaryRgb = floatArrayOf(0.28f, 0.28f, 0.32f),
        armorSecondaryRgb = floatArrayOf(0.16f, 0.16f, 0.20f),
        visorRgb = floatArrayOf(0.98f, 0.35f, 0.30f),
        badgeColor = Color(0xFFEF4444)
    );

    companion object {
        fun fromId(id: String): OperatorSpec =
            entries.firstOrNull { it.id == id } ?: MICHEL
    }
}

data class MissionSpec(
    val id: Int,
    val codeName: String,
    val title: String,
    val map: GameMap,
    val briefing: String,
    val objectiveSummary: String,
    val waves: Int,
    val hasCommsRelayObjective: Boolean,
    val hasBoss: Boolean,
    val enemyHpMultiplier: Float,
    val rewardXp: Int,
    val rewardCredits: Int,
    val requiredLevel: Int
)

object MissionCatalog {
    val missions: List<MissionSpec> = listOf(
        MissionSpec(
            id = 1,
            codeName = "OPÉRATION 01",
            title = "Aube Rouge",
            map = GameMap.ABANDONED_CITY,
            briefing = "Des forces hostiles ont pris le contrôle du secteur urbain. Infiltrez les ruines, détruisez le relais de communication ennemi et neutralisez le commandant.",
            objectiveSummary = "Éliminer 3 vagues + Détruire le Relais + Vaincre le Commandant",
            waves = 3,
            hasCommsRelayObjective = true,
            hasBoss = true,
            enemyHpMultiplier = 1.0f,
            rewardXp = 220,
            rewardCredits = 300,
            requiredLevel = 1
        ),
        MissionSpec(
            id = 2,
            codeName = "OPÉRATION 02",
            title = "Tempête de Sable",
            map = GameMap.MILITARY_DESERT,
            briefing = "Un avant-poste désertique ravitaille les blindés adverses. Sabotez leur relais radar et repoussez la contre-attaque.",
            objectiveSummary = "Survivre à 3 vagues dans le désert + Détruire le Radar",
            waves = 3,
            hasCommsRelayObjective = true,
            hasBoss = true,
            enemyHpMultiplier = 1.15f,
            rewardXp = 300,
            rewardCredits = 420,
            requiredLevel = 1
        ),
        MissionSpec(
            id = 3,
            codeName = "OPÉRATION 03",
            title = "Embuscade Verte",
            map = GameMap.COMBAT_FOREST,
            briefing = "Des tireurs d'élite ennemis campent dans la vallée forestière. Utilisez les arbres et rochers comme couverture pour reprendre le secteur.",
            objectiveSummary = "Nettoyer 4 vagues hostiles en forêt",
            waves = 4,
            hasCommsRelayObjective = false,
            hasBoss = true,
            enemyHpMultiplier = 1.25f,
            rewardXp = 380,
            rewardCredits = 520,
            requiredLevel = 2
        ),
        MissionSpec(
            id = 4,
            codeName = "OPÉRATION 04",
            title = "Assaut sur le QG",
            map = GameMap.MILITARY_BASE,
            briefing = "Raid nocturne sur la base militaire Delta. Neutralisez les défenses, faites sauter le centre de contrôle et sécurisez l'héliport.",
            objectiveSummary = "Détruire le Noyau QG + 4 vagues d'assaut",
            waves = 4,
            hasCommsRelayObjective = true,
            hasBoss = true,
            enemyHpMultiplier = 1.38f,
            rewardXp = 480,
            rewardCredits = 680,
            requiredLevel = 3
        ),
        MissionSpec(
            id = 5,
            codeName = "OPÉRATION 05",
            title = "Sommet Zéro",
            map = GameMap.MOUNTAIN_TERRAIN,
            briefing = "Assaut final en haute altitude. Affrontez l'unité d'élite et son commandant blindé sur les crêtes montagneuses.",
            objectiveSummary = "5 vagues d'élite + Combat final contre le Commandant",
            waves = 5,
            hasCommsRelayObjective = true,
            hasBoss = true,
            enemyHpMultiplier = 1.55f,
            rewardXp = 650,
            rewardCredits = 950,
            requiredLevel = 4
        )
    )
}

enum class MatchOutcome {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT
}

data class RadarBlip(
    val normX: Float,
    val normZ: Float,
    val kind: BlipKind
) {
    enum class BlipKind { ENEMY, BOSS, ALLY, OBJECTIVE, PICKUP }
}

data class GameSessionConfig(
    val mode: GameMode,
    val map: GameMap,
    val mission: MissionSpec? = null,
    val operator: OperatorSpec = OperatorSpec.MICHEL,
    val primaryWeapon: WeaponSpec = WeaponSpec.M4_VALKYRIE,
    val secondaryWeapon: WeaponSpec = WeaponSpec.KR9_VIPER,
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val aimSensitivity: Float = 1.0f,
    val isLanMultiplayer: Boolean = false,
    val lanStatusText: String = ""
)

data class GameHudState(
    val hp: Int = 115,
    val maxHp: Int = 115,
    val armor: Int = 60,
    val maxArmor: Int = 60,
    val stamina: Float = 1f,
    val ammoInMag: Int = 30,
    val magSize: Int = 30,
    val reserveAmmo: Int = 180,
    val grenades: Int = 3,
    val activeWeapon: WeaponSpec = WeaponSpec.M4_VALKYRIE,
    val isAiming: Boolean = false,
    val isSprinting: Boolean = false,
    val isReloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val kills: Int = 0,
    val headshots: Int = 0,
    val score: Int = 0,
    val wave: Int = 1,
    val totalWaves: Int = 3,
    val enemiesAlive: Int = 0,
    val allyKills: Int = 0,
    val enemyTeamKills: Int = 0,
    val objectiveText: String = "Éliminer la patrouille ennemie",
    val relayHpPct: Float? = null,
    val elapsedSeconds: Int = 0,
    val fpsEstimate: Int = 60,
    val hitMarkerAlpha: Float = 0f,
    val killConfirmAlpha: Float = 0f,
    val damageFlashAlpha: Float = 0f,
    val statusBanner: String = "",
    val radarBlips: List<RadarBlip> = emptyList(),
    val outcome: MatchOutcome = MatchOutcome.PLAYING,
    val earnedXp: Int = 0,
    val earnedCredits: Int = 0,
    val earnedStars: Int = 0,
    val accuracyPct: Int = 0
)

fun rankTitleForLevel(level: Int): String = when {
    level <= 1 -> "Recrue"
    level == 2 -> "Caporal"
    level == 3 -> "Sergent"
    level == 4 -> "Lieutenant"
    level == 5 -> "Capitaine"
    level <= 7 -> "Commandant"
    else -> "Général"
}

fun xpRequiredForLevel(level: Int): Int = 250 + (level - 1) * 180
